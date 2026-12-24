package com.example

import com.example.game.engine.CombatSimulation
import com.example.game.model.BossArchetype
import com.example.game.model.ChapterZone
import com.example.game.model.EnemyArchetype
import com.example.game.model.MovementState
import com.example.game.model.PlayerStats
import com.example.game.world.AuroraLoreCatalog
import com.example.game.world.AuroraWorldBlueprint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Testes unitários para Projeto Aurora: 4 Capítulos, Exploração, Inimigos, Chefões e Histórias.
 */
class ExampleUnitTest {

  @Test
  fun testPlayerStatsInitialization() {
    val stats = PlayerStats()
    assertEquals(120f, stats.maxHp, 0.001f)
    assertEquals(120f, stats.currentHp, 0.001f)
    assertEquals(100f, stats.maxMp, 0.001f)
    assertEquals(100f, stats.currentMp, 0.001f)
    assertFalse(stats.isInvulnerable)
  }

  @Test
  fun testFourChapterZoneMapping() {
    assertEquals(ChapterZone.CHAPTER_1_AWAKENING, ChapterZone.fromZ(0f))
    assertEquals(ChapterZone.CHAPTER_2_ASH_REALM, ChapterZone.fromZ(-100f))
    assertEquals(ChapterZone.CHAPTER_3_COLOSSUS, ChapterZone.fromZ(-186f))
    assertEquals(ChapterZone.CHAPTER_4_HEART_OF_AURORA, ChapterZone.fromZ(-258f))
  }

  @Test
  fun testLoreAndExplorationCatalogCompleteness() {
    assertEquals(4, AuroraLoreCatalog.chapterIntros.size)
    assertEquals(6, AuroraLoreCatalog.loreEntries.size)
    assertEquals(4, AuroraWorldBlueprint.sanctuaries.size)
    assertEquals(4, AuroraWorldBlueprint.relics.size)
    assertTrue(AuroraWorldBlueprint.enemySpawns.size >= 15)
  }

  @Test
  fun testCombatDamageAndBossDetection() {
    val combat = CombatSimulation()
    val noopCallbacks = object : CombatSimulation.CombatCallbacks {
      override fun onPlayerDamaged(amount: Float) {}
      override fun onEnemyHit(x: Float, y: Float, z: Float, isBoss: Boolean) {}
      override fun onEnemyKilled(x: Float, y: Float, z: Float, archetype: EnemyArchetype) {}
      override fun onBossEngaged(boss: BossArchetype) {}
      override fun onBossSlam(x: Float, z: Float, boss: BossArchetype) {}
      override fun onBossDefeated(boss: BossArchetype) {}
    }

    // Verifica que Vorghan aparece na barra de chefão quando o jogador entra em sua arena
    val vorghanHud = combat.getActiveBossHud(BossArchetype.VORGHAN.arenaX, BossArchetype.VORGHAN.arenaZ + 10f)
    assertNotNull(vorghanHud)
    assertEquals(BossArchetype.VORGHAN, vorghanHud!!.archetype)

    // Testa ataque em área contra o primeiro inimigo do Capítulo 1
    val firstEnemy = combat.enemies.first()
    val hits = combat.applyPlayerAttack(
      originX = firstEnemy.x,
      originZ = firstEnemy.z + 1f,
      facingDeg = 0f,
      range = 6f,
      damage = 200f,
      isRadialAoe = true,
      callbacks = noopCallbacks
    )
    assertTrue(hits >= 1)
    assertFalse(firstEnemy.isAlive)
    assertTrue(combat.enemiesDefeatedCount >= 1)
  }

  @Test
  fun testMovementStatesCoverage() {
    val states = MovementState.values()
    assertTrue(states.contains(MovementState.IDLE))
    assertTrue(states.contains(MovementState.DODGE))
    assertTrue(states.contains(MovementState.CAST_MAGIC))
    assertTrue(states.contains(MovementState.DEAD))
  }
}
