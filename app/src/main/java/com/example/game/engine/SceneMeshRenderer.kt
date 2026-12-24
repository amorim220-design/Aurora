package com.example.game.engine

import android.opengl.GLES30
import android.opengl.Matrix
import com.example.game.model.BossArchetype
import com.example.game.model.ChapterZone
import com.example.game.model.EnemyArchetype
import com.example.game.model.MovementState
import com.example.game.world.AuroraLoreCatalog
import com.example.game.world.AuroraWorldBlueprint
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pipeline de renderização OpenGL ES 3.0 modular para Projeto Aurora.
 * Renderiza vales montanhosos, trilhas ramificadas, riachos animados, rios de lava,
 * pontes, torre de vigia, florestas variadas (pinheiros cônicos, carvalhos e árvores espirituais),
 * rochas, braseiros, flora mágica, cristais facetados, 6 inimigos e 3 chefões monumentais.
 */
class SceneMeshRenderer {

  class ParticleItem(
    var x: Float, var y: Float, var z: Float,
    var vx: Float, var vy: Float, var vz: Float,
    var r: Float, var g: Float, var b: Float,
    var life: Float, var maxLife: Float
  )

  private val primitives = ScenePrimitives()

  private var shaderProgram = 0
  private var particleProgram = 0

  private var uMVPMatrixHandle = 0
  private var uMVMatrixHandle = 0
  private var uModelMatrixHandle = 0
  private var uColorHandle = 0
  private var uEmissionColorHandle = 0
  private var uSunDirHandle = 0
  private var uSunColorHandle = 0
  private var uAmbientSkyHandle = 0
  private var uAmbientGroundHandle = 0
  private var uPlayerPosHandle = 0
  private var uFogColorHandle = 0
  private var uTimeHandle = 0
  private var uSurfaceModeHandle = 0

  private var uParticleMVPHandle = 0

  private val modelMatrix = FloatArray(16)
  private val mvMatrix = FloatArray(16)
  private val mvpMatrix = FloatArray(16)

  private var particleBuffer: FloatBuffer? = null
  private var currentWorldTime = 0f

  fun init() {
    initShaders()
    primitives.init()
  }

  fun beginFrame(
    chapter: ChapterZone,
    playerX: Float,
    playerY: Float,
    playerZ: Float,
    worldTime: Float
  ) {
    currentWorldTime = worldTime
    val (fog, sunColor, skyAmbient, groundAmbient) = when (chapter) {
      ChapterZone.CHAPTER_1_AWAKENING -> arrayOf(
        floatArrayOf(0.22f, 0.34f, 0.48f),
        floatArrayOf(0.96f, 0.97f, 1.00f),
        floatArrayOf(0.58f, 0.70f, 0.84f),
        floatArrayOf(0.32f, 0.42f, 0.36f)
      )
      ChapterZone.CHAPTER_2_ASH_REALM -> arrayOf(
        floatArrayOf(0.40f, 0.22f, 0.18f),
        floatArrayOf(1.00f, 0.80f, 0.62f),
        floatArrayOf(0.68f, 0.46f, 0.40f),
        floatArrayOf(0.42f, 0.26f, 0.22f)
      )
      ChapterZone.CHAPTER_3_COLOSSUS -> arrayOf(
        floatArrayOf(0.26f, 0.36f, 0.50f),
        floatArrayOf(0.92f, 0.96f, 1.00f),
        floatArrayOf(0.56f, 0.68f, 0.86f),
        floatArrayOf(0.34f, 0.39f, 0.48f)
      )
      ChapterZone.CHAPTER_4_HEART_OF_AURORA -> arrayOf(
        floatArrayOf(0.24f, 0.38f, 0.62f),
        floatArrayOf(0.95f, 0.98f, 1.00f),
        floatArrayOf(0.64f, 0.78f, 0.96f),
        floatArrayOf(0.38f, 0.48f, 0.64f)
      )
    }

    GLES30.glClearColor(fog[0], fog[1], fog[2], 1.0f)
    GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

    GLES30.glUseProgram(shaderProgram)
    val sunDir = floatArrayOf(0.45f, 0.82f, 0.36f)
    val playerLightPos = floatArrayOf(playerX, playerY + 2.4f, playerZ)
    GLES30.glUniform3fv(uSunDirHandle, 1, sunDir, 0)
    GLES30.glUniform3fv(uSunColorHandle, 1, sunColor, 0)
    GLES30.glUniform3fv(uAmbientSkyHandle, 1, skyAmbient, 0)
    GLES30.glUniform3fv(uAmbientGroundHandle, 1, groundAmbient, 0)
    GLES30.glUniform3fv(uPlayerPosHandle, 1, playerLightPos, 0)
    GLES30.glUniform3fv(uFogColorHandle, 1, fog, 0)
    GLES30.glUniform1f(uTimeHandle, worldTime)
    GLES30.glUniform1i(uSurfaceModeHandle, 0)
  }

  fun renderWorld(
    proj: FloatArray,
    view: FloatArray,
    crystalRotY: Float,
    discoveredLore: Set<String>,
    collectedRelics: Set<String>,
    isCampaignCompleted: Boolean
  ) {
    val noEmit = floatArrayOf(0f, 0f, 0f, 0f)

    // 1. Terrenos largos dos 4 Capítulos (112m de largura cercados por cadeias de montanhas)
    drawBox(proj, view, 0f, -0.06f, -27f, 114f, 0.12f, 94f, floatArrayOf(0.21f, 0.37f, 0.24f, 1f), noEmit)
    drawBox(proj, view, 0f, -0.06f, -109f, 114f, 0.12f, 78f, floatArrayOf(0.33f, 0.24f, 0.24f, 1f), noEmit)
    drawBox(proj, view, 0f, -0.06f, -181.5f, 114f, 0.12f, 67f, floatArrayOf(0.27f, 0.32f, 0.41f, 1f), noEmit)
    drawBox(proj, view, 0f, -0.06f, -250f, 114f, 0.12f, 74f, floatArrayOf(0.24f, 0.34f, 0.54f, 1f), noEmit)

    GLES30.glUniform1i(uSurfaceModeHandle, 3)
    // 2. Trilhas ramificadas, praças circulares e pátios elevados
    for (seg in AuroraWorldBlueprint.pathSegments) {
      Matrix.setIdentityM(modelMatrix, 0)
      Matrix.translateM(modelMatrix, 0, seg.x, seg.elevationY, seg.z)
      if (seg.rotY != 0f) Matrix.rotateM(modelMatrix, 0, seg.rotY, 0f, 1f, 0f)
      Matrix.scaleM(modelMatrix, 0, seg.width, 0.06f, seg.length)
      val mesh = if (seg.isCircular) primitives.cylinder else primitives.cube
      drawModel(proj, view, modelMatrix, mesh, seg.color, noEmit)
    }

    // Arenas monumentais de Ignisur e Vorghan
    drawCylinder(proj, view, 0f, 0.09f, BossArchetype.IGNISUR.arenaZ, 28f, 0.22f, 28f, floatArrayOf(0.40f, 0.28f, 0.26f, 1f), floatArrayOf(0.48f, 0.18f, 0.05f, 0.32f))
    drawCylinder(proj, view, 0f, 0.12f, BossArchetype.VORGHAN.arenaZ, 41f, 0.26f, 41f, floatArrayOf(0.42f, 0.48f, 0.58f, 1f), floatArrayOf(0.08f, 0.32f, 0.65f, 0.28f))
    drawCylinder(proj, view, 0f, 0.26f, BossArchetype.VORGHAN.arenaZ, 26f, 0.06f, 26f, floatArrayOf(0.32f, 0.56f, 0.78f, 1f), floatArrayOf(0.15f, 0.62f, 0.98f, 0.45f))

    // 3. Riachos Encantados, Lagoas, Rios de Lava e Espelhos d'Água (shader animado!)
    for (wz in AuroraWorldBlueprint.waterZones) {
      GLES30.glUniform1i(uSurfaceModeHandle, if (wz.isLava) 2 else 1)
      val col = if (wz.isLava) floatArrayOf(0.98f, 0.38f, 0.08f, 1f) else floatArrayOf(0.14f, 0.56f, 0.82f, 1f)
      val emi = if (wz.isLava) floatArrayOf(0.95f, 0.35f, 0.05f, 0.85f) else floatArrayOf(0.12f, 0.46f, 0.78f, 0.42f)
      drawBox(proj, view, wz.x, 0.05f, wz.z, wz.width, 0.05f, wz.length, col, emi)
    }
    GLES30.glUniform1i(uSurfaceModeHandle, 0)

    // 4. Pontes arquitetônicas com parapeitos e lanternas de canto
    for (b in AuroraWorldBlueprint.bridges) {
      drawBox(proj, view, b.x, 0.20f, b.z, b.width, 0.26f, b.length, b.deckColor, noEmit)
      val halfW = b.width * 0.46f
      val halfL = b.length * 0.44f
      drawBox(proj, view, b.x - halfW, 0.72f, b.z, 0.42f, 0.82f, b.length, b.railColor, noEmit)
      drawBox(proj, view, b.x + halfW, 0.72f, b.z, 0.42f, 0.82f, b.length, b.railColor, noEmit)
      for (sx in listOf(-halfW, halfW)) {
        for (sz in listOf(-halfL, halfL)) {
          drawBox(proj, view, b.x + sx, 1.15f, b.z + sz, 0.65f, 1.65f, 0.65f, b.railColor, noEmit)
          drawFloatingCrystal(proj, view, b.x + sx, 2.25f, b.z + sz, 0.38f, 0.45f, crystalRotY * 1.3f, b.glowColor, b.glowColor)
        }
      }
    }

    // 5. Floresta Densa (Pinheiros cônicos em 3 camadas, Carvalhos antigos e Árvores Espirituais)
    for (tree in AuroraWorldBlueprint.trees) {
      renderTree(proj, view, tree)
    }

    // 6. Rochas, Aglomerados de Musgo, Espirais Vulcânicas, Cristais e Montanhas de Contorno
    for (rock in AuroraWorldBlueprint.rocks) {
      Matrix.setIdentityM(modelMatrix, 0)
      val yOffset = if (rock.isSpire) rock.scaleY * 0.48f else rock.scaleY * 0.40f
      Matrix.translateM(modelMatrix, 0, rock.x, yOffset, rock.z)
      Matrix.rotateM(modelMatrix, 0, rock.rotY, 0f, 1f, 0f)
      Matrix.scaleM(modelMatrix, 0, rock.scaleX, rock.scaleY, rock.scaleZ)
      val mesh = if (rock.isSpire) primitives.cone else primitives.cube
      drawModel(proj, view, modelMatrix, mesh, rock.color, rock.emission)
    }

    // 7. Ruínas, Torre de Vigia, Portais, Colunas Caídas e Colunatas Celestiais
    for (p in AuroraWorldBlueprint.pillars) {
      Matrix.setIdentityM(modelMatrix, 0)
      val cy = p.baseY + p.height * 0.5f
      Matrix.translateM(modelMatrix, 0, p.x, cy, p.z)
      if (p.rotY != 0f) Matrix.rotateM(modelMatrix, 0, p.rotY, 0f, 1f, 0f)
      if (p.tiltZ != 0f) Matrix.rotateM(modelMatrix, 0, p.tiltZ, 0f, 0f, 1f)
      Matrix.scaleM(modelMatrix, 0, p.width, p.height, p.depth)
      drawModel(proj, view, modelMatrix, primitives.cube, p.baseColor, p.emissionColor)
    }

    // 8. Braseiros Flamejantes & Lanternas Arcanas
    val flicker = 0.88f + sin(currentWorldTime * 9.5f) * 0.14f
    for (br in AuroraWorldBlueprint.braziers) {
      val sc = br.scale
      drawCylinder(proj, view, br.x, 0.55f * sc, br.z, 0.95f * sc, 1.1f * sc, 0.95f * sc, floatArrayOf(0.42f, 0.45f, 0.52f, 1f), noEmit)
      drawCylinder(proj, view, br.x, 1.18f * sc, br.z, 1.35f * sc, 0.30f * sc, 1.35f * sc, floatArrayOf(0.28f, 0.30f, 0.36f, 1f), noEmit)
      val coreCol = if (br.isFire) floatArrayOf(1.0f, 0.55f, 0.14f, 1f) else floatArrayOf(0.32f, 0.88f, 1.0f, 1f)
      val coreEmit = if (br.isFire) floatArrayOf(1.0f, 0.52f, 0.12f, 1.55f * flicker) else floatArrayOf(0.25f, 0.82f, 1.0f, 1.45f * flicker)
      drawFloatingCrystal(proj, view, br.x, 1.85f * sc, br.z, 0.58f * sc * flicker, 0.85f * sc * flicker, crystalRotY * 1.6f, coreCol, coreEmit)
    }

    // 9. Flora Mágica (Agrupamentos de Cogumelos Luminosos)
    for (fl in AuroraWorldBlueprint.flora) {
      val s = fl.scale
      val stemCol = floatArrayOf(0.75f, 0.82f, 0.86f, 1f)
      val capEmit = floatArrayOf(fl.color[0], fl.color[1], fl.color[2], 0.95f)
      val offsets = listOf(Triple(0f, 0f, 1.0f), Triple(0.55f * s, 0.35f * s, 0.72f), Triple(-0.45f * s, 0.42f * s, 0.62f))
      for ((ox, oz, mult) in offsets) {
        val h = 0.75f * s * mult
        drawCylinder(proj, view, fl.x + ox, h * 0.5f, fl.z + oz, 0.20f * s * mult, h, 0.20f * s * mult, stemCol, noEmit)
        drawCone(proj, view, fl.x + ox, h + 0.18f * s * mult, fl.z + oz, 0.85f * s * mult, 0.45f * s * mult, 0.85f * s * mult, fl.color, capEmit)
      }
    }

    // 10. Altar do Despertar (Fim do Cap 1)
    drawCylinder(proj, view, 0f, 0.38f, AuroraWorldBlueprint.AWAKENING_ALTAR_Z, 10.2f, 0.76f, 10.2f, floatArrayOf(0.46f, 0.52f, 0.62f, 1f), floatArrayOf(0.10f, 0.45f, 0.82f, 0.42f))
    drawFloatingCrystal(proj, view, 0f, 2.7f, AuroraWorldBlueprint.AWAKENING_ALTAR_Z, 1.3f, 2.3f, crystalRotY, floatArrayOf(0.35f, 0.90f, 1.0f, 1f), floatArrayOf(0.35f, 0.88f, 1.0f, 1.45f))

    // 11. Cristal Supremo do Coração de Aurora (Fim do Cap 4)
    val heartGlow = if (isCampaignCompleted) floatArrayOf(0.48f, 0.96f, 1.0f, 2.2f) else floatArrayOf(0.28f, 0.78f, 1.0f, 1.45f)
    drawCylinder(proj, view, 0f, 0.52f, AuroraWorldBlueprint.HEART_CRYSTAL_Z, 12f, 1.05f, 12f, floatArrayOf(0.82f, 0.88f, 0.96f, 1f), floatArrayOf(0.20f, 0.72f, 1.0f, 0.45f))
    drawFloatingCrystal(proj, view, 0f, 4.1f, AuroraWorldBlueprint.HEART_CRYSTAL_Z, 2.2f, 4.0f, crystalRotY * 1.2f, floatArrayOf(0.45f, 0.95f, 1.0f, 1f), heartGlow)

    // 12. Santuários de Cura (Fontes Esmeralda-Ciano)
    for (s in AuroraWorldBlueprint.sanctuaries) {
      drawCylinder(proj, view, s.x, 0.35f, s.z, 3.8f, 0.7f, 3.8f, floatArrayOf(0.44f, 0.54f, 0.60f, 1f), floatArrayOf(0.10f, 0.78f, 0.58f, 0.45f))
      drawFloatingCrystal(proj, view, s.x, 2.0f, s.z, 0.80f, 1.35f, crystalRotY * 1.4f, floatArrayOf(0.22f, 0.98f, 0.72f, 1f), floatArrayOf(0.18f, 0.95f, 0.68f, 1.4f))
    }

    // 13. Relíquias de Exploração Lateral (Cristais Dourados Facetados)
    for (r in AuroraWorldBlueprint.relics) {
      if (r.id !in collectedRelics) {
        drawCylinder(proj, view, r.x, 0.30f, r.z, 2.6f, 0.6f, 2.6f, floatArrayOf(0.50f, 0.44f, 0.34f, 1f), noEmit)
        drawFloatingCrystal(proj, view, r.x, 1.9f, r.z, 0.95f, 1.45f, -crystalRotY * 1.8f, floatArrayOf(1.0f, 0.86f, 0.30f, 1f), floatArrayOf(1.0f, 0.80f, 0.22f, 1.55f))
      }
    }

    // 14. Monólitos de História (Lore)
    for (lore in AuroraLoreCatalog.loreEntries) {
      val discovered = lore.id in discoveredLore
      val emit = if (discovered) floatArrayOf(0.18f, 0.62f, 1.0f, 0.52f) else floatArrayOf(1.0f, 0.84f, 0.32f, 1.25f)
      drawBox(proj, view, lore.worldX, 1.6f, lore.worldZ, 1.2f, 3.2f, 0.65f, floatArrayOf(0.46f, 0.50f, 0.60f, 1f), emit)
      if (!discovered) {
        drawFloatingCrystal(proj, view, lore.worldX, 3.9f, lore.worldZ, 0.58f, 0.88f, crystalRotY * 2f, floatArrayOf(1.0f, 0.90f, 0.42f, 1f), floatArrayOf(1.0f, 0.85f, 0.32f, 1.65f))
      }
    }
  }

  private fun renderTree(proj: FloatArray, view: FloatArray, tree: AuroraWorldBlueprint.TreeProp) {
    val noEmit = floatArrayOf(0f, 0f, 0f, 0f)
    when (tree.style) {
      AuroraWorldBlueprint.TreeStyle.PINE -> {
        drawCylinder(proj, view, tree.x, tree.height * 0.32f, tree.z, 0.95f, tree.height * 0.64f, 0.95f, floatArrayOf(0.40f, 0.28f, 0.20f, 1f), noEmit)
        drawCone(proj, view, tree.x, tree.height * 0.48f, tree.z, 4.6f, 3.4f, 4.6f, floatArrayOf(0.14f, 0.38f, 0.24f, 1f), noEmit)
        drawCone(proj, view, tree.x, tree.height * 0.68f, tree.z, 3.6f, 3.0f, 3.6f, floatArrayOf(0.17f, 0.44f, 0.28f, 1f), noEmit)
        drawCone(proj, view, tree.x, tree.height * 0.87f, tree.z, 2.4f, 2.5f, 2.4f, floatArrayOf(0.22f, 0.50f, 0.32f, 1f), noEmit)
      }
      AuroraWorldBlueprint.TreeStyle.OAK -> {
        // Tronco largo com base de raízes e copa orgânica em 3 volumes
        drawCylinder(proj, view, tree.x, tree.height * 0.34f, tree.z, 1.35f, tree.height * 0.68f, 1.35f, floatArrayOf(0.44f, 0.32f, 0.22f, 1f), noEmit)
        drawCone(proj, view, tree.x, 0.75f, tree.z, 2.4f, 1.5f, 2.4f, floatArrayOf(0.38f, 0.28f, 0.19f, 1f), noEmit)
        drawBox(proj, view, tree.x, tree.height * 0.72f, tree.z, 4.6f, 3.0f, 4.6f, floatArrayOf(0.18f, 0.45f, 0.27f, 1f), noEmit)
        drawBox(proj, view, tree.x + 1.4f, tree.height * 0.80f, tree.z - 0.8f, 3.2f, 2.4f, 3.2f, floatArrayOf(0.23f, 0.50f, 0.30f, 1f), noEmit)
        drawBox(proj, view, tree.x - 1.3f, tree.height * 0.67f, tree.z + 1.0f, 3.0f, 2.2f, 3.0f, floatArrayOf(0.15f, 0.40f, 0.24f, 1f), noEmit)
      }
      AuroraWorldBlueprint.TreeStyle.SPIRIT -> {
        // Árvore Espiritual Ancestral (casca prateada e folhagem ciano luminosa)
        drawCylinder(proj, view, tree.x, tree.height * 0.35f, tree.z, 1.15f, tree.height * 0.70f, 1.15f, floatArrayOf(0.62f, 0.68f, 0.76f, 1f), noEmit)
        val spiritEmit = floatArrayOf(0.14f, 0.58f, 0.85f, 0.52f)
        drawCone(proj, view, tree.x, tree.height * 0.62f, tree.z, 5.0f, 3.4f, 5.0f, floatArrayOf(0.22f, 0.66f, 0.76f, 1f), spiritEmit)
        drawCone(proj, view, tree.x, tree.height * 0.84f, tree.z, 3.4f, 2.8f, 3.4f, floatArrayOf(0.32f, 0.82f, 0.92f, 1f), spiritEmit)
      }
    }
  }

  fun renderEnemies(proj: FloatArray, view: FloatArray, enemies: List<CombatSimulation.EnemyEntity>) {
    for (e in enemies) {
      if (!e.isAlive) continue
      val s = e.archetype.bodyScale
      val bob = sin(e.animTime) * 0.08f
      val flash = e.hitFlashTimer > 0f

      val baseM = FloatArray(16)
      Matrix.setIdentityM(baseM, 0)
      Matrix.translateM(baseM, 0, e.x, bob, e.z)
      Matrix.rotateM(baseM, 0, e.rotY, 0f, 1f, 0f)

      val (bodyCol, accentEmit) = when (e.archetype) {
        EnemyArchetype.ASH_WARRIOR -> Pair(floatArrayOf(0.55f, 0.40f, 0.36f, 1f), floatArrayOf(0.95f, 0.35f, 0.10f, 0.75f))
        EnemyArchetype.SHADOW_MAGE -> Pair(floatArrayOf(0.36f, 0.25f, 0.52f, 1f), floatArrayOf(0.72f, 0.28f, 1.0f, 1.15f))
        EnemyArchetype.RUNIC_LURKER -> Pair(floatArrayOf(0.32f, 0.34f, 0.44f, 1f), floatArrayOf(1.0f, 0.18f, 0.24f, 1.2f))
        EnemyArchetype.MAGMA_HOUND -> Pair(floatArrayOf(0.52f, 0.26f, 0.18f, 1f), floatArrayOf(1.0f, 0.48f, 0.08f, 1.3f))
        EnemyArchetype.FROST_GOLEM -> Pair(floatArrayOf(0.58f, 0.82f, 0.95f, 1f), floatArrayOf(0.35f, 0.85f, 1.0f, 0.85f))
        EnemyArchetype.VOID_HORROR -> Pair(floatArrayOf(0.42f, 0.22f, 0.58f, 1f), floatArrayOf(0.78f, 0.25f, 1.0f, 1.3f))
      }
      val finalCol = if (flash) floatArrayOf(1f, 0.95f, 0.95f, 1f) else bodyCol
      val finalEmit = if (flash) floatArrayOf(1f, 0.8f, 0.8f, 1.6f) else accentEmit

      val torso = baseM.clone()
      Matrix.translateM(torso, 0, 0f, 0.95f * s, 0f)
      if (e.archetype == EnemyArchetype.RUNIC_LURKER || e.archetype == EnemyArchetype.MAGMA_HOUND) {
        Matrix.scaleM(torso, 0, 0.7f * s, 0.65f * s, 1.35f * s)
      } else {
        Matrix.scaleM(torso, 0, 0.82f * s, 1.15f * s, 0.6f * s)
      }
      drawModel(proj, view, torso, primitives.cube, finalCol, floatArrayOf(0f, 0f, 0f, 0f))

      val head = baseM.clone()
      val headY = if (e.archetype == EnemyArchetype.RUNIC_LURKER || e.archetype == EnemyArchetype.MAGMA_HOUND) 1.05f * s else 1.75f * s
      val headZ = if (e.archetype == EnemyArchetype.RUNIC_LURKER || e.archetype == EnemyArchetype.MAGMA_HOUND) -0.65f * s else 0f
      Matrix.translateM(head, 0, 0f, headY, headZ)
      Matrix.scaleM(head, 0, 0.45f * s, 0.45f * s, 0.45f * s)
      drawModel(proj, view, head, primitives.cube, finalCol, finalEmit)

      if (e.hp < e.maxHp) {
        val ratio = (e.hp / e.maxHp).coerceIn(0.05f, 1f)
        drawBox(proj, view, e.x, 2.4f * s, e.z, 1.2f * ratio, 0.14f, 0.14f, floatArrayOf(0.95f, 0.15f, 0.18f, 1f), floatArrayOf(0.95f, 0.15f, 0.18f, 1.2f))
      }
    }
  }

  fun renderBosses(proj: FloatArray, view: FloatArray, bosses: List<CombatSimulation.BossEntity>) {
    for (boss in bosses) {
      if (!boss.isAlive) continue
      val s = boss.archetype.scale
      val flash = boss.hitFlashTimer > 0f
      val windupLift = if (boss.isWindingUp) 0.55f else 0f
      val breathe = sin(boss.animTime) * 0.12f

      val baseM = FloatArray(16)
      Matrix.setIdentityM(baseM, 0)
      Matrix.translateM(baseM, 0, boss.x, breathe, boss.z)
      Matrix.rotateM(baseM, 0, boss.rotY, 0f, 1f, 0f)

      when (boss.archetype) {
        BossArchetype.VORGHAN -> renderVorghanColossus(proj, view, baseM, s, flash, boss.isWindingUp, windupLift)
        BossArchetype.IGNISUR -> renderIgnisurBoss(proj, view, baseM, s, flash, boss.isWindingUp, boss.animTime)
        BossArchetype.VALKETH -> renderValkethBoss(proj, view, baseM, s, flash, boss.animTime)
      }
    }
  }

  private fun renderVorghanColossus(
    proj: FloatArray, view: FloatArray, baseM: FloatArray, s: Float,
    flash: Boolean, windingUp: Boolean, windupLift: Float
  ) {
    val granite = if (flash) floatArrayOf(0.95f, 0.98f, 1f, 1f) else floatArrayOf(0.46f, 0.52f, 0.60f, 1f)
    val darkGranite = floatArrayOf(0.32f, 0.37f, 0.45f, 1f)
    val coreEmit = if (windingUp) floatArrayOf(0.35f, 0.92f, 1.0f, 3.0f) else floatArrayOf(0.18f, 0.78f, 1.0f, 2.0f)
    val noEmit = floatArrayOf(0f, 0f, 0f, 0f)

    for (side in listOf(-0.45f, 0.45f)) {
      val leg = baseM.clone()
      Matrix.translateM(leg, 0, side * s, 0.75f * s, 0f)
      Matrix.scaleM(leg, 0, 0.46f * s, 1.5f * s, 0.55f * s)
      drawModel(proj, view, leg, primitives.cube, darkGranite, noEmit)
    }

    val torso = baseM.clone()
    Matrix.translateM(torso, 0, 0f, 1.85f * s, 0f)
    Matrix.scaleM(torso, 0, 1.45f * s, 1.25f * s, 0.95f * s)
    drawModel(proj, view, torso, primitives.cube, granite, noEmit)

    // Núcleo azul brilhante no peito de Vorghan
    val core = baseM.clone()
    Matrix.translateM(core, 0, 0f, 1.92f * s, -0.48f * s)
    Matrix.scaleM(core, 0, 0.58f * s, 0.58f * s, 0.28f * s)
    drawModel(proj, view, core, primitives.crystal, floatArrayOf(0.3f, 0.9f, 1f, 1f), coreEmit)

    // Elmo fechado de granito com fenda para olhos azuis
    val helmet = baseM.clone()
    Matrix.translateM(helmet, 0, 0f, 2.82f * s, 0f)
    Matrix.scaleM(helmet, 0, 0.62f * s, 0.72f * s, 0.62f * s)
    drawModel(proj, view, helmet, primitives.cube, darkGranite, noEmit)

    for (eyeX in listOf(-0.14f, 0.14f)) {
      val eye = baseM.clone()
      Matrix.translateM(eye, 0, eyeX * s, 2.84f * s, -0.32f * s)
      Matrix.scaleM(eye, 0, 0.13f * s, 0.08f * s, 0.06f * s)
      drawModel(proj, view, eye, primitives.cube, floatArrayOf(0.35f, 0.95f, 1f, 1f), coreEmit)
    }

    for (side in listOf(-0.92f, 0.92f)) {
      val pauldron = baseM.clone()
      Matrix.translateM(pauldron, 0, side * s, 2.25f * s, 0f)
      Matrix.scaleM(pauldron, 0, 0.62f * s, 0.55f * s, 0.68f * s)
      drawModel(proj, view, pauldron, primitives.cube, granite, floatArrayOf(0.1f, 0.45f, 0.8f, 0.4f))
    }

    val axeAngle = if (windingUp) -55f else 20f
    val axeHandle = baseM.clone()
    Matrix.translateM(axeHandle, 0, 0.95f * s, (1.55f + windupLift) * s, -0.65f * s)
    Matrix.rotateM(axeHandle, 0, axeAngle, 1f, 0f, 0f)
    Matrix.scaleM(axeHandle, 0, 0.18f * s, 2.5f * s, 0.18f * s)
    drawModel(proj, view, axeHandle, primitives.cube, darkGranite, noEmit)

    val axeBlade = baseM.clone()
    Matrix.translateM(axeBlade, 0, 0.95f * s, (2.25f + windupLift) * s, -1.05f * s)
    Matrix.rotateM(axeBlade, 0, axeAngle, 1f, 0f, 0f)
    Matrix.scaleM(axeBlade, 0, 0.16f * s, 1.1f * s, 1.35f * s)
    drawModel(proj, view, axeBlade, primitives.cube, granite, coreEmit)
  }

  private fun renderIgnisurBoss(
    proj: FloatArray, view: FloatArray, baseM: FloatArray, s: Float,
    flash: Boolean, windingUp: Boolean, animTime: Float
  ) {
    val armor = if (flash) floatArrayOf(1f, 0.9f, 0.8f, 1f) else floatArrayOf(0.34f, 0.24f, 0.26f, 1f)
    val flameEmit = if (windingUp) floatArrayOf(1.0f, 0.48f, 0.08f, 2.4f) else floatArrayOf(0.95f, 0.36f, 0.08f, 1.4f)

    val torso = baseM.clone()
    Matrix.translateM(torso, 0, 0f, 1.5f * s, 0f)
    Matrix.scaleM(torso, 0, 1.0f * s, 1.4f * s, 0.7f * s)
    drawModel(proj, view, torso, primitives.cube, armor, floatArrayOf(0.5f, 0.15f, 0.02f, 0.5f))

    val head = baseM.clone()
    Matrix.translateM(head, 0, 0f, 2.45f * s, 0f)
    Matrix.scaleM(head, 0, 0.5f * s, 0.55f * s, 0.5f * s)
    drawModel(proj, view, head, primitives.cube, armor, flameEmit)

    val wingFlap = sin(animTime * 1.4f) * 14f
    for (side in listOf(-1f, 1f)) {
      val wing = baseM.clone()
      Matrix.translateM(wing, 0, side * 1.15f * s, 1.95f * s, 0.45f * s)
      Matrix.rotateM(wing, 0, side * (22f + wingFlap), 0f, 0f, 1f)
      Matrix.scaleM(wing, 0, 1.55f * s, 0.95f * s, 0.14f * s)
      drawModel(proj, view, wing, primitives.cube, floatArrayOf(0.32f, 0.14f, 0.08f, 1f), flameEmit)
    }

    val sword = baseM.clone()
    Matrix.translateM(sword, 0, 0.85f * s, 1.65f * s, -0.75f * s)
    Matrix.rotateM(sword, 0, if (windingUp) -45f else 25f, 1f, 0f, 0f)
    Matrix.scaleM(sword, 0, 0.16f * s, 2.3f * s, 0.14f * s)
    drawModel(proj, view, sword, primitives.cube, floatArrayOf(1.0f, 0.65f, 0.18f, 1f), flameEmit)
  }

  private fun renderValkethBoss(
    proj: FloatArray, view: FloatArray, baseM: FloatArray, s: Float,
    flash: Boolean, animTime: Float
  ) {
    val marble = if (flash) floatArrayOf(1f, 1f, 1f, 1f) else floatArrayOf(0.84f, 0.88f, 0.96f, 1f)
    val voidEmit = floatArrayOf(0.55f, 0.28f, 1.0f, 1.8f)
    val hoverY = 0.85f + sin(animTime) * 0.28f

    val body = baseM.clone()
    Matrix.translateM(body, 0, 0f, (1.5f + hoverY * 0.3f) * s, 0f)
    Matrix.scaleM(body, 0, 0.95f * s, 1.55f * s, 0.72f * s)
    drawModel(proj, view, body, primitives.cube, marble, floatArrayOf(0.25f, 0.6f, 1.0f, 0.5f))

    for (i in 0 until 4) {
      val ang = animTime * 1.4f + (i * PI.toFloat() / 2f)
      val cx = cos(ang) * 1.45f * s
      val cy = (2.1f + sin(ang * 2f) * 0.25f) * s
      val cz = sin(ang) * 1.45f * s
      val crystal = baseM.clone()
      Matrix.translateM(crystal, 0, cx, cy, cz)
      Matrix.scaleM(crystal, 0, 0.42f * s, 0.85f * s, 0.42f * s)
      drawModel(proj, view, crystal, primitives.crystal, floatArrayOf(0.60f, 0.38f, 1.0f, 1f), voidEmit)
    }
  }

  fun renderProjectilesAndShockwaves(
    proj: FloatArray, view: FloatArray,
    projectiles: List<CombatSimulation.EnemyProjectile>,
    shockwaves: List<CombatSimulation.ShockwaveRing>
  ) {
    for (p in projectiles) {
      val col = floatArrayOf(p.colorR, p.colorG, p.colorB, 1f)
      val emi = floatArrayOf(p.colorR, p.colorG, p.colorB, 2.2f)
      drawFloatingCrystal(proj, view, p.x, p.y, p.z, 0.65f, 0.65f, currentWorldTime * 240f, col, emi)
    }
    for (ring in shockwaves) {
      val segments = 24
      val col = floatArrayOf(ring.colorR, ring.colorG, ring.colorB, 1f)
      val emi = floatArrayOf(ring.colorR, ring.colorG, ring.colorB, 2.0f)
      for (i in 0 until segments) {
        val ang = (i.toFloat() / segments) * 2f * PI.toFloat()
        val rx = ring.x + cos(ang) * ring.radius
        val rz = ring.z + sin(ang) * ring.radius
        drawBox(proj, view, rx, 0.35f, rz, 0.85f, 0.42f, 0.85f, col, emi)
      }
    }
  }

  fun renderCharacter(
    proj: FloatArray, view: FloatArray,
    x: Float, y: Float, z: Float, rotY: Float,
    state: MovementState, isInvulnerable: Boolean, hurtFlash: Boolean,
    walkCycleTime: Float, attackTimer: Float
  ) {
    val rotMatrix = FloatArray(16)
    Matrix.setIdentityM(rotMatrix, 0)
    Matrix.translateM(rotMatrix, 0, x, y, z)
    Matrix.rotateM(rotMatrix, 0, rotY, 0f, 1f, 0f)

    val landSquashY = if (state == MovementState.LAND) 0.78f else 1.0f
    val noEmit = floatArrayOf(0f, 0f, 0f, 0f)

    // Halo arcano sob o protagonista
    drawCylinder(
      proj, view, x, y + 0.06f, z, 1.55f, 0.04f, 1.55f,
      floatArrayOf(0.28f, 0.78f, 1.0f, 1f),
      floatArrayOf(0.22f, 0.76f, 1.0f, 0.85f)
    )

    val bodyColor = when {
      hurtFlash -> floatArrayOf(1.0f, 0.30f, 0.30f, 1f)
      isInvulnerable -> floatArrayOf(0.45f, 0.88f, 1.0f, 1f)
      else -> floatArrayOf(0.36f, 0.46f, 0.64f, 1f)
    }

    val torsoM = rotMatrix.clone()
    Matrix.translateM(torsoM, 0, 0f, 1.15f * landSquashY, 0f)
    Matrix.scaleM(torsoM, 0, 0.72f, 0.85f * landSquashY, 0.45f)
    drawModel(proj, view, torsoM, primitives.cube, bodyColor, if (isInvulnerable) floatArrayOf(0.25f, 0.75f, 1f, 1.1f) else floatArrayOf(0.08f, 0.25f, 0.48f, 0.25f))

    val capeM = rotMatrix.clone()
    val capeTilt = if (state == MovementState.RUN) 32f else 10f
    Matrix.translateM(capeM, 0, 0f, 1.1f * landSquashY, 0.28f)
    Matrix.rotateM(capeM, 0, capeTilt, 1f, 0f, 0f)
    Matrix.scaleM(capeM, 0, 0.78f, 1.15f, 0.12f)
    drawModel(proj, view, capeM, primitives.cube, floatArrayOf(0.22f, 0.30f, 0.48f, 1f), floatArrayOf(0.06f, 0.20f, 0.42f, 0.22f))

    val headM = rotMatrix.clone()
    Matrix.translateM(headM, 0, 0f, 1.82f * landSquashY, 0f)
    Matrix.scaleM(headM, 0, 0.42f, 0.45f, 0.42f)
    drawModel(proj, view, headM, primitives.cube, floatArrayOf(0.34f, 0.42f, 0.58f, 1f), floatArrayOf(0.18f, 0.65f, 1.0f, 0.55f))

    val legSwing = if (state in listOf(MovementState.WALK, MovementState.RUN)) sin(walkCycleTime) * 35f else 0f
    for ((lx, swing) in listOf(Pair(-0.22f, legSwing), Pair(0.22f, -legSwing))) {
      val legM = rotMatrix.clone()
      Matrix.translateM(legM, 0, lx, 0.45f * landSquashY, 0f)
      Matrix.rotateM(legM, 0, swing, 1f, 0f, 0f)
      Matrix.scaleM(legM, 0, 0.25f, 0.85f * landSquashY, 0.28f)
      drawModel(proj, view, legM, primitives.cube, floatArrayOf(0.26f, 0.32f, 0.44f, 1f), noEmit)
    }

    val swordM = rotMatrix.clone()
    if (state == MovementState.ATTACK) {
      val progress = (1.0f - (attackTimer / 0.42f)).coerceIn(0f, 1f)
      val slashAngle = -65f + progress * 145f
      Matrix.translateM(swordM, 0, 0.42f, 1.1f, -0.65f)
      Matrix.rotateM(swordM, 0, slashAngle, 0f, 1f, 0f)
      Matrix.rotateM(swordM, 0, 82f, 1f, 0f, 0f)
      Matrix.scaleM(swordM, 0, 0.14f, 1.85f, 0.08f)
      drawModel(proj, view, swordM, primitives.cube, floatArrayOf(0.35f, 0.88f, 1.0f, 1f), floatArrayOf(0.45f, 0.92f, 1.0f, 2.4f))
    } else {
      Matrix.translateM(swordM, 0, 0.24f, 1.35f, 0.32f)
      Matrix.rotateM(swordM, 0, 35f, 0f, 0f, 1f)
      Matrix.scaleM(swordM, 0, 0.1f, 1.45f, 0.08f)
      drawModel(proj, view, swordM, primitives.cube, floatArrayOf(0.55f, 0.65f, 0.75f, 1f), floatArrayOf(0.15f, 0.65f, 1.0f, 0.7f))
    }
  }

  fun renderParticles(proj: FloatArray, view: FloatArray, particles: List<ParticleItem>) {
    if (particles.isEmpty()) return

    GLES30.glUseProgram(particleProgram)
    GLES30.glEnable(GLES30.GL_BLEND)
    GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
    GLES30.glDepthMask(false)

    // Interleave position, colour and remaining lifetime in a reusable buffer.
    val stride = 7
    val count = particles.size * stride
    val data = particleBuffer?.takeIf { it.capacity() >= count }
      ?: ByteBuffer.allocateDirect(maxOf(256 * stride, count * 2) * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer().also { particleBuffer = it }
    data.clear()
    for (p in particles) {
      data.put(p.x).put(p.y).put(p.z)
      data.put(p.r).put(p.g).put(p.b).put((p.life / p.maxLife.coerceAtLeast(0.001f)).coerceIn(0f, 1f))
    }
    Matrix.multiplyMM(mvpMatrix, 0, proj, 0, view, 0)
    GLES30.glUniformMatrix4fv(uParticleMVPHandle, 1, false, mvpMatrix, 0)
    data.position(0)
    GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride * 4, data)
    data.position(3)
    GLES30.glVertexAttribPointer(1, 4, GLES30.GL_FLOAT, false, stride * 4, data)
    GLES30.glEnableVertexAttribArray(0)
    GLES30.glEnableVertexAttribArray(1)
    GLES30.glDrawArrays(GLES30.GL_POINTS, 0, particles.size)

    GLES30.glDepthMask(true)
    GLES30.glDisable(GLES30.GL_BLEND)
  }

  private fun drawFloatingCrystal(
    proj: FloatArray, view: FloatArray,
    x: Float, baseY: Float, z: Float, sx: Float, sy: Float, rotY: Float,
    col: FloatArray, emi: FloatArray
  ) {
    Matrix.setIdentityM(modelMatrix, 0)
    Matrix.translateM(modelMatrix, 0, x, baseY + sin(rotY * 0.05f) * 0.22f, z)
    Matrix.rotateM(modelMatrix, 0, rotY, 0f, 1f, 0f)
    Matrix.scaleM(modelMatrix, 0, sx, sy, sx)
    drawModel(proj, view, modelMatrix, primitives.crystal, col, emi)
  }

  private fun drawBox(
    proj: FloatArray, view: FloatArray,
    x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float,
    col: FloatArray, emi: FloatArray
  ) {
    Matrix.setIdentityM(modelMatrix, 0)
    Matrix.translateM(modelMatrix, 0, x, y, z)
    Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
    drawModel(proj, view, modelMatrix, primitives.cube, col, emi)
  }

  private fun drawCylinder(
    proj: FloatArray, view: FloatArray,
    x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float,
    col: FloatArray, emi: FloatArray
  ) {
    Matrix.setIdentityM(modelMatrix, 0)
    Matrix.translateM(modelMatrix, 0, x, y, z)
    Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
    drawModel(proj, view, modelMatrix, primitives.cylinder, col, emi)
  }

  private fun drawCone(
    proj: FloatArray, view: FloatArray,
    x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float,
    col: FloatArray, emi: FloatArray
  ) {
    Matrix.setIdentityM(modelMatrix, 0)
    Matrix.translateM(modelMatrix, 0, x, y, z)
    Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
    drawModel(proj, view, modelMatrix, primitives.cone, col, emi)
  }

  private fun drawModel(
    proj: FloatArray, view: FloatArray, m: FloatArray,
    mesh: ScenePrimitives.MeshData, col: FloatArray, emi: FloatArray
  ) {
    Matrix.multiplyMM(mvMatrix, 0, view, 0, m, 0)
    Matrix.multiplyMM(mvpMatrix, 0, proj, 0, mvMatrix, 0)

    GLES30.glUniformMatrix4fv(uMVPMatrixHandle, 1, false, mvpMatrix, 0)
    GLES30.glUniformMatrix4fv(uMVMatrixHandle, 1, false, mvMatrix, 0)
    GLES30.glUniformMatrix4fv(uModelMatrixHandle, 1, false, m, 0)
    GLES30.glUniform4fv(uColorHandle, 1, col, 0)
    GLES30.glUniform4fv(uEmissionColorHandle, 1, emi, 0)

    mesh.vertexBuffer.position(0)
    GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 0, mesh.vertexBuffer)
    GLES30.glEnableVertexAttribArray(0)

    mesh.normalBuffer.position(0)
    GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, 0, mesh.normalBuffer)
    GLES30.glEnableVertexAttribArray(1)

    GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, mesh.vertexCount)
  }

  private fun initShaders() {
    val vCode = """#version 300 es
      layout(location = 0) in vec3 a_Position;
      layout(location = 1) in vec3 a_Normal;
      uniform mat4 u_MVPMatrix;
      uniform mat4 u_MVMatrix;
      uniform mat4 u_ModelMatrix;
      out vec3 v_Position;
      out vec3 v_Normal;
      out float v_Distance;
      void main() {
        vec4 worldPos = u_ModelMatrix * vec4(a_Position, 1.0);
        v_Position = worldPos.xyz;
        // Correct for non-uniform scaling of rocks, trees and armour.
        mat3 basis = mat3(u_ModelMatrix);
        vec3 scale2 = vec3(dot(basis[0],basis[0]), dot(basis[1],basis[1]), dot(basis[2],basis[2]));
        v_Normal = normalize(basis * (a_Normal / max(scale2, vec3(0.000001))));
        vec4 eyePos = u_MVMatrix * vec4(a_Position, 1.0);
        v_Distance = length(eyePos.xyz);
        gl_Position = u_MVPMatrix * vec4(a_Position, 1.0);
      }
    """.trimIndent()

    val fCode = """#version 300 es
      precision highp float;
      in vec3 v_Position;
      in vec3 v_Normal;
      in float v_Distance;
      uniform vec4 u_Color;
      uniform vec4 u_EmissionColor;
      uniform vec3 u_SunDir;
      uniform vec3 u_SunColor;
      uniform vec3 u_AmbientSky;
      uniform vec3 u_AmbientGround;
      uniform vec3 u_PlayerPos;
      uniform vec3 u_FogColor;
      uniform float u_Time;
      uniform int u_SurfaceMode;
      out vec4 fragColor;
      void main() {
        vec3 N = normalize(v_Normal);
        vec3 sunDir = normalize(u_SunDir);
        float ndl = max(dot(N, sunDir), 0.0);
        float wrapDiff = clamp((dot(N, sunDir) + 0.35) / 1.35, 0.0, 1.0);
        float hemi = N.y * 0.5 + 0.5;
        vec3 ambient = mix(u_AmbientGround, u_AmbientSky, hemi);

        // Luz arcana dinâmica ao redor do protagonista
        vec3 toPlayer = u_PlayerPos - v_Position;
        float pDist = length(toPlayer);
        vec3 pDir = toPlayer / max(pDist, 0.001);
        float pAtten = 1.0 / (1.0 + 0.045 * pDist + 0.012 * pDist * pDist);
        float pNdl = max(dot(N, pDir), 0.35);
        vec3 playerLight = vec3(0.45, 0.82, 1.0) * pAtten * pNdl * 0.90;

        vec3 baseCol = u_Color.rgb;
        vec3 extraEmit = u_EmissionColor.rgb * u_EmissionColor.a;

        if (u_SurfaceMode == 1) {
          // Água encantada com ondas brilhantes animadas
          float wave1 = sin(v_Position.x * 1.1 + u_Time * 2.2) * cos(v_Position.z * 0.9 - u_Time * 1.6);
          float wave2 = sin((v_Position.x + v_Position.z) * 1.8 - u_Time * 2.8);
          float shimmer = smoothstep(0.35, 0.95, wave1 * 0.5 + wave2 * 0.5);
          baseCol = mix(baseCol, vec3(0.55, 0.92, 1.0), shimmer * 0.55);
          extraEmit += vec3(0.18, 0.65, 0.95) * shimmer * 0.45;
        } else if (u_SurfaceMode == 2) {
          // Lava vulcânica pulsante com veios incandescentes
          float vein = sin(v_Position.x * 0.7 + u_Time * 1.4) * sin(v_Position.z * 0.8 - u_Time * 1.9);
          float glow = smoothstep(-0.2, 0.85, vein);
          baseCol = mix(vec3(0.55, 0.14, 0.04), vec3(1.0, 0.78, 0.22), glow);
          extraEmit = vec3(1.0, 0.45, 0.08) * (0.65 + glow * 0.85);
        } else if (u_SurfaceMode == 0 && N.y > 0.72 && v_Position.y < 0.01) {
          vec2 uv = v_Position.xz;
          float patches = sin(uv.x*0.96 + sin(uv.y*0.9)) * cos(uv.y*1.12);
          float grain = sin(dot(uv,vec2(18.3,7.6))) * cos(dot(uv,vec2(5.7,-14.4)));
          baseCol *= 1.0 + 0.12 * patches + 0.07 * grain * (1.0-smoothstep(9.0,24.0,v_Distance));
        } else if (u_SurfaceMode == 3 && N.y > 0.72) {
          // Variação orgânica de terreno e lajes para riqueza visual
          float organic = sin(v_Position.x * 0.32) * cos(v_Position.z * 0.32) * 0.09;
          float gx = abs(fract(v_Position.x * 0.25) - 0.5);
          float gz = abs(fract(v_Position.z * 0.25) - 0.5);
          float checker = mod(floor(v_Position.x * 0.25) + floor(v_Position.z * 0.25), 2.0);
          float gridLine = smoothstep(0.45, 0.495, max(gx, gz));
          baseCol *= (0.93 + organic + checker * 0.07 - gridLine * 0.06);
        }

        vec3 litColor = baseCol * (ambient + u_SunColor * (wrapDiff * 0.85 + ndl * 0.25) + playerLight) + extraEmit;

        float fogDist = max(v_Distance - 20.0, 0.0);
        float fogFactor = clamp(exp(-fogDist * 0.0095), 0.26, 1.0);
        // Compress bright highlights without dimming the shaded parts.
        vec3 peak = max(litColor - 0.72, vec3(0.0));
        litColor = min(litColor, vec3(0.72)) + peak / (1.0 + peak * 3.57);
        vec3 finalColor = mix(u_FogColor, litColor, fogFactor);
        fragColor = vec4(finalColor, u_Color.a);
      }
    """.trimIndent()

    shaderProgram = createProgram(vCode, fCode)
    uMVPMatrixHandle = GLES30.glGetUniformLocation(shaderProgram, "u_MVPMatrix")
    uMVMatrixHandle = GLES30.glGetUniformLocation(shaderProgram, "u_MVMatrix")
    uModelMatrixHandle = GLES30.glGetUniformLocation(shaderProgram, "u_ModelMatrix")
    uColorHandle = GLES30.glGetUniformLocation(shaderProgram, "u_Color")
    uEmissionColorHandle = GLES30.glGetUniformLocation(shaderProgram, "u_EmissionColor")
    uSunDirHandle = GLES30.glGetUniformLocation(shaderProgram, "u_SunDir")
    uSunColorHandle = GLES30.glGetUniformLocation(shaderProgram, "u_SunColor")
    uAmbientSkyHandle = GLES30.glGetUniformLocation(shaderProgram, "u_AmbientSky")
    uAmbientGroundHandle = GLES30.glGetUniformLocation(shaderProgram, "u_AmbientGround")
    uPlayerPosHandle = GLES30.glGetUniformLocation(shaderProgram, "u_PlayerPos")
    uFogColorHandle = GLES30.glGetUniformLocation(shaderProgram, "u_FogColor")
    uTimeHandle = GLES30.glGetUniformLocation(shaderProgram, "u_Time")
    uSurfaceModeHandle = GLES30.glGetUniformLocation(shaderProgram, "u_SurfaceMode")

    val pvCode = """#version 300 es
      layout(location = 0) in vec3 a_Position;
      layout(location = 1) in vec4 a_Tint;
      out mediump vec4 v_Tint;
      uniform mat4 u_MVPMatrix;
      void main() {
        gl_Position = u_MVPMatrix * vec4(a_Position, 1.0);
        v_Tint = a_Tint;
        gl_PointSize = clamp(200.0 / max(gl_Position.w, 1.0), 3.0, 32.0) * (0.55 + a_Tint.a * 0.45);
      }
    """.trimIndent()

    val pfCode = """#version 300 es
      precision mediump float;
      in mediump vec4 v_Tint;
      out vec4 fragColor;
      void main() {
        vec2 coord = gl_PointCoord - vec2(0.5);
        float dist = length(coord);
        if (dist > 0.5) discard;
        float alpha = (1.0 - smoothstep(0.02, 0.5, dist)) * smoothstep(0.0, 0.65, v_Tint.a);
        fragColor = vec4(v_Tint.rgb, alpha);
      }
    """.trimIndent()

    particleProgram = createProgram(pvCode, pfCode)
    uParticleMVPHandle = GLES30.glGetUniformLocation(particleProgram, "u_MVPMatrix")
  }

  private fun createProgram(vCode: String, fCode: String): Int {
    val vs = GLES30.glCreateShader(GLES30.GL_VERTEX_SHADER).also {
      GLES30.glShaderSource(it, vCode)
      GLES30.glCompileShader(it)
    }
    val fs = GLES30.glCreateShader(GLES30.GL_FRAGMENT_SHADER).also {
      GLES30.glShaderSource(it, fCode)
      GLES30.glCompileShader(it)
    }
    return GLES30.glCreateProgram().also {
      GLES30.glAttachShader(it, vs)
      GLES30.glAttachShader(it, fs)
      GLES30.glLinkProgram(it)
    }
  }
}
