package com.example.game.engine

import android.content.Context
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.audio.SoundManager
import com.example.game.model.BossArchetype
import com.example.game.model.ChapterZone
import com.example.game.model.EnemyArchetype
import com.example.game.model.GameHudSnapshot
import com.example.game.model.MinimapMarker
import com.example.game.model.MinimapMarkerType
import com.example.game.model.MovementState
import com.example.game.model.PlayerStats
import com.example.game.model.StoryNotification
import com.example.game.world.AuroraLoreCatalog
import com.example.game.world.AuroraWorldBlueprint
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Motor principal 3D de Projeto Aurora (4 Capítulos, Exploração, Inimigos, 3 Chefões e Histórias).
 */
class Game3DRenderer(
  private val context: Context,
  val soundManager: SoundManager
) : GLSurfaceView.Renderer {

  enum class CameraMode(val label: String) {
    ISOMETRIC("Isométrica"),
    OVER_THE_SHOULDER("3ª Pessoa"),
    CINEMATIC("Cinematográfica")
  }

  var onHudSnapshot: ((GameHudSnapshot) -> Unit)? = null

  private val meshRenderer = SceneMeshRenderer()
  private val combat = CombatSimulation()

  private val projectionMatrix = FloatArray(16)
  private val viewMatrix = FloatArray(16)

  // Estado do Jogador
  var playerX = 0f
  var playerY = 0f
  var playerZ = 4f
  private var playerVelocityX = 0f
  private var playerVelocityY = 0f
  private var playerVelocityZ = 0f
  private var playerRotationY = 180f
  var currentState = MovementState.IDLE
    private set

  // Atributos do Protagonista
  private var currentHp = 120f
  private var maxHp = 120f
  private var currentMp = 100f
  private val maxMp = 100f
  private var attackPower = 26f
  private val manaRegenRate = 10f

  // Habilidade Mágica (Aurora Burst)
  val magicCooldownTotal = 3.5f
  private var magicCooldownLeft = 0f
  private val magicCost = 25f

  // Temporizadores
  private var dodgeTimer = 0f
  private var dodgeDirX = 0f
  private var dodgeDirZ = -1f
  private var isInvulnerable = false
  private var attackTimer = 0f
  private var magicAnimTimer = 0f
  private var landingTimer = 0f
  private var hurtFlashTimer = 0f
  private var cameraShakeTimer = 0f
  private var wasInAir = false

  // Câmera
  var cameraMode: CameraMode = CameraMode.ISOMETRIC
  var cameraYaw = 0f
  var cameraPitch = 16f
  var cameraDistance = 4.6f
  private var smoothCamX = 0f
  private var smoothCamY = 5.5f
  private var smoothCamZ = 10f
  private var cinematicTimer = 0f

  // Input do Joystick Virtual
  var inputMoveX = 0f
  var inputMoveZ = 0f
  var inputIsRunning = false

  // Exploração, História e Progresso
  private var currentChapter = ChapterZone.CHAPTER_1_AWAKENING
  private val unlockedChapters = mutableSetOf(ChapterZone.CHAPTER_1_AWAKENING)
  private val discoveredLoreIds = mutableSetOf<String>()
  private val collectedRelicIds = mutableSetOf<String>()
  private var hasAwakenedAltar = false
  private var isCampaignCompleted = false

  private var activeStoryBanner: StoryNotification? = null
  private var storyBannerTimer = 0f

  private val activeParticles = mutableListOf<SceneMeshRenderer.ParticleItem>()
  private var crystalRotY = 0f
  private var worldTime = 0f
  private var ambientParticleTimer = 0f
  @Volatile var readingMenu = false
  private var lastFrameTime = System.nanoTime()
  private var walkCycleTime = 0f
  private var footstepTimer = 0f
  private var hudThrottleTimer = 0f

  // Comandos pendentes da thread da UI para a thread GL
  @Volatile private var pendingTeleportChapter: ChapterZone? = null
  @Volatile private var pendingRespawn: Boolean = false
  @Volatile private var pendingFullReset: Boolean = false

  private val combatCallbacks = object : CombatSimulation.CombatCallbacks {
    override fun onPlayerDamaged(amount: Float) {
      if (isInvulnerable || currentHp <= 0f) return
      currentHp = (currentHp - amount).coerceAtLeast(0f)
      hurtFlashTimer = 0.28f
      cameraShakeTimer = 0.22f
      soundManager.playPlayerHurt()
      spawnBurst(playerX, playerY + 1.0f, playerZ, 16, 1.0f, 0.22f, 0.22f)
      if (currentHp <= 0f) {
        currentState = MovementState.DEAD
      }
    }

    override fun onEnemyHit(x: Float, y: Float, z: Float, isBoss: Boolean) {
      soundManager.playEnemyHit()
      cameraShakeTimer = if (isBoss) 0.16f else 0.08f
      spawnBurst(x, y, z, if (isBoss) 26 else 14, 0.3f, 0.85f, 1.0f)
    }

    override fun onEnemyKilled(x: Float, y: Float, z: Float, archetype: EnemyArchetype) {
      spawnBurst(x, y, z, 40, 0.45f, 0.9f, 1.0f)
      // Cura leve de energia ao derrotar inimigos (ritmo roguelite)
      currentMp = (currentMp + 14f).coerceAtMost(maxMp)
      currentHp = (currentHp + 6f).coerceAtMost(maxHp)
    }

    override fun onBossEngaged(boss: BossArchetype) {
      showStoryBanner(AuroraLoreCatalog.bossIntroDialogue(boss), 7.5f)
      cameraShakeTimer = 0.4f
      soundManager.playBossSlam()
    }

    override fun onBossSlam(x: Float, z: Float, boss: BossArchetype) {
      cameraShakeTimer = 0.45f
      soundManager.playBossSlam()
      val (r, g, b) = when (boss) {
        BossArchetype.IGNISUR -> Triple(1.0f, 0.4f, 0.08f)
        BossArchetype.VORGHAN -> Triple(0.22f, 0.82f, 1.0f)
        BossArchetype.VALKETH -> Triple(0.6f, 0.3f, 1.0f)
      }
      spawnBurst(x, 1.0f, z, 55, r, g, b)
    }

    override fun onBossDefeated(boss: BossArchetype) {
      soundManager.playLoreDiscovered()
      cameraShakeTimer = 0.6f
      spawnBurst(boss.arenaX, 2.5f, boss.arenaZ, 120, 0.35f, 0.92f, 1.0f)
      showStoryBanner(AuroraLoreCatalog.bossDefeatDialogue(boss), 8.5f)
      currentHp = maxHp
      currentMp = maxMp

      when (boss) {
        BossArchetype.IGNISUR -> unlockedChapters.add(ChapterZone.CHAPTER_3_COLOSSUS)
        BossArchetype.VORGHAN -> unlockedChapters.add(ChapterZone.CHAPTER_4_HEART_OF_AURORA)
        BossArchetype.VALKETH -> isCampaignCompleted = true
      }
    }
  }

  init {
    showStoryBanner(AuroraLoreCatalog.chapterIntros[ChapterZone.CHAPTER_1_AWAKENING]!!, 8.0f)
  }

  override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
    GLES30.glEnable(GLES30.GL_DEPTH_TEST)
    GLES30.glDepthFunc(GLES30.GL_LEQUAL)
    GLES30.glEnable(GLES30.GL_CULL_FACE)
    GLES30.glCullFace(GLES30.GL_BACK)
    meshRenderer.init()
  }

  override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
    GLES30.glViewport(0, 0, width, height)
    val ratio = width.toFloat() / height.coerceAtLeast(1)
    Matrix.perspectiveM(projectionMatrix, 0, 58.0f, ratio, 0.15f, 220.0f)
  }

  override fun onDrawFrame(gl: GL10?) {
    val now = System.nanoTime()
    val delta = ((now - lastFrameTime) / 1_000_000_000.0f).coerceIn(0.001f, 0.05f)
    lastFrameTime = now

    processPendingCommands()
    if (!readingMenu) updateGameLogic(delta)
    setupCamera(delta)

    meshRenderer.beginFrame(currentChapter, playerX, playerY, playerZ, worldTime)
    meshRenderer.renderWorld(
      proj = projectionMatrix,
      view = viewMatrix,
      crystalRotY = crystalRotY,
      discoveredLore = discoveredLoreIds,
      collectedRelics = collectedRelicIds,
      isCampaignCompleted = isCampaignCompleted
    )
    meshRenderer.renderEnemies(projectionMatrix, viewMatrix, combat.enemies)
    meshRenderer.renderBosses(projectionMatrix, viewMatrix, combat.bosses)
    meshRenderer.renderProjectilesAndShockwaves(projectionMatrix, viewMatrix, combat.projectiles, combat.shockwaves)
    meshRenderer.renderCharacter(
      proj = projectionMatrix,
      view = viewMatrix,
      x = playerX,
      y = playerY,
      z = playerZ,
      rotY = playerRotationY,
      state = currentState,
      isInvulnerable = isInvulnerable,
      hurtFlash = hurtFlashTimer > 0f,
      walkCycleTime = walkCycleTime,
      attackTimer = attackTimer
    )
    meshRenderer.renderParticles(projectionMatrix, viewMatrix, activeParticles)
  }

  private fun processPendingCommands() {
    pendingTeleportChapter?.let { target ->
      pendingTeleportChapter = null
      playerX = 0f
      playerY = 0f
      playerZ = target.spawnZ
      currentChapter = target
      currentHp = maxHp
      currentMp = maxMp
      currentState = MovementState.IDLE
      unlockedChapters.add(target)
      AuroraLoreCatalog.chapterIntros[target]?.let { showStoryBanner(it, 7.0f) }
      spawnBurst(playerX, 1.2f, playerZ, 45, 0.3f, 0.85f, 1.0f)
    }

    if (pendingRespawn) {
      pendingRespawn = false
      playerX = 0f
      playerY = 0f
      playerZ = currentChapter.spawnZ
      currentHp = maxHp
      currentMp = maxMp
      currentState = MovementState.IDLE
      combat.projectiles.clear()
      combat.shockwaves.clear()
      spawnBurst(playerX, 1.2f, playerZ, 50, 0.3f, 0.85f, 1.0f)
    }

    if (pendingFullReset) {
      pendingFullReset = false
      playerX = 0f
      playerY = 0f
      playerZ = 4f
      maxHp = 120f
      currentHp = 120f
      currentMp = maxMp
      attackPower = 26f
      currentState = MovementState.IDLE
      currentChapter = ChapterZone.CHAPTER_1_AWAKENING
      unlockedChapters.clear()
      unlockedChapters.add(ChapterZone.CHAPTER_1_AWAKENING)
      discoveredLoreIds.clear()
      collectedRelicIds.clear()
      hasAwakenedAltar = false
      isCampaignCompleted = false
      combat.resetAll()
      showStoryBanner(AuroraLoreCatalog.chapterIntros[ChapterZone.CHAPTER_1_AWAKENING]!!, 8.0f)
    }
  }

  private fun updateGameLogic(delta: Float) {
    worldTime += delta
    crystalRotY += delta * 48f
    spawnAmbientAtmosphere(delta)

    if (storyBannerTimer > 0f) {
      storyBannerTimer -= delta
      if (storyBannerTimer <= 0f) {
        activeStoryBanner = null
      }
    }
    if (hurtFlashTimer > 0f) hurtFlashTimer = (hurtFlashTimer - delta).coerceAtLeast(0f)
    if (cameraShakeTimer > 0f) cameraShakeTimer = (cameraShakeTimer - delta).coerceAtLeast(0f)

    if (currentHp <= 0f) {
      updateParticles(delta)
      emitHudSnapshot(delta)
      return
    }

    // Regeneração de Mana
    if (currentMp < maxMp) {
      currentMp = (currentMp + manaRegenRate * delta).coerceAtMost(maxMp)
    }
    if (magicCooldownLeft > 0f) {
      magicCooldownLeft = (magicCooldownLeft - delta).coerceAtLeast(0f)
    }

    // Temporizadores de ações
    if (dodgeTimer > 0f) {
      dodgeTimer -= delta
      if (dodgeTimer <= 0f) {
        isInvulnerable = false
        currentState = MovementState.IDLE
      }
    }
    if (landingTimer > 0f) {
      landingTimer -= delta
      if (landingTimer <= 0f && currentState == MovementState.LAND) currentState = MovementState.IDLE
    }
    if (attackTimer > 0f) {
      attackTimer -= delta
      if (attackTimer <= 0f && currentState == MovementState.ATTACK) currentState = MovementState.IDLE
    }
    if (magicAnimTimer > 0f) {
      magicAnimTimer -= delta
      if (magicAnimTimer <= 0f && currentState == MovementState.CAST_MAGIC) currentState = MovementState.IDLE
    }

    // Gravidade e elevação de pontes / plataformas
    val floorY = groundHeightAt(playerX, playerZ)
    if (playerY > floorY || playerVelocityY > 0f) {
      playerVelocityY -= 22f * delta
      playerY += playerVelocityY * delta
      if (playerY <= floorY) {
        playerY = floorY
        playerVelocityY = 0f
        if (wasInAir) {
          wasInAir = false
          landingTimer = 0.22f
          currentState = MovementState.LAND
          soundManager.playLanding()
        }
      } else if (!wasInAir && playerVelocityY < 0f && currentState != MovementState.DODGE) {
        wasInAir = true
        currentState = MovementState.FALL
      }
    } else if (playerY < floorY) {
      playerY = floorY
    }

    // Movimentação
    if (currentState == MovementState.DODGE) {
      val dodgeSpeed = 14.2f
      playerX += dodgeDirX * dodgeSpeed * delta
      playerZ += dodgeDirZ * dodgeSpeed * delta
    } else if (currentState !in listOf(MovementState.CAST_MAGIC, MovementState.LAND)) {
      processInputMovement(delta)
    }

    resolveWorldCollisions()
    checkExplorationAndStoryTriggers()
    combat.update(delta, playerX, playerY, playerZ, isInvulnerable, combatCallbacks)
    updateParticles(delta)
    emitHudSnapshot(delta)
  }

  private fun processInputMovement(delta: Float) {
    if (abs(inputMoveX) > 0.05f || abs(inputMoveZ) > 0.05f) {
      val radYaw = Math.toRadians(cameraYaw.toDouble()).toFloat()
      val cosY = cos(radYaw)
      val sinY = sin(radYaw)
      val worldDirX = inputMoveX * cosY + inputMoveZ * sinY
      val worldDirZ = -inputMoveX * sinY + inputMoveZ * cosY

      val baseSpeed = if (inputIsRunning) 8.8f else 4.8f
      val speed = if (currentState == MovementState.ATTACK) baseSpeed * 0.45f else baseSpeed
      playerVelocityX += (worldDirX * speed - playerVelocityX) * 12f * delta
      playerVelocityZ += (worldDirZ * speed - playerVelocityZ) * 12f * delta

      playerX += playerVelocityX * delta
      playerZ += playerVelocityZ * delta

      val targetAngle = Math.toDegrees(atan2(-worldDirX.toDouble(), -worldDirZ.toDouble())).toFloat()
      playerRotationY = lerpAngle(playerRotationY, targetAngle, 13f * delta)

      val floorY = groundHeightAt(playerX, playerZ)
      if (playerY <= floorY + 0.02f && currentState != MovementState.ATTACK) {
        currentState = if (inputIsRunning) MovementState.RUN else MovementState.WALK
        walkCycleTime += delta * (if (inputIsRunning) 14f else 8.5f)
        footstepTimer += delta
        if (footstepTimer > (if (inputIsRunning) 0.28f else 0.45f)) {
          footstepTimer = 0f
          soundManager.playFootstep()
        }
      }
    } else {
      playerVelocityX *= (1f - 10f * delta).coerceAtLeast(0f)
      playerVelocityZ *= (1f - 10f * delta).coerceAtLeast(0f)
      val floorY = groundHeightAt(playerX, playerZ)
      if (playerY <= floorY + 0.02f && currentState in listOf(MovementState.WALK, MovementState.RUN)) {
        currentState = MovementState.IDLE
      }
    }
  }

  private fun resolveWorldCollisions() {
    // Limites do vale cercado por montanhas
    playerX = playerX.coerceIn(AuroraWorldBlueprint.WORLD_MIN_X, AuroraWorldBlueprint.WORLD_MAX_X)
    playerZ = playerZ.coerceIn(AuroraWorldBlueprint.WORLD_MIN_Z, AuroraWorldBlueprint.WORLD_MAX_Z)

    for (tree in AuroraWorldBlueprint.trees) {
      pushOutCircle(tree.x, tree.z, 1.35f)
    }
    for (p in AuroraWorldBlueprint.pillars) {
      if (!p.hasCollision) continue
      if (p.rotY == 0f && p.tiltZ == 0f) {
        pushOutBox(p.x, p.z, p.width * 0.5f + 0.55f, p.depth * 0.5f + 0.55f)
      } else {
        pushOutCircle(p.x, p.z, (minOf(p.width, p.depth) * 0.5f) + 0.65f)
      }
    }
    for (rock in AuroraWorldBlueprint.rocks) {
      if (rock.hasCollision) {
        pushOutCircle(rock.x, rock.z, (minOf(rock.scaleX, rock.scaleZ) * 0.45f) + 0.55f)
      }
    }
    for (br in AuroraWorldBlueprint.braziers) {
      pushOutCircle(br.x, br.z, 0.85f * br.scale)
    }

    // Impede atravessar o rio de lava fora das pontes de obsidiana (permite pular ou cruzar pelas pontes!)
    if (!isOnBridge(playerX, playerZ) && playerY < 0.25f) {
      for (wz in AuroraWorldBlueprint.waterZones) {
        if (wz.isLava) {
          pushOutBox(wz.x, wz.z, wz.width * 0.5f + 0.35f, wz.length * 0.5f + 0.35f)
        }
      }
    }
  }

  private fun isOnBridge(x: Float, z: Float): Boolean {
    for (b in AuroraWorldBlueprint.bridges) {
      if (abs(x - b.x) <= b.width * 0.5f && abs(z - b.z) <= b.length * 0.5f) {
        return true
      }
    }
    return false
  }

  private fun groundHeightAt(x: Float, z: Float): Float {
    return if (isOnBridge(x, z)) 0.33f else 0f
  }

  private fun pushOutBox(cx: Float, cz: Float, halfW: Float, halfD: Float) {
    val dx = playerX - cx
    val dz = playerZ - cz
    val overlapX = halfW - abs(dx)
    val overlapZ = halfD - abs(dz)
    if (overlapX > 0f && overlapZ > 0f) {
      if (overlapX < overlapZ) {
        playerX += if (dx >= 0f) overlapX else -overlapX
      } else {
        playerZ += if (dz >= 0f) overlapZ else -overlapZ
      }
    }
  }

  private fun pushOutCircle(cx: Float, cz: Float, minRadius: Float) {
    val dx = playerX - cx
    val dz = playerZ - cz
    val dist = sqrt(dx * dx + dz * dz)
    if (dist < minRadius && dist > 0.001f) {
      val overlap = minRadius - dist
      playerX += (dx / dist) * overlap
      playerZ += (dz / dist) * overlap
    }
  }

  private fun checkExplorationAndStoryTriggers() {
    // 1. Transição de Capítulos (dispara introdução narrativa!)
    val detectedZone = ChapterZone.fromZ(playerZ)
    if (detectedZone != currentChapter) {
      currentChapter = detectedZone
      val isFirstVisit = unlockedChapters.add(detectedZone)
      if (isFirstVisit) {
        AuroraLoreCatalog.chapterIntros[detectedZone]?.let { showStoryBanner(it, 8.0f) }
        soundManager.playLoreDiscovered()
      }
    }

    // 2. Altar do Despertar (fim do Cap. I -> abre o Reino das Cinzas)
    val distAltar = dist2D(playerX, playerZ, 0f, AuroraWorldBlueprint.AWAKENING_ALTAR_Z)
    if (distAltar < 4.8f && !hasAwakenedAltar) {
      hasAwakenedAltar = true
      unlockedChapters.add(ChapterZone.CHAPTER_2_ASH_REALM)
      soundManager.playMagicBurst()
      spawnBurst(0f, 2.0f, AuroraWorldBlueprint.AWAKENING_ALTAR_Z, 110, 0.3f, 0.85f, 1.0f)
      showStoryBanner(
        StoryNotification(
          speaker = "Altar do Despertar Ativado",
          title = "O Caminho para o Reino das Cinzas",
          text = "A luz de Aurora desperta sua lâmina! Siga ao norte pela passagem vulcânica para enfrentar Ignisur, o Senhor das Cinzas."
        ),
        7.5f
      )
    }

    // 3. Monólitos de História (Lore)
    for (lore in AuroraLoreCatalog.loreEntries) {
      if (lore.id !in discoveredLoreIds && dist2D(playerX, playerZ, lore.worldX, lore.worldZ) < 3.6f) {
        discoveredLoreIds.add(lore.id)
        currentMp = maxMp
        soundManager.playLoreDiscovered()
        spawnBurst(lore.worldX, 2.4f, lore.worldZ, 50, 1.0f, 0.85f, 0.3f)
        showStoryBanner(
          StoryNotification(
            speaker = "Crônica Descoberta (${discoveredLoreIds.size}/${AuroraLoreCatalog.loreEntries.size})",
            title = lore.title,
            text = lore.summary
          ),
          7.0f
        )
      }
    }

    // 4. Relíquias Ocultas de Exploração
    for (relic in AuroraWorldBlueprint.relics) {
      if (relic.id !in collectedRelicIds && dist2D(playerX, playerZ, relic.x, relic.z) < 3.2f) {
        collectedRelicIds.add(relic.id)
        maxHp += relic.hpBonus
        currentHp = maxHp
        attackPower += relic.atkBonus
        soundManager.playLoreDiscovered()
        spawnBurst(relic.x, 1.6f, relic.z, 65, 1.0f, 0.78f, 0.2f)
        showStoryBanner(
          StoryNotification(
            speaker = "Relíquia Ancestral Encontrada",
            title = relic.name,
            text = "+${relic.hpBonus.toInt()} Vida Máxima e +${relic.atkBonus.toInt()} Poder de Ataque permanente nesta jornada!"
          ),
          6.5f
        )
      }
    }

    // 5. Santuários de Cura
    for (s in AuroraWorldBlueprint.sanctuaries) {
      if (dist2D(playerX, playerZ, s.x, s.z) < 3.2f && (currentHp < maxHp || currentMp < maxMp)) {
        currentHp = maxHp
        currentMp = maxMp
        soundManager.playLoreDiscovered()
        spawnBurst(s.x, 1.5f, s.z, 35, 0.18f, 0.95f, 0.65f)
      }
    }
  }

  // --- AÇÕES DO JOGADOR ---

  fun executeJump() {
    if (currentHp <= 0f) return
    val floorY = groundHeightAt(playerX, playerZ)
    if (playerY <= floorY + 0.02f && currentState !in listOf(MovementState.DODGE, MovementState.CAST_MAGIC)) {
      playerVelocityY = 9.0f
      wasInAir = true
      currentState = MovementState.JUMP
      soundManager.playJump()
    }
  }

  fun executeDodge() {
    if (currentHp <= 0f) return
    if (dodgeTimer <= 0f && currentState != MovementState.CAST_MAGIC) {
      dodgeTimer = 0.42f
      isInvulnerable = true
      currentState = MovementState.DODGE

      val rad = Math.toRadians(playerRotationY.toDouble()).toFloat()
      dodgeDirX = -sin(rad)
      dodgeDirZ = -cos(rad)
      soundManager.playDodge()
      spawnBurst(playerX, playerY + 0.9f, playerZ, 20, 0.28f, 0.82f, 1.0f)
    }
  }

  fun executeAttack() {
    if (currentHp <= 0f) return
    if (currentState !in listOf(MovementState.DODGE, MovementState.CAST_MAGIC)) {
      attackTimer = 0.42f
      currentState = MovementState.ATTACK
      soundManager.playAttackSlash()

      combat.applyPlayerAttack(
        originX = playerX,
        originZ = playerZ,
        facingDeg = playerRotationY,
        range = 3.8f,
        damage = attackPower,
        isRadialAoe = false,
        callbacks = combatCallbacks
      )
    }
  }

  fun executeMagicAbility() {
    if (currentHp <= 0f) return
    if (magicCooldownLeft <= 0f && currentMp >= magicCost && currentState != MovementState.DODGE) {
      currentMp -= magicCost
      magicCooldownLeft = magicCooldownTotal
      magicAnimTimer = 0.48f
      currentState = MovementState.CAST_MAGIC
      soundManager.playMagicBurst()
      cameraShakeTimer = 0.2f

      spawnBurst(playerX, playerY + 1.2f, playerZ, 95, 0.25f, 0.82f, 1.0f)

      combat.applyPlayerAttack(
        originX = playerX,
        originZ = playerZ,
        facingDeg = playerRotationY,
        range = 7.2f,
        damage = attackPower * 2.15f,
        isRadialAoe = true,
        callbacks = combatCallbacks
      )
    }
  }

  fun teleportToChapter(chapter: ChapterZone) {
    pendingTeleportChapter = chapter
  }

  fun respawnAtCurrentChapter() {
    pendingRespawn = true
  }

  fun restartCampaign() {
    pendingFullReset = true
  }

  private fun showStoryBanner(notification: StoryNotification, durationSec: Float) {
    activeStoryBanner = notification
    storyBannerTimer = durationSec
  }

  private fun spawnBurst(x: Float, y: Float, z: Float, count: Int, r: Float, g: Float, b: Float) {
    for (i in 0 until count) {
      val theta = Random.nextFloat() * 2f * PI.toFloat()
      val phi = (Random.nextFloat() - 0.5f) * PI.toFloat()
      val speed = 2.8f + Random.nextFloat() * 6.8f
      val life = 0.45f + Random.nextFloat() * 0.45f
      activeParticles.add(
        SceneMeshRenderer.ParticleItem(
          x = x, y = y, z = z,
          vx = cos(phi) * sin(theta) * speed,
          vy = sin(phi) * speed + 1.8f,
          vz = cos(phi) * cos(theta) * speed,
          r = r, g = g, b = b,
          life = life, maxLife = life
        )
      )
    }
  }

  private fun spawnAmbientAtmosphere(delta: Float) {
    ambientParticleTimer += delta
    if (ambientParticleTimer < 0.14f || activeParticles.size > 140) return
    ambientParticleTimer = 0f

    val rx = playerX + (Random.nextFloat() - 0.5f) * 24f
    val rz = playerZ + (Random.nextFloat() - 0.5f) * 24f
    val ry = 0.6f + Random.nextFloat() * 4.5f
    val (r, g, b) = when (currentChapter) {
      ChapterZone.CHAPTER_1_AWAKENING -> Triple(0.45f, 0.95f, 0.88f)
      ChapterZone.CHAPTER_2_ASH_REALM -> Triple(1.0f, 0.52f, 0.14f)
      ChapterZone.CHAPTER_3_COLOSSUS -> Triple(0.48f, 0.85f, 1.0f)
      ChapterZone.CHAPTER_4_HEART_OF_AURORA -> Triple(0.75f, 0.92f, 1.0f)
    }
    activeParticles.add(
      SceneMeshRenderer.ParticleItem(
        x = rx, y = ry, z = rz,
        vx = (Random.nextFloat() - 0.5f) * 0.7f,
        vy = 0.6f + Random.nextFloat() * 0.9f,
        vz = (Random.nextFloat() - 0.5f) * 0.7f,
        r = r, g = g, b = b,
        life = 1.6f, maxLife = 1.6f
      )
    )
  }

  private fun updateParticles(delta: Float) {
    val it = activeParticles.iterator()
    while (it.hasNext()) {
      val p = it.next()
      p.life -= delta
      if (p.life <= 0f) {
        it.remove()
      } else {
        p.x += p.vx * delta
        p.y += p.vy * delta
        p.z += p.vz * delta
        if (p.maxLife < 1.2f) {
          p.vy -= 4.2f * delta
        }
      }
    }
  }

  private fun setupCamera(delta: Float) {
    val shakeX = if (cameraShakeTimer > 0f) (Random.nextFloat() - 0.5f) * 0.45f else 0f
    val shakeY = if (cameraShakeTimer > 0f) (Random.nextFloat() - 0.5f) * 0.45f else 0f
    val activeBoss = combat.getActiveBossHud(playerX, playerZ)
    val bossZoomOut = if (activeBoss != null) 3.8f else 0f

    when (cameraMode) {
      CameraMode.CINEMATIC -> {
        cinematicTimer += delta * 0.55f
        val dist = 6.5f + bossZoomOut
        val eyeX = playerX + cos(cinematicTimer) * dist + shakeX
        val eyeY = playerY + 3.2f + sin(cinematicTimer * 0.5f) * 0.8f + shakeY
        val eyeZ = playerZ + sin(cinematicTimer) * dist
        Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, playerX, playerY + 1.6f, playerZ, 0f, 1f, 0f)
      }

      CameraMode.ISOMETRIC -> {
        val isoPitch = if (activeBoss != null) 38f else 42f
        val isoDist = 8.0f + bossZoomOut
        val radYaw = Math.toRadians(cameraYaw.toDouble()).toFloat()
        val radPitch = Math.toRadians(isoPitch.toDouble()).toFloat()

        val targetX = playerX
        val targetY = playerY + 1.0f
        val targetZ = playerZ - 1.0f

        val idealX = targetX + sin(radYaw) * cos(radPitch) * isoDist
        val idealY = targetY + sin(radPitch) * isoDist
        val idealZ = targetZ + cos(radYaw) * cos(radPitch) * isoDist

        smoothCamX += (idealX - smoothCamX) * 0.16f
        smoothCamY += (idealY - smoothCamY) * 0.16f
        smoothCamZ += (idealZ - smoothCamZ) * 0.16f

        Matrix.setLookAtM(viewMatrix, 0, smoothCamX + shakeX, smoothCamY + shakeY, smoothCamZ, targetX, targetY, targetZ, 0f, 1f, 0f)
      }

      CameraMode.OVER_THE_SHOULDER -> {
        val radYaw = Math.toRadians(cameraYaw.toDouble()).toFloat()
        val radPitch = Math.toRadians(cameraPitch.toDouble()).toFloat()
        val dist = cameraDistance + bossZoomOut * 0.65f

        val targetX = playerX + 0.55f * cos(radYaw)
        val targetY = playerY + 1.45f
        val targetZ = playerZ - 0.55f * sin(radYaw)

        val idealX = targetX + sin(radYaw) * cos(radPitch) * dist
        val idealY = targetY + sin(radPitch) * dist
        val idealZ = targetZ + cos(radYaw) * cos(radPitch) * dist

        smoothCamX += (idealX - smoothCamX) * 0.2f
        smoothCamY += (idealY - smoothCamY) * 0.2f
        smoothCamZ += (idealZ - smoothCamZ) * 0.2f

        Matrix.setLookAtM(viewMatrix, 0, smoothCamX + shakeX, smoothCamY + shakeY, smoothCamZ, targetX, targetY, targetZ, 0f, 1f, 0f)
      }
    }
  }

  private fun emitHudSnapshot(delta: Float) {
    hudThrottleTimer += delta
    if (hudThrottleTimer < 0.05f) return
    hudThrottleTimer = 0f

    val (objText, objDist) = computeCurrentObjective()
    val markers = buildList {
      for (e in combat.enemies) {
        if (e.isAlive) add(MinimapMarker(e.x, e.z, MinimapMarkerType.ENEMY))
      }
      for (b in combat.bosses) {
        add(MinimapMarker(b.x, b.z, MinimapMarkerType.BOSS, discoveredOrDefeated = !b.isAlive))
      }
      for (l in AuroraLoreCatalog.loreEntries) {
        add(MinimapMarker(l.worldX, l.worldZ, MinimapMarkerType.LORE, discoveredOrDefeated = l.id in discoveredLoreIds))
      }
      for (s in AuroraWorldBlueprint.sanctuaries) {
        add(MinimapMarker(s.x, s.z, MinimapMarkerType.SANCTUARY))
      }
      for (r in AuroraWorldBlueprint.relics) {
        if (r.id !in collectedRelicIds) add(MinimapMarker(r.x, r.z, MinimapMarkerType.RELIC))
      }
    }

    onHudSnapshot?.invoke(
      GameHudSnapshot(
        stats = PlayerStats(
          currentHp = currentHp,
          maxHp = maxHp,
          currentMp = currentMp,
          maxMp = maxMp,
          attackPower = attackPower,
          relicsCollected = collectedRelicIds.size,
          totalRelics = AuroraWorldBlueprint.relics.size,
          enemiesDefeated = combat.enemiesDefeatedCount,
          isInvulnerable = isInvulnerable
        ),
        movementState = currentState,
        currentChapter = currentChapter,
        unlockedChapters = unlockedChapters.toSet(),
        objectiveText = objText,
        objectiveDistance = objDist,
        playerX = playerX,
        playerZ = playerZ,
        playerYaw = playerRotationY,
        magicCooldownLeft = magicCooldownLeft,
        magicCooldownTotal = magicCooldownTotal,
        activeBoss = combat.getActiveBossHud(playerX, playerZ),
        defeatedBosses = combat.defeatedBosses.toSet(),
        discoveredLoreIds = discoveredLoreIds.toSet(),
        activeStoryBanner = activeStoryBanner,
        minimapMarkers = markers,
        isCampaignCompleted = isCampaignCompleted,
        isPlayerDead = currentHp <= 0f
      )
    )
  }

  private fun computeCurrentObjective(): Pair<String, Float> {
    return when {
      !hasAwakenedAltar -> Pair(
        "Altar do Despertar (Cap. I)",
        dist2D(playerX, playerZ, 0f, AuroraWorldBlueprint.AWAKENING_ALTAR_Z)
      )
      BossArchetype.IGNISUR !in combat.defeatedBosses -> Pair(
        "Derrote Ignisur no Reino das Cinzas",
        dist2D(playerX, playerZ, BossArchetype.IGNISUR.arenaX, BossArchetype.IGNISUR.arenaZ)
      )
      BossArchetype.VORGHAN !in combat.defeatedBosses -> Pair(
        "Enfrente Vorghan, o Colosso de Pedra",
        dist2D(playerX, playerZ, BossArchetype.VORGHAN.arenaX, BossArchetype.VORGHAN.arenaZ)
      )
      BossArchetype.VALKETH !in combat.defeatedBosses -> Pair(
        "Liberte o Coração de Aurora de Val'Keth",
        dist2D(playerX, playerZ, BossArchetype.VALKETH.arenaX, BossArchetype.VALKETH.arenaZ)
      )
      else -> Pair("Reinos Restaurados! Explore todas as Crônicas e Relíquias", 0f)
    }
  }

  private fun dist2D(x1: Float, z1: Float, x2: Float, z2: Float): Float {
    val dx = x1 - x2
    val dz = z1 - z2
    return sqrt(dx * dx + dz * dz)
  }

  private fun lerpAngle(from: Float, to: Float, weight: Float): Float {
    var diff = (to - from) % 360f
    if (diff > 180f) diff -= 360f
    if (diff < -180f) diff += 360f
    return from + diff * weight.coerceIn(0f, 1f)
  }
}
