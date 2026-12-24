package com.example.game.model

enum class MovementState(val label: String) {
  IDLE("Parado"),
  WALK("Caminhando"),
  RUN("Correndo"),
  JUMP("Pulando"),
  FALL("Caindo"),
  LAND("Aterrissando"),
  DODGE("Esquivando"),
  ATTACK("Atacando"),
  CAST_MAGIC("Conjurando Magia"),
  HURT("Ferido"),
  DEAD("Derrotado")
}

enum class ChapterZone(
  val number: Int,
  val title: String,
  val subtitle: String,
  val minZ: Float,
  val maxZ: Float,
  val spawnZ: Float
) {
  CHAPTER_1_AWAKENING(
    number = 1,
    title = "Cap. I: O Despertar",
    subtitle = "Floresta Antiga e Ruínas Esquecidas",
    minZ = -70f,
    maxZ = 20f,
    spawnZ = 0f
  ),
  CHAPTER_2_ASH_REALM(
    number = 2,
    title = "Cap. II: Reino das Cinzas",
    subtitle = "Fortaleza Vulcânica de Ignisur",
    minZ = -148f,
    maxZ = -70f,
    spawnZ = -76f
  ),
  CHAPTER_3_COLOSSUS(
    number = 3,
    title = "Cap. III: O Colosso",
    subtitle = "Anfiteatro Monumental de Vorghan",
    minZ = -215f,
    maxZ = -148f,
    spawnZ = -152f
  ),
  CHAPTER_4_HEART_OF_AURORA(
    number = 4,
    title = "Cap. IV: O Coração de Aurora",
    subtitle = "Templo Celestial de Val'Keth",
    minZ = -285f,
    maxZ = -215f,
    spawnZ = -220f
  );

  companion object {
    fun fromZ(z: Float): ChapterZone {
      return when {
        z > -70f -> CHAPTER_1_AWAKENING
        z > -148f -> CHAPTER_2_ASH_REALM
        z > -215f -> CHAPTER_3_COLOSSUS
        else -> CHAPTER_4_HEART_OF_AURORA
      }
    }
  }
}

enum class EnemyArchetype(
  val displayName: String,
  val maxHp: Float,
  val moveSpeed: Float,
  val attackDamage: Float,
  val attackRange: Float,
  val isRanged: Boolean,
  val bodyScale: Float
) {
  ASH_WARRIOR("Cavaleiro das Cinzas", 65f, 3.3f, 12f, 2.2f, false, 1.05f),
  SHADOW_MAGE("Canalizador das Sombras", 50f, 2.6f, 14f, 11.5f, true, 0.95f),
  RUNIC_LURKER("Espreitador Rúnico", 45f, 5.2f, 10f, 1.9f, false, 0.8f),
  MAGMA_HOUND("Cão de Magma", 55f, 4.6f, 14f, 2.1f, false, 0.9f),
  FROST_GOLEM("Golem Glacial", 110f, 2.3f, 18f, 2.6f, false, 1.45f),
  VOID_HORROR("Horror Abissal", 95f, 3.4f, 16f, 9.5f, true, 1.25f)
}

enum class BossArchetype(
  val displayName: String,
  val title: String,
  val chapter: ChapterZone,
  val maxHp: Float,
  val scale: Float,
  val arenaX: Float,
  val arenaZ: Float
) {
  IGNISUR(
    displayName = "IGNISUR",
    title = "O Senhor das Cinzas",
    chapter = ChapterZone.CHAPTER_2_ASH_REALM,
    maxHp = 320f,
    scale = 2.6f,
    arenaX = 0f,
    arenaZ = -132f
  ),
  VORGHAN(
    displayName = "VORGHAN",
    title = "O Colosso de Pedra",
    chapter = ChapterZone.CHAPTER_3_COLOSSUS,
    maxHp = 520f,
    scale = 4.2f,
    arenaX = 0f,
    arenaZ = -186f
  ),
  VALKETH(
    displayName = "VAL'KETH",
    title = "Guardião Celestial Corrompido",
    chapter = ChapterZone.CHAPTER_4_HEART_OF_AURORA,
    maxHp = 650f,
    scale = 3.2f,
    arenaX = 0f,
    arenaZ = -258f
  )
}

data class LoreEntry(
  val id: String,
  val title: String,
  val chapter: ChapterZone,
  val author: String,
  val summary: String,
  val fullText: String,
  val worldX: Float,
  val worldZ: Float
)

data class StoryNotification(
  val speaker: String,
  val title: String,
  val text: String,
  val isBossDialogue: Boolean = false
)

data class PlayerStats(
  val currentHp: Float = 120f,
  val maxHp: Float = 120f,
  val currentMp: Float = 100f,
  val maxMp: Float = 100f,
  val attackPower: Float = 26f,
  val relicsCollected: Int = 0,
  val totalRelics: Int = 4,
  val enemiesDefeated: Int = 0,
  val isInvulnerable: Boolean = false
)

data class ActiveBossHudState(
  val archetype: BossArchetype,
  val currentHp: Float,
  val maxHp: Float,
  val phase: Int,
  val isEnraged: Boolean
)

enum class MinimapMarkerType {
  ENEMY,
  BOSS,
  LORE,
  SANCTUARY,
  RELIC,
  ALTAR
}

data class MinimapMarker(
  val x: Float,
  val z: Float,
  val type: MinimapMarkerType,
  val discoveredOrDefeated: Boolean = false
)

data class GameHudSnapshot(
  val stats: PlayerStats = PlayerStats(),
  val movementState: MovementState = MovementState.IDLE,
  val currentChapter: ChapterZone = ChapterZone.CHAPTER_1_AWAKENING,
  val unlockedChapters: Set<ChapterZone> = setOf(ChapterZone.CHAPTER_1_AWAKENING),
  val objectiveText: String = "Explore a Floresta Antiga e alcance o Altar do Despertar",
  val objectiveDistance: Float = 65f,
  val playerX: Float = 0f,
  val playerZ: Float = 0f,
  val playerYaw: Float = 180f,
  val magicCooldownLeft: Float = 0f,
  val magicCooldownTotal: Float = 3.5f,
  val activeBoss: ActiveBossHudState? = null,
  val defeatedBosses: Set<BossArchetype> = emptySet(),
  val discoveredLoreIds: Set<String> = emptySet(),
  val activeStoryBanner: StoryNotification? = null,
  val minimapMarkers: List<MinimapMarker> = emptyList(),
  val isCampaignCompleted: Boolean = false,
  val isPlayerDead: Boolean = false
)
