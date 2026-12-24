package com.example.game.engine

import com.example.game.model.ActiveBossHudState
import com.example.game.model.BossArchetype
import com.example.game.model.EnemyArchetype
import com.example.game.world.AuroraWorldBlueprint
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Simulação em tempo real de inimigos, chefões monumentais, projéteis e ondas de choque.
 * Mantém a física de combate desacoplada do pipeline de renderização OpenGL.
 */
class CombatSimulation {

  class EnemyEntity(
    val id: String,
    val archetype: EnemyArchetype,
    val homeX: Float,
    val homeZ: Float,
    var x: Float,
    var z: Float,
    var hp: Float,
    val maxHp: Float,
    var rotY: Float = 0f,
    var attackCooldown: Float = 1.0f,
    var hitFlashTimer: Float = 0f,
    var animTime: Float = 0f,
    var isAlive: Boolean = true
  )

  class BossEntity(
    val archetype: BossArchetype,
    var x: Float,
    var z: Float,
    var hp: Float,
    val maxHp: Float,
    var rotY: Float = 0f,
    var attackCooldown: Float = 2.0f,
    var windupTimer: Float = 0f,
    var isWindingUp: Boolean = false,
    var hitFlashTimer: Float = 0f,
    var animTime: Float = 0f,
    var engaged: Boolean = false,
    var isAlive: Boolean = true
  ) {
    val phase: Int
      get() = if (hp <= maxHp * 0.5f) 2 else 1
  }

  class EnemyProjectile(
    var x: Float,
    var y: Float,
    var z: Float,
    val vx: Float,
    val vz: Float,
    val damage: Float,
    val colorR: Float,
    val colorG: Float,
    val colorB: Float,
    var life: Float = 3.2f
  )

  class ShockwaveRing(
    val x: Float,
    val z: Float,
    var radius: Float,
    val maxRadius: Float,
    val expandSpeed: Float,
    val damage: Float,
    val colorR: Float,
    val colorG: Float,
    val colorB: Float,
    var hitPlayer: Boolean = false
  )

  interface CombatCallbacks {
    fun onPlayerDamaged(amount: Float)
    fun onEnemyHit(x: Float, y: Float, z: Float, isBoss: Boolean)
    fun onEnemyKilled(x: Float, y: Float, z: Float, archetype: EnemyArchetype)
    fun onBossEngaged(boss: BossArchetype)
    fun onBossSlam(x: Float, z: Float, boss: BossArchetype)
    fun onBossDefeated(boss: BossArchetype)
  }

  val enemies: MutableList<EnemyEntity> = mutableListOf()
  val bosses: MutableList<BossEntity> = mutableListOf()
  val projectiles: MutableList<EnemyProjectile> = mutableListOf()
  val shockwaves: MutableList<ShockwaveRing> = mutableListOf()

  var enemiesDefeatedCount: Int = 0
    private set

  val defeatedBosses: MutableSet<BossArchetype> = mutableSetOf()

  init {
    resetAll()
  }

  fun resetAll() {
    enemies.clear()
    bosses.clear()
    projectiles.clear()
    shockwaves.clear()
    enemiesDefeatedCount = 0
    defeatedBosses.clear()

    for (spawn in AuroraWorldBlueprint.enemySpawns) {
      enemies.add(
        EnemyEntity(
          id = spawn.id,
          archetype = spawn.archetype,
          homeX = spawn.x,
          homeZ = spawn.z,
          x = spawn.x,
          z = spawn.z,
          hp = spawn.archetype.maxHp,
          maxHp = spawn.archetype.maxHp
        )
      )
    }

    for (bossArch in BossArchetype.values()) {
      bosses.add(
        BossEntity(
          archetype = bossArch,
          x = bossArch.arenaX,
          z = bossArch.arenaZ,
          hp = bossArch.maxHp,
          maxHp = bossArch.maxHp
        )
      )
    }
  }

  fun update(
    delta: Float,
    playerX: Float,
    playerY: Float,
    playerZ: Float,
    playerInvulnerable: Boolean,
    callbacks: CombatCallbacks
  ) {
    // 1. Atualiza inimigos comuns
    for (e in enemies) {
      if (!e.isAlive) continue
      e.animTime += delta * 5f
      if (e.hitFlashTimer > 0f) e.hitFlashTimer = (e.hitFlashTimer - delta).coerceAtLeast(0f)
      if (e.attackCooldown > 0f) e.attackCooldown = (e.attackCooldown - delta).coerceAtLeast(0f)

      val dx = playerX - e.x
      val dz = playerZ - e.z
      val dist = sqrt(dx * dx + dz * dz)

      // Alcance de detecção
      if (dist < 19f) {
        e.rotY = Math.toDegrees(atan2(-dx.toDouble(), -dz.toDouble())).toFloat()

        if (e.archetype.isRanged) {
          if (dist > e.archetype.attackRange) {
            e.x += (dx / dist) * e.archetype.moveSpeed * delta
            e.z += (dz / dist) * e.archetype.moveSpeed * delta
          } else if (dist < 5.5f && dist > 0.1f) {
            // Mago recua levemente se o jogador chegar muito perto
            e.x -= (dx / dist) * (e.archetype.moveSpeed * 0.6f) * delta
            e.z -= (dz / dist) * (e.archetype.moveSpeed * 0.6f) * delta
          }

          if (dist <= e.archetype.attackRange + 1.5f && e.attackCooldown <= 0f) {
            e.attackCooldown = if (e.archetype == EnemyArchetype.VOID_HORROR) 2.1f else 2.6f
            val speed = 10.5f
            val isVoid = e.archetype == EnemyArchetype.VOID_HORROR
            projectiles.add(
              EnemyProjectile(
                x = e.x,
                y = 1.2f,
                z = e.z,
                vx = (dx / dist.coerceAtLeast(0.1f)) * speed,
                vz = (dz / dist.coerceAtLeast(0.1f)) * speed,
                damage = e.archetype.attackDamage,
                colorR = if (isVoid) 0.72f else 0.55f,
                colorG = if (isVoid) 0.2f else 0.18f,
                colorB = if (isVoid) 1.0f else 0.92f
              )
            )
          }
        } else {
          if (dist > e.archetype.attackRange) {
            e.x += (dx / dist) * e.archetype.moveSpeed * delta
            e.z += (dz / dist) * e.archetype.moveSpeed * delta
          } else if (e.attackCooldown <= 0f) {
            e.attackCooldown = if (e.archetype == EnemyArchetype.RUNIC_LURKER) 1.25f else 1.75f
            if (!playerInvulnerable && playerY < 1.3f) {
              callbacks.onPlayerDamaged(e.archetype.attackDamage)
            }
          }
        }
      } else {
        // Retorna suavemente ao ponto de patrulha se o jogador sair de perto
        val hdx = e.homeX - e.x
        val hdz = e.homeZ - e.z
        val hdist = sqrt(hdx * hdx + hdz * hdz)
        if (hdist > 1.2f) {
          e.x += (hdx / hdist) * (e.archetype.moveSpeed * 0.5f) * delta
          e.z += (hdz / hdist) * (e.archetype.moveSpeed * 0.5f) * delta
        }
      }
    }

    // 2. Atualiza Chefões Monumentais (Ignisur, Vorghan, Val'Keth)
    for (boss in bosses) {
      if (!boss.isAlive) continue
      boss.animTime += delta * (if (boss.phase == 2) 4.2f else 2.8f)
      if (boss.hitFlashTimer > 0f) boss.hitFlashTimer = (boss.hitFlashTimer - delta).coerceAtLeast(0f)

      val dx = playerX - boss.x
      val dz = playerZ - boss.z
      val dist = sqrt(dx * dx + dz * dz)

      if (dist < 24f) {
        if (!boss.engaged) {
          boss.engaged = true
          callbacks.onBossEngaged(boss.archetype)
        }

        boss.rotY = Math.toDegrees(atan2(-dx.toDouble(), -dz.toDouble())).toFloat()

        // Aproximação pesada do chefão dentro da própria arena
        val minKeepDist = when (boss.archetype) {
          BossArchetype.VORGHAN -> 5.2f
          BossArchetype.IGNISUR -> 4.2f
          BossArchetype.VALKETH -> 7.0f
        }
        val moveSpeed = when (boss.archetype) {
          BossArchetype.VORGHAN -> if (boss.phase == 2) 2.5f else 1.8f
          BossArchetype.IGNISUR -> if (boss.phase == 2) 3.8f else 2.9f
          BossArchetype.VALKETH -> 2.4f
        }

        if (!boss.isWindingUp && dist > minKeepDist) {
          val nextX = boss.x + (dx / dist) * moveSpeed * delta
          val nextZ = boss.z + (dz / dist) * moveSpeed * delta
          // Mantém o chefão dentro dos limites de sua arena
          val arenaDx = nextX - boss.archetype.arenaX
          val arenaDz = nextZ - boss.archetype.arenaZ
          if (sqrt(arenaDx * arenaDx + arenaDz * arenaDz) < 15.5f) {
            boss.x = nextX
            boss.z = nextZ
          }
        }

        // Telegrafia e ataque do chefão
        if (boss.isWindingUp) {
          boss.windupTimer -= delta
          if (boss.windupTimer <= 0f) {
            boss.isWindingUp = false
            executeBossAttack(boss, dx, dz, dist, callbacks)
          }
        } else {
          boss.attackCooldown -= delta
          if (boss.attackCooldown <= 0f) {
            boss.isWindingUp = true
            boss.windupTimer = if (boss.phase == 2) 0.7f else 0.95f
            boss.attackCooldown = if (boss.phase == 2) 2.3f else 3.2f
          }
        }
      }
    }

    // 3. Atualiza Projéteis Inimigos
    val pIt = projectiles.iterator()
    while (pIt.hasNext()) {
      val p = pIt.next()
      p.life -= delta
      p.x += p.vx * delta
      p.z += p.vz * delta

      val pdx = playerX - p.x
      val pdz = playerZ - p.z
      val pDist = sqrt(pdx * pdx + pdz * pdz)

      if (pDist < 1.15f && playerY < 1.6f) {
        if (!playerInvulnerable) {
          callbacks.onPlayerDamaged(p.damage)
        }
        pIt.remove()
      } else if (p.life <= 0f) {
        pIt.remove()
      }
    }

    // 4. Atualiza Ondas de Choque dos Chefões (puláveis ou esquiváveis!)
    val sIt = shockwaves.iterator()
    while (sIt.hasNext()) {
      val ring = sIt.next()
      ring.radius += ring.expandSpeed * delta

      val rdx = playerX - ring.x
      val rdz = playerZ - ring.z
      val rDist = sqrt(rdx * rdx + rdz * rdz)

      if (!ring.hitPlayer && kotlin.math.abs(rDist - ring.radius) < 1.15f && playerY < 1.1f) {
        if (!playerInvulnerable) {
          ring.hitPlayer = true
          callbacks.onPlayerDamaged(ring.damage)
        }
      }

      if (ring.radius >= ring.maxRadius) {
        sIt.remove()
      }
    }
  }

  private fun executeBossAttack(
    boss: BossEntity,
    dx: Float,
    dz: Float,
    dist: Float,
    callbacks: CombatCallbacks
  ) {
    callbacks.onBossSlam(boss.x, boss.z, boss.archetype)
    when (boss.archetype) {
      BossArchetype.IGNISUR -> {
        // Nova de fogo + 5 bolas de fogo em leque
        shockwaves.add(
          ShockwaveRing(
            x = boss.x, z = boss.z, radius = 1.5f, maxRadius = 14f,
            expandSpeed = 10.5f, damage = 20f, colorR = 1.0f, colorG = 0.35f, colorB = 0.08f
          )
        )
        val baseAngle = atan2(dz.toDouble(), dx.toDouble())
        val count = if (boss.phase == 2) 7 else 5
        for (i in 0 until count) {
          val offset = (i - (count - 1) / 2.0) * 0.26
          val ang = baseAngle + offset
          projectiles.add(
            EnemyProjectile(
              x = boss.x, y = 1.4f, z = boss.z,
              vx = (cos(ang) * 11.0).toFloat(), vz = (sin(ang) * 11.0).toFloat(),
              damage = 16f, colorR = 1.0f, colorG = 0.42f, colorB = 0.08f
            )
          )
        }
      }

      BossArchetype.VORGHAN -> {
        // Golpe monumental de machado -> onda sísmica azul gigantesca!
        shockwaves.add(
          ShockwaveRing(
            x = boss.x, z = boss.z, radius = 2.0f, maxRadius = 18.5f,
            expandSpeed = if (boss.phase == 2) 12.5f else 9.5f,
            damage = 26f, colorR = 0.2f, colorG = 0.8f, colorB = 1.0f
          )
        )
        if (boss.phase == 2) {
          // Fase 2: Disparo radial do núcleo azul no peito
          for (i in 0 until 8) {
            val ang = (i * (2.0 * PI / 8.0))
            projectiles.add(
              EnemyProjectile(
                x = boss.x, y = 1.5f, z = boss.z,
                vx = (cos(ang) * 9.5).toFloat(), vz = (sin(ang) * 9.5).toFloat(),
                damage = 16f, colorR = 0.22f, colorG = 0.82f, colorB = 1.0f
              )
            )
          }
        }
      }

      BossArchetype.VALKETH -> {
        // Barragem celestial em espiral + onda do vazio
        val bolts = if (boss.phase == 2) 12 else 8
        val twist = boss.animTime * 0.5
        for (i in 0 until bolts) {
          val ang = twist + (i * (2.0 * PI / bolts))
          projectiles.add(
            EnemyProjectile(
              x = boss.x, y = 1.4f, z = boss.z,
              vx = (cos(ang) * 10.5).toFloat(), vz = (sin(ang) * 10.5).toFloat(),
              damage = 18f, colorR = 0.55f, colorG = 0.3f, colorB = 1.0f
            )
          )
        }
        shockwaves.add(
          ShockwaveRing(
            x = boss.x, z = boss.z, radius = 1.8f, maxRadius = 16f,
            expandSpeed = 11f, damage = 22f, colorR = 0.45f, colorG = 0.65f, colorB = 1.0f
          )
        )
      }
    }
  }

  /**
   * Aplica dano de ataque corpo a corpo (espada rúnica) ou explosão mágica (Aurora Burst).
   * Retorna quantos alvos foram atingidos.
   */
  fun applyPlayerAttack(
    originX: Float,
    originZ: Float,
    facingDeg: Float,
    range: Float,
    damage: Float,
    isRadialAoe: Boolean,
    callbacks: CombatCallbacks
  ): Int {
    var hits = 0
    val rad = Math.toRadians(facingDeg.toDouble()).toFloat()
    val fwdX = -sin(rad)
    val fwdZ = -cos(rad)

    for (e in enemies) {
      if (!e.isAlive) continue
      val dx = e.x - originX
      val dz = e.z - originZ
      val dist = sqrt(dx * dx + dz * dz)
      if (dist <= range + e.archetype.bodyScale * 0.7f) {
        val inArc = if (isRadialAoe || dist < 1.5f) {
          true
        } else {
          val dot = (dx / dist) * fwdX + (dz / dist) * fwdZ
          dot > 0.1f
        }
        if (inArc) {
          e.hp -= damage
          e.hitFlashTimer = 0.22f
          // Knockback leve
          if (dist > 0.05f) {
            val push = if (isRadialAoe) 2.2f else 1.2f
            e.x += (dx / dist) * push
            e.z += (dz / dist) * push
          }
          hits++
          callbacks.onEnemyHit(e.x, 1.2f, e.z, false)
          if (e.hp <= 0f) {
            e.isAlive = false
            enemiesDefeatedCount++
            callbacks.onEnemyKilled(e.x, 1.0f, e.z, e.archetype)
          }
        }
      }
    }

    for (boss in bosses) {
      if (!boss.isAlive) continue
      val dx = boss.x - originX
      val dz = boss.z - originZ
      val dist = sqrt(dx * dx + dz * dz)
      val hitRadius = range + boss.archetype.scale * 0.85f
      if (dist <= hitRadius) {
        val inArc = if (isRadialAoe || dist < 3.5f) {
          true
        } else {
          val dot = (dx / dist) * fwdX + (dz / dist) * fwdZ
          dot > -0.05f
        }
        if (inArc) {
          boss.hp = (boss.hp - damage).coerceAtLeast(0f)
          boss.hitFlashTimer = 0.25f
          hits++
          callbacks.onEnemyHit(boss.x, 2.2f, boss.z, true)
          if (boss.hp <= 0f) {
            boss.isAlive = false
            defeatedBosses.add(boss.archetype)
            callbacks.onBossDefeated(boss.archetype)
          }
        }
      }
    }

    return hits
  }

  fun getActiveBossHud(playerX: Float, playerZ: Float): ActiveBossHudState? {
    for (boss in bosses) {
      if (!boss.isAlive) continue
      val dx = playerX - boss.x
      val dz = playerZ - boss.z
      if (sqrt(dx * dx + dz * dz) < 28f) {
        return ActiveBossHudState(
          archetype = boss.archetype,
          currentHp = boss.hp,
          maxHp = boss.maxHp,
          phase = boss.phase,
          isEnraged = boss.phase == 2
        )
      }
    }
    return null
  }
}
