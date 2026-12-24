package com.example.game.world

import com.example.game.model.BossArchetype
import com.example.game.model.ChapterZone
import com.example.game.model.EnemyArchetype
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Planta estrutural rica e multi-caminhos do mundo de Projeto Aurora:
 * 4 capítulos contínuos cercados por montanhas/escarpas, trilhas leste e oeste,
 * riachos e rios de lava com pontes, torre de vigia em ruínas, clareiras, rochas,
 * braseiros luminosos, flora mágica, santuários, relíquias, inimigos e 3 chefões.
 */
object AuroraWorldBlueprint {

  enum class TreeStyle { PINE, OAK, SPIRIT }

  data class TreeProp(
    val x: Float,
    val z: Float,
    val height: Float,
    val style: TreeStyle
  )

  data class PillarProp(
    val x: Float,
    val z: Float,
    val width: Float,
    val height: Float,
    val depth: Float,
    val baseColor: FloatArray,
    val emissionColor: FloatArray,
    val hasCollision: Boolean = true,
    val rotY: Float = 0f,
    val tiltZ: Float = 0f,
    val baseY: Float = 0f
  )

  data class RockProp(
    val x: Float,
    val z: Float,
    val scaleX: Float,
    val scaleY: Float,
    val scaleZ: Float,
    val rotY: Float,
    val isSpire: Boolean,
    val color: FloatArray,
    val emission: FloatArray = floatArrayOf(0f, 0f, 0f, 0f),
    val hasCollision: Boolean = true
  )

  data class PathSegment(
    val x: Float,
    val z: Float,
    val width: Float,
    val length: Float,
    val rotY: Float = 0f,
    val color: FloatArray,
    val isCircular: Boolean = false,
    val elevationY: Float = 0.03f
  )

  data class WaterZone(
    val x: Float,
    val z: Float,
    val width: Float,
    val length: Float,
    val isLava: Boolean
  )

  data class BridgeProp(
    val x: Float,
    val z: Float,
    val width: Float,
    val length: Float,
    val deckColor: FloatArray,
    val railColor: FloatArray,
    val glowColor: FloatArray
  )

  data class BrazierProp(
    val x: Float,
    val z: Float,
    val isFire: Boolean,
    val scale: Float = 1.0f
  )

  data class FloraProp(
    val x: Float,
    val z: Float,
    val scale: Float,
    val color: FloatArray
  )

  data class SanctuarySpot(val id: String, val x: Float, val z: Float, val chapter: ChapterZone)
  data class RelicSpot(val id: String, val name: String, val x: Float, val z: Float, val hpBonus: Float, val atkBonus: Float)
  data class EnemySpawn(val id: String, val archetype: EnemyArchetype, val x: Float, val z: Float, val chapter: ChapterZone)

  const val WORLD_MIN_X = -42f
  const val WORLD_MAX_X = 42f
  const val WORLD_MIN_Z = -278f
  const val WORLD_MAX_Z = 15f

  const val AWAKENING_ALTAR_Z = -65f
  const val HEART_CRYSTAL_Z = -270f

  // --- CAMINHOS, PRAÇAS E TRILHAS RAMIFICADAS (muito além de uma rua reta!) ---
  val pathSegments: List<PathSegment> = buildList {
    val forestCobble = floatArrayOf(0.50f, 0.47f, 0.40f, 1f)
    val forestDirt = floatArrayOf(0.45f, 0.39f, 0.31f, 1f)
    val ashRoad = floatArrayOf(0.45f, 0.36f, 0.34f, 1f)
    val colossusStone = floatArrayOf(0.48f, 0.53f, 0.62f, 1f)
    val marblePlaza = floatArrayOf(0.82f, 0.87f, 0.96f, 1f)

    // CAP 1: Praça inicial circular + bifurcações Leste (Torre de Vigia) e Oeste (Clareira dos Sussurros)
    add(PathSegment(0f, 4f, 12f, 12f, color = forestCobble, isCircular = true, elevationY = 0.04f))
    add(PathSegment(0f, -31f, 5.4f, 70f, color = forestCobble))
    // Ramificação Leste -> Torre de Vigia em Ruínas (x = 24, z = -26) e retorno ao Altar
    add(PathSegment(12f, -4f, 22f, 3.8f, rotY = -18f, color = forestDirt))
    add(PathSegment(24f, -26f, 15f, 15f, color = forestCobble, isCircular = true, elevationY = 0.05f))
    add(PathSegment(24f, -28f, 4.0f, 36f, color = forestDirt))
    add(PathSegment(13f, -52f, 24f, 3.8f, rotY = 26f, color = forestDirt))
    // Ramificação Oeste -> Ponte de Madeira -> Clareira dos Sussurros & Gruta do Santuário
    add(PathSegment(-11f, -6f, 20f, 3.8f, rotY = 16f, color = forestDirt))
    add(PathSegment(-22f, -24f, 4.0f, 34f, color = forestDirt))
    add(PathSegment(-22f, -38f, 14f, 14f, color = forestCobble, isCircular = true, elevationY = 0.05f))
    add(PathSegment(-12f, -54f, 20f, 3.8f, rotY = -24f, color = forestDirt))
    // Degrau elevado ao redor do Altar do Despertar
    add(PathSegment(0f, AWAKENING_ALTAR_Z, 18f, 18f, color = floatArrayOf(0.44f, 0.49f, 0.58f, 1f), isCircular = true, elevationY = 0.06f))

    // CAP 2: Fortaleza Destruída no Reino das Cinzas (pátio principal + ala leste da forja + ala oeste)
    add(PathSegment(0f, -104f, 6.4f, 68f, color = ashRoad))
    add(PathSegment(0f, -80f, 15f, 15f, color = ashRoad, isCircular = true, elevationY = 0.05f))
    add(PathSegment(14f, -102f, 24f, 4.2f, color = ashRoad))
    add(PathSegment(24f, -102f, 13f, 13f, color = ashRoad, isCircular = true, elevationY = 0.05f))
    add(PathSegment(-14f, -102f, 22f, 4.2f, color = ashRoad))
    add(PathSegment(-22f, -102f, 11f, 11f, color = ashRoad, isCircular = true, elevationY = 0.05f))

    // CAP 3: Calçada dos Titãs com pátios laterais de ruínas
    add(PathSegment(0f, -162f, 8.2f, 34f, color = colossusStone, elevationY = 0.05f))
    add(PathSegment(-16f, -168f, 18f, 4.4f, rotY = 14f, color = colossusStone))
    add(PathSegment(-22f, -174f, 12f, 12f, color = colossusStone, isCircular = true, elevationY = 0.06f))
    add(PathSegment(15f, -162f, 16f, 4.2f, rotY = -12f, color = colossusStone))

    // CAP 4: Templo Celestial — praça central + galerias laterais de mármore
    add(PathSegment(0f, -246f, 22f, 62f, color = marblePlaza, elevationY = 0.06f))
    add(PathSegment(-18f, -238f, 12f, 28f, color = marblePlaza, elevationY = 0.05f))
    add(PathSegment(18f, -238f, 12f, 28f, color = marblePlaza, elevationY = 0.05f))
  }

  // --- RIACHOS ENCANTADOS, RIOS DE LAVA E ESPELHOS D'ÁGUA ESTELARES ---
  val waterZones: List<WaterZone> = listOf(
    // Cap 1: Riacho Encantado cortando a floresta de leste a oeste (atravessado por 2 pontes!)
    WaterZone(x = 0f, z = -16f, width = 94f, length = 6.2f, isLava = false),
    // Lagoa da Gruta Oeste perto do santuário
    WaterZone(x = -32f, z = -52f, width = 14f, length = 12f, isLava = false),
    // Lagoa tranquila a nordeste da torre
    WaterZone(x = 34f, z = -44f, width = 12f, length = 14f, isLava = false),

    // Cap 2: Rio de Magma cortando o Reino das Cinzas (atravessado por 2 pontes de obsidiana!)
    WaterZone(x = 0f, z = -90f, width = 94f, length = 6.8f, isLava = true),
    // Rios laterais de lava nas bordas vulcânicas
    WaterZone(x = -36f, z = -112f, width = 8f, length = 68f, isLava = true),
    WaterZone(x = 36f, z = -112f, width = 8f, length = 68f, isLava = true),

    // Cap 4: Espelhos d'Água Celestiais flanqueando o templo
    WaterZone(x = -29f, z = -246f, width = 9f, length = 54f, isLava = false),
    WaterZone(x = 29f, z = -246f, width = 9f, length = 54f, isLava = false)
  )

  // --- PONTES ARQUITETÔNICAS SOBRE RIACHOS E RIOS DE LAVA ---
  val bridges: List<BridgeProp> = listOf(
    // Ponte Principal de Pedra na Floresta Antiga
    BridgeProp(
      x = 0f, z = -16f, width = 6.4f, length = 8.4f,
      deckColor = floatArrayOf(0.56f, 0.58f, 0.64f, 1f),
      railColor = floatArrayOf(0.46f, 0.50f, 0.58f, 1f),
      glowColor = floatArrayOf(0.25f, 0.85f, 1.0f, 0.9f)
    ),
    // Ponte de Madeira Oeste (acesso à Clareira dos Sussurros)
    BridgeProp(
      x = -22f, z = -16f, width = 5.2f, length = 8.2f,
      deckColor = floatArrayOf(0.48f, 0.34f, 0.22f, 1f),
      railColor = floatArrayOf(0.36f, 0.24f, 0.16f, 1f),
      glowColor = floatArrayOf(0.98f, 0.78f, 0.30f, 0.8f)
    ),
    // Ponte de Pedra Leste (acesso à Torre de Vigia)
    BridgeProp(
      x = 24f, z = -16f, width = 5.2f, length = 8.2f,
      deckColor = floatArrayOf(0.54f, 0.55f, 0.60f, 1f),
      railColor = floatArrayOf(0.42f, 0.45f, 0.52f, 1f),
      glowColor = floatArrayOf(0.25f, 0.85f, 1.0f, 0.8f)
    ),
    // Ponte de Guerra de Obsidiana sobre o Rio de Magma (Cap 2)
    BridgeProp(
      x = 0f, z = -90f, width = 7.2f, length = 9.0f,
      deckColor = floatArrayOf(0.38f, 0.31f, 0.34f, 1f),
      railColor = floatArrayOf(0.28f, 0.22f, 0.25f, 1f),
      glowColor = floatArrayOf(1.0f, 0.46f, 0.12f, 1.1f)
    ),
    // Ponte Leste da Forja Vulcânica (Cap 2)
    BridgeProp(
      x = 22f, z = -90f, width = 5.4f, length = 8.8f,
      deckColor = floatArrayOf(0.40f, 0.32f, 0.32f, 1f),
      railColor = floatArrayOf(0.30f, 0.22f, 0.24f, 1f),
      glowColor = floatArrayOf(1.0f, 0.52f, 0.14f, 1.0f)
    )
  )

  // --- FLORESTA DENSA E VARIADA (46 árvores: pinheiros cônicos, carvalhos antigos e árvores espirituais) ---
  val trees: List<TreeProp> = listOf(
    // Entrada e praça inicial (enquadram a cena logo ao nascer!)
    TreeProp(-9.5f, 8f, 9.5f, TreeStyle.PINE),
    TreeProp(10f, 7f, 10.5f, TreeStyle.OAK),
    TreeProp(-15f, 2f, 11f, TreeStyle.OAK),
    TreeProp(15.5f, 1f, 9.8f, TreeStyle.PINE),
    TreeProp(-8.5f, -6f, 9.2f, TreeStyle.PINE),
    TreeProp(9.2f, -8f, 10.2f, TreeStyle.PINE),
    TreeProp(-29f, 4f, 12f, TreeStyle.PINE),
    TreeProp(29f, 3f, 11.5f, TreeStyle.OAK),

    // Margens do Riacho Encantado (z = -10 .. -22)
    TreeProp(-13f, -11.5f, 8.8f, TreeStyle.OAK),
    TreeProp(12.5f, -11f, 9.5f, TreeStyle.PINE),
    TreeProp(-32f, -11f, 11f, TreeStyle.PINE),
    TreeProp(34f, -11.5f, 10.5f, TreeStyle.OAK),
    TreeProp(-11.5f, -22f, 9.8f, TreeStyle.PINE),
    TreeProp(11.5f, -22.5f, 10.4f, TreeStyle.OAK),
    TreeProp(-34f, -22f, 11.5f, TreeStyle.OAK),
    TreeProp(36f, -21f, 12f, TreeStyle.PINE),

    // Bosques da Clareira dos Sussurros (Oeste)
    TreeProp(-15f, -31f, 9.2f, TreeStyle.OAK),
    TreeProp(-32f, -31f, 10.8f, TreeStyle.PINE),
    TreeProp(-35f, -40f, 11.2f, TreeStyle.SPIRIT),
    TreeProp(-14f, -44f, 9.5f, TreeStyle.PINE),
    TreeProp(-28f, -47f, 10.5f, TreeStyle.SPIRIT),
    TreeProp(-37f, -59f, 11.8f, TreeStyle.PINE),
    TreeProp(-18f, -60f, 10.0f, TreeStyle.SPIRIT),

    // Bosques da Torre de Vigia (Leste)
    TreeProp(14f, -32f, 10.2f, TreeStyle.PINE),
    TreeProp(35f, -29f, 11.4f, TreeStyle.OAK),
    TreeProp(14.5f, -41f, 9.6f, TreeStyle.OAK),
    TreeProp(33f, -36f, 10.6f, TreeStyle.PINE),
    TreeProp(28f, -53f, 11.0f, TreeStyle.PINE),
    TreeProp(37f, -56f, 12.2f, TreeStyle.OAK),
    TreeProp(16f, -59f, 10.2f, TreeStyle.SPIRIT),

    // Caminho central & entorno do Altar do Despertar (árvores espirituais ciano)
    TreeProp(-7.5f, -33f, 9.0f, TreeStyle.PINE),
    TreeProp(7.8f, -35f, 9.4f, TreeStyle.OAK),
    TreeProp(-8.5f, -49f, 10.5f, TreeStyle.SPIRIT),
    TreeProp(8.5f, -48f, 10.2f, TreeStyle.SPIRIT),
    TreeProp(-11f, -66f, 11.5f, TreeStyle.SPIRIT),
    TreeProp(11f, -66f, 11.5f, TreeStyle.SPIRIT),
    TreeProp(-25f, -65f, 11.2f, TreeStyle.PINE),
    TreeProp(25f, -65f, 11.2f, TreeStyle.PINE),

    // Árvores extras nas bordas do vale para silhueta fechada e profunda
    TreeProp(-38f, -4f, 12.5f, TreeStyle.PINE),
    TreeProp(38f, -5f, 12.0f, TreeStyle.PINE),
    TreeProp(-39f, -28f, 13.0f, TreeStyle.PINE),
    TreeProp(39f, -15f, 12.2f, TreeStyle.PINE),
    TreeProp(-21f, 10f, 10.5f, TreeStyle.OAK),
    TreeProp(21f, 10f, 10.8f, TreeStyle.PINE),
    TreeProp(-33f, 11f, 12.0f, TreeStyle.PINE),
    TreeProp(33f, 11f, 11.5f, TreeStyle.PINE)
  )

  // --- ROCHAS, PEDREGULHOS, ESCARPAS VULCÂNICAS E CADEIA DE MONTANHAS NAS BORDAS DO VALE ---
  val rocks: List<RockProp> = buildList {
    val mossRock = floatArrayOf(0.42f, 0.48f, 0.46f, 1f)
    val darkMountain = floatArrayOf(0.32f, 0.38f, 0.46f, 1f)
    val volcanicCrag = floatArrayOf(0.34f, 0.25f, 0.27f, 1f)
    val volcanicGlow = floatArrayOf(0.95f, 0.36f, 0.08f, 0.45f)
    val colossusCrag = floatArrayOf(0.38f, 0.44f, 0.54f, 1f)
    val crystalSpire = floatArrayOf(0.38f, 0.86f, 1.0f, 1f)
    val crystalEmit = floatArrayOf(0.22f, 0.78f, 1.0f, 0.95f)

    // 1. Cadeia de montanhas e penhascos ao longo das bordas Leste e Oeste (x = ±49..54) — elimina sensação de "plano flutuando no vazio"!
    var z = 18f
    var idx = 0
    while (z >= -282f) {
      val zone = ChapterZone.fromZ(z)
      val col = when (zone) {
        ChapterZone.CHAPTER_1_AWAKENING -> darkMountain
        ChapterZone.CHAPTER_2_ASH_REALM -> volcanicCrag
        ChapterZone.CHAPTER_3_COLOSSUS -> colossusCrag
        ChapterZone.CHAPTER_4_HEART_OF_AURORA -> floatArrayOf(0.56f, 0.66f, 0.84f, 1f)
      }
      val emit = when (zone) {
        ChapterZone.CHAPTER_2_ASH_REALM -> if (idx % 2 == 0) volcanicGlow else floatArrayOf(0f, 0f, 0f, 0f)
        ChapterZone.CHAPTER_4_HEART_OF_AURORA -> floatArrayOf(0.14f, 0.45f, 0.85f, 0.35f)
        else -> floatArrayOf(0f, 0f, 0f, 0f)
      }
      val hL = 16f + (idx % 3) * 6.5f
      val hR = 18f + ((idx + 1) % 3) * 6.0f
      add(RockProp(-50f, z, 15f, hL, 16f, (idx * 27f) % 360f, isSpire = true, color = col, emission = emit, hasCollision = false))
      add(RockProp(50f, z - 6f, 15f, hR, 16f, (idx * 41f) % 360f, isSpire = true, color = col, emission = emit, hasCollision = false))
      z -= 16f
      idx++
    }
    // Penhasco ao sul atrás do ponto de partida (z = 24)
    for (x in listOf(-36f, -20f, -6f, 8f, 22f, 36f)) {
      add(RockProp(x, 24f, 16f, 17f + abs(x) * 0.25f, 14f, x * 7f, isSpire = true, color = darkMountain, hasCollision = false))
    }

    // 2. Aglomerados de rochas com musgo na Floresta Antiga (Cap 1)
    val forestBoulders = listOf(
      Triple(-6.5f, 1.5f, 2.2f), Triple(7.2f, 2.2f, 2.5f),
      Triple(-16f, -13f, 2.8f), Triple(16f, -13f, 2.6f),
      Triple(-6.5f, -22f, 2.1f), Triple(6.8f, -24f, 2.4f),
      Triple(-28f, -27f, 3.2f), Triple(-16f, -38f, 2.3f),
      Triple(-29f, -41f, 3.4f), Triple(18f, -19f, 2.6f),
      Triple(31f, -24f, 3.0f), Triple(29f, -35f, 2.7f),
      Triple(-10f, -58f, 2.5f), Triple(10f, -58f, 2.8f)
    )
    for ((bx, bz, bs) in forestBoulders) {
      add(RockProp(bx, bz, bs * 1.25f, bs * 0.85f, bs, (bx * 19f) % 360f, isSpire = false, color = mossRock, hasCollision = true))
      add(RockProp(bx + bs * 0.65f, bz - bs * 0.35f, bs * 0.65f, bs * 0.55f, bs * 0.7f, (bz * 13f) % 360f, isSpire = true, color = mossRock, hasCollision = false))
    }

    // 3. Aglomerados de cristais azuis na Floresta e no Templo Celestial
    for ((cx, cz) in listOf(
      Pair(-25f, -34f), Pair(-15f, -53f), Pair(27f, -31f),
      Pair(-14f, -166f), Pair(14f, -166f),
      Pair(-15f, -228f), Pair(15f, -228f), Pair(-16f, -256f), Pair(16f, -256f)
    )) {
      add(RockProp(cx, cz, 1.4f, 3.6f, 1.4f, 20f, isSpire = true, color = crystalSpire, emission = crystalEmit, hasCollision = true))
      add(RockProp(cx + 0.9f, cz + 0.5f, 0.9f, 2.2f, 0.9f, 55f, isSpire = true, color = crystalSpire, emission = crystalEmit, hasCollision = false))
    }

    // 4. Espirais vulcânicas pontiagudas no Reino das Cinzas (Cap 2)
    for ((vx, vz, vh) in listOf(
      Triple(-11f, -77f, 6.5f), Triple(11f, -77f, 7.0f),
      Triple(-18f, -86f, 8.2f), Triple(14f, -85f, 6.8f),
      Triple(-10f, -96f, 5.8f), Triple(10f, -96f, 6.2f),
      Triple(-27f, -108f, 9.0f), Triple(29f, -108f, 8.5f),
      Triple(-20f, -124f, 8.0f), Triple(20f, -124f, 8.2f),
      Triple(-22f, -140f, 9.5f), Triple(22f, -140f, 9.0f)
    )) {
      add(RockProp(vx, vz, 3.2f, vh, 3.2f, vx * 11f, isSpire = true, color = volcanicCrag, emission = volcanicGlow, hasCollision = true))
    }

    // 5. Monólitos pontiagudos de granito no Cap 3 (O Colosso)
    for ((cx, cz, ch) in listOf(
      Triple(-14f, -154f, 7.5f), Triple(14f, -154f, 7.5f),
      Triple(-29f, -170f, 10f), Triple(26f, -166f, 9.2f),
      Triple(-28f, -196f, 11f), Triple(28f, -196f, 11f)
    )) {
      add(RockProp(cx, cz, 3.8f, ch, 3.8f, cz * 9f, isSpire = true, color = colossusCrag, hasCollision = true))
    }
  }

  // --- ESTRUTURAS ARQUITETÔNICAS: TORRE DE VIGIA, ARCOS, MURALHAS EM RUÍNAS, COLUNAS CAÍDAS ---
  val pillars: List<PillarProp> = buildList {
    val stoneCol = floatArrayOf(0.50f, 0.56f, 0.65f, 1f)
    val darkStone = floatArrayOf(0.40f, 0.45f, 0.54f, 1f)
    val blueRune = floatArrayOf(0.18f, 0.68f, 1.0f, 0.55f)
    val obsidianCol = floatArrayOf(0.36f, 0.30f, 0.34f, 1f)
    val lavaGlow = floatArrayOf(1.0f, 0.45f, 0.12f, 0.85f)
    val colossusStone = floatArrayOf(0.46f, 0.52f, 0.62f, 1f)
    val marbleCol = floatArrayOf(0.84f, 0.88f, 0.96f, 1f)
    val celestialGlow = floatArrayOf(0.32f, 0.86f, 1.0f, 0.85f)
    val noEmit = floatArrayOf(0f, 0f, 0f, 0f)

    // CAP 1: Portal de Pedra Inicial atrás da praça (z = 11)
    add(PillarProp(-4.5f, 11f, 1.8f, 6.5f, 1.8f, stoneCol, blueRune))
    add(PillarProp(4.5f, 11f, 1.8f, 6.5f, 1.8f, stoneCol, blueRune))
    add(PillarProp(0f, 11f, 10.6f, 1.3f, 2.0f, stoneCol, floatArrayOf(0.12f, 0.48f, 0.85f, 0.30f), hasCollision = false, baseY = 5.8f))

    // CAP 1: Arco Principal após a ponte + muros quebrados
    add(PillarProp(-3.8f, -24f, 1.5f, 6.2f, 1.5f, stoneCol, blueRune))
    add(PillarProp(3.8f, -24f, 1.5f, 6.2f, 1.5f, stoneCol, blueRune))
    add(PillarProp(0f, -24f, 9.2f, 1.2f, 1.6f, stoneCol, floatArrayOf(0.12f, 0.45f, 0.78f, 0.28f), hasCollision = false, baseY = 5.6f))
    // Muros baixos em ruínas flanqueando o caminho
    add(PillarProp(-7.8f, -24f, 5.5f, 1.9f, 1.0f, darkStone, noEmit, rotY = 12f))
    add(PillarProp(7.8f, -24f, 5.5f, 1.6f, 1.0f, darkStone, noEmit, rotY = -10f))
    // Coluna caída diagonalmente na floresta
    add(PillarProp(-6.2f, -38f, 1.1f, 4.6f, 1.1f, stoneCol, noEmit, rotY = 30f, tiltZ = 76f, hasCollision = false))
    add(PillarProp(6.2f, -42f, 1.3f, 5.0f, 1.3f, stoneCol, blueRune))

    // CAP 1 (LESTE): TORRE DE VIGIA EM RUÍNAS (x = 24, z = -26) — 4 muralhas arqueadas + ameias!
    add(PillarProp(20f, -22f, 1.6f, 6.8f, 1.6f, stoneCol, blueRune))
    add(PillarProp(28f, -22f, 1.6f, 8.2f, 1.6f, stoneCol, blueRune))
    add(PillarProp(20f, -30f, 1.6f, 5.2f, 1.6f, stoneCol, noEmit))
    add(PillarProp(28f, -30f, 1.6f, 7.6f, 1.6f, stoneCol, blueRune))
    add(PillarProp(24f, -21.5f, 7.6f, 2.4f, 1.1f, darkStone, noEmit))
    add(PillarProp(28.5f, -26f, 1.1f, 3.6f, 7.6f, darkStone, noEmit))

    // CAP 1 (OESTE): ARCO E ANFITEATRO DE RUÍNAS DA CLAREIRA DOS SUSSURROS (x = -22, z = -38)
    add(PillarProp(-22f, -29f, 1.4f, 5.2f, 1.4f, stoneCol, blueRune))
    add(PillarProp(-27.5f, -36f, 1.3f, 4.5f, 1.3f, stoneCol, blueRune))
    add(PillarProp(-27.5f, -41f, 1.3f, 3.8f, 1.3f, stoneCol, noEmit))
    add(PillarProp(-16.5f, -42f, 1.3f, 4.8f, 1.3f, stoneCol, blueRune))
    add(PillarProp(-22f, -45f, 6.4f, 2.0f, 1.1f, darkStone, noEmit))

    // CAP 2: FORTALEZA DESTRUÍDA NO REINO DAS CINZAS — Portão de Entrada + Muralhas + Pilares da Arena
    add(PillarProp(-6.5f, -76f, 2.4f, 9.8f, 2.4f, obsidianCol, lavaGlow))
    add(PillarProp(6.5f, -76f, 2.4f, 9.8f, 2.4f, obsidianCol, lavaGlow))
    add(PillarProp(0f, -76f, 14.5f, 1.8f, 2.2f, obsidianCol, lavaGlow, hasCollision = false, baseY = 8.4f))
    add(PillarProp(-14f, -76f, 10f, 3.6f, 1.6f, obsidianCol, noEmit))
    add(PillarProp(14f, -76f, 10f, 3.6f, 1.6f, obsidianCol, noEmit))

    // Ruínas da Forja Leste (x = 24, z = -102) e Ala Oeste (x = -22, z = -102)
    add(PillarProp(20f, -97f, 1.8f, 7.2f, 1.8f, obsidianCol, lavaGlow))
    add(PillarProp(28f, -97f, 1.8f, 6.0f, 1.8f, obsidianCol, lavaGlow))
    add(PillarProp(24f, -108f, 8.5f, 3.0f, 1.4f, obsidianCol, noEmit))
    add(PillarProp(-18f, -98f, 1.8f, 6.8f, 1.8f, obsidianCol, lavaGlow))
    add(PillarProp(-26f, -106f, 2.0f, 8.2f, 2.0f, obsidianCol, lavaGlow))

    // Pilares da arena de Ignisur (z = -132)
    for ((px, pz) in listOf(
      Pair(-14f, -122f), Pair(14f, -122f),
      Pair(-16f, -132f), Pair(16f, -132f),
      Pair(-14f, -142f), Pair(14f, -142f)
    )) {
      add(PillarProp(px, pz, 2.0f, 8.5f, 2.0f, obsidianCol, lavaGlow))
    }

    // CAP 3: Ponte Monumental e Anfiteatro de Vorghan (z = -186)
    for (z in listOf(-154f, -162f, -170f)) {
      add(PillarProp(-6.2f, z, 1.8f, 7.5f, 1.8f, colossusStone, blueRune))
      add(PillarProp(6.2f, z, 1.8f, 7.5f, 1.8f, colossusStone, blueRune))
    }
    // Colunas tombadas gigantes nos pátios laterais
    add(PillarProp(-18f, -162f, 1.6f, 7.2f, 1.6f, colossusStone, noEmit, rotY = 25f, tiltZ = 78f, hasCollision = false))
    add(PillarProp(18f, -164f, 1.6f, 6.8f, 1.6f, colossusStone, noEmit, rotY = -30f, tiltZ = -75f, hasCollision = false))

    val arenaZ = BossArchetype.VORGHAN.arenaZ
    for (i in 0 until 8) {
      val angle = Math.toRadians(i * 45.0)
      val rx = (cos(angle) * 20.5).toFloat()
      val rz = arenaZ + (sin(angle) * 20.5).toFloat()
      if (abs(rx) > 5.5f) {
        add(PillarProp(rx, rz, 2.5f, 13.5f, 2.5f, colossusStone, blueRune))
      }
    }

    // CAP 4: Templo Celestial — Colunatas centrais, galerias laterais e arcos de mármore
    for (z in listOf(-222f, -234f, -246f, -258f, -268f)) {
      add(PillarProp(-11f, z, 1.6f, 11f, 1.6f, marbleCol, celestialGlow))
      add(PillarProp(11f, z, 1.6f, 11f, 1.6f, marbleCol, celestialGlow))
    }
    // Arcos das galerias laterais
    add(PillarProp(-22f, -228f, 1.4f, 8.5f, 1.4f, marbleCol, celestialGlow))
    add(PillarProp(-22f, -246f, 1.4f, 8.5f, 1.4f, marbleCol, celestialGlow))
    add(PillarProp(22f, -228f, 1.4f, 8.5f, 1.4f, marbleCol, celestialGlow))
    add(PillarProp(22f, -246f, 1.4f, 8.5f, 1.4f, marbleCol, celestialGlow))
    add(PillarProp(0f, -222f, 23.6f, 1.5f, 2.0f, marbleCol, celestialGlow, hasCollision = false, baseY = 10.2f))
  }

  // --- BRASEIROS DE FOGO E LANTERNAS ARCANAS (iluminação diegética e pontos de referência) ---
  val braziers: List<BrazierProp> = listOf(
    // Praça Inicial & Entrada
    BrazierProp(-4.6f, 1.5f, isFire = false),
    BrazierProp(4.6f, 1.5f, isFire = false),
    BrazierProp(-4.2f, -10f, isFire = false),
    BrazierProp(4.2f, -10f, isFire = false),
    // Torre de Vigia Leste (fogueira acesa!)
    BrazierProp(24f, -26f, isFire = true, scale = 1.35f),
    BrazierProp(19.5f, -12f, isFire = false),
    // Clareira Oeste
    BrazierProp(-18f, -12f, isFire = true),
    BrazierProp(-22f, -34f, isFire = false, scale = 1.2f),
    // Altar do Despertar
    BrazierProp(-7f, -61f, isFire = false, scale = 1.2f),
    BrazierProp(7f, -61f, isFire = false, scale = 1.2f),
    // Reino das Cinzas (braseiros flamejantes)
    BrazierProp(-5.5f, -83f, isFire = true, scale = 1.25f),
    BrazierProp(5.5f, -83f, isFire = true, scale = 1.25f),
    BrazierProp(24f, -102f, isFire = true, scale = 1.3f),
    BrazierProp(-22f, -102f, isFire = true, scale = 1.2f),
    BrazierProp(-10f, -120f, isFire = true, scale = 1.3f),
    BrazierProp(10f, -120f, isFire = true, scale = 1.3f),
    // Colosso e Templo Celestial
    BrazierProp(-5f, -176f, isFire = false, scale = 1.25f),
    BrazierProp(5f, -176f, isFire = false, scale = 1.25f),
    BrazierProp(-9f, -230f, isFire = false, scale = 1.2f),
    BrazierProp(9f, -230f, isFire = false, scale = 1.2f)
  )

  // --- FLORA MÁGICA (COGUMELOS LUMINOSOS E TUFOS ARCANOS NA FLORESTA) ---
  val flora: List<FloraProp> = listOf(
    FloraProp(-6.2f, -3.5f, 1.0f, floatArrayOf(0.28f, 0.90f, 1.0f, 1f)),
    FloraProp(6.8f, -5.0f, 0.9f, floatArrayOf(0.25f, 0.96f, 0.72f, 1f)),
    FloraProp(-10.5f, -13.5f, 1.15f, floatArrayOf(0.32f, 0.88f, 1.0f, 1f)),
    FloraProp(10.2f, -13.2f, 1.0f, floatArrayOf(0.32f, 0.88f, 1.0f, 1f)),
    FloraProp(-25f, -21f, 1.2f, floatArrayOf(0.55f, 0.45f, 1.0f, 1f)),
    FloraProp(-28f, -36f, 1.25f, floatArrayOf(0.25f, 0.95f, 0.75f, 1f)),
    FloraProp(-17f, -49f, 1.1f, floatArrayOf(0.28f, 0.90f, 1.0f, 1f)),
    FloraProp(20f, -29f, 1.0f, floatArrayOf(0.25f, 0.95f, 0.72f, 1f)),
    FloraProp(30f, -27f, 1.15f, floatArrayOf(0.58f, 0.45f, 1.0f, 1f)),
    FloraProp(-8f, -56f, 1.2f, floatArrayOf(0.30f, 0.92f, 1.0f, 1f)),
    FloraProp(8.5f, -56f, 1.1f, floatArrayOf(0.30f, 0.92f, 1.0f, 1f))
  )

  // Santuários de cura e recarga espalhados entre os capítulos (4 no total)
  val sanctuaries: List<SanctuarySpot> = listOf(
    SanctuarySpot("sanctuary_ch1", -18f, -54f, ChapterZone.CHAPTER_1_AWAKENING),
    SanctuarySpot("sanctuary_ch2", -22f, -102f, ChapterZone.CHAPTER_2_ASH_REALM),
    SanctuarySpot("sanctuary_ch3", 15f, -162f, ChapterZone.CHAPTER_3_COLOSSUS),
    SanctuarySpot("sanctuary_ch4", 0f, -226f, ChapterZone.CHAPTER_4_HEART_OF_AURORA)
  )

  // Relíquias ocultas em áreas de exploração lateral (4 no total — aumentam Vida Máxima e Dano!)
  val relics: List<RelicSpot> = listOf(
    RelicSpot("relic_forest", "Cálice de Musgo Azul", -22f, -38f, hpBonus = 20f, atkBonus = 4f),
    RelicSpot("relic_ash", "Brasa da Fênix Sombria", 24f, -102f, hpBonus = 20f, atkBonus = 6f),
    RelicSpot("relic_colossus", "Runa do Titã", -22f, -174f, hpBonus = 25f, atkBonus = 6f),
    RelicSpot("relic_star", "Fragmento Estelar", 20f, -238f, hpBonus = 30f, atkBonus = 8f)
  )

  // Grupos de inimigos temáticos espalhados pela rota principal e pelas alas leste/oeste
  val enemySpawns: List<EnemySpawn> = listOf(
    // Cap 1 — Floresta Antiga (Centro + Torre Leste + Clareira Oeste)
    EnemySpawn("e_ch1_1", EnemyArchetype.RUNIC_LURKER, -4f, -28f, ChapterZone.CHAPTER_1_AWAKENING),
    EnemySpawn("e_ch1_2", EnemyArchetype.ASH_WARRIOR, 5f, -34f, ChapterZone.CHAPTER_1_AWAKENING),
    EnemySpawn("e_ch1_3", EnemyArchetype.SHADOW_MAGE, -20f, -34f, ChapterZone.CHAPTER_1_AWAKENING),
    EnemySpawn("e_ch1_4", EnemyArchetype.ASH_WARRIOR, 24f, -24f, ChapterZone.CHAPTER_1_AWAKENING),
    EnemySpawn("e_ch1_5", EnemyArchetype.RUNIC_LURKER, 21f, -34f, ChapterZone.CHAPTER_1_AWAKENING),
    EnemySpawn("e_ch1_6", EnemyArchetype.RUNIC_LURKER, 9f, -50f, ChapterZone.CHAPTER_1_AWAKENING),
    EnemySpawn("e_ch1_7", EnemyArchetype.ASH_WARRIOR, -5f, -54f, ChapterZone.CHAPTER_1_AWAKENING),

    // Cap 2 — Reino das Cinzas (Entrada + Forja Leste + Ala Oeste)
    EnemySpawn("e_ch2_1", EnemyArchetype.MAGMA_HOUND, -6f, -83f, ChapterZone.CHAPTER_2_ASH_REALM),
    EnemySpawn("e_ch2_2", EnemyArchetype.MAGMA_HOUND, 7f, -84f, ChapterZone.CHAPTER_2_ASH_REALM),
    EnemySpawn("e_ch2_3", EnemyArchetype.ASH_WARRIOR, -16f, -101f, ChapterZone.CHAPTER_2_ASH_REALM),
    EnemySpawn("e_ch2_4", EnemyArchetype.SHADOW_MAGE, 21f, -100f, ChapterZone.CHAPTER_2_ASH_REALM),
    EnemySpawn("e_ch2_5", EnemyArchetype.MAGMA_HOUND, 24f, -106f, ChapterZone.CHAPTER_2_ASH_REALM),
    EnemySpawn("e_ch2_6", EnemyArchetype.FROST_GOLEM, 0f, -112f, ChapterZone.CHAPTER_2_ASH_REALM),

    // Cap 3 — Calçada e Pátios do Colosso
    EnemySpawn("e_ch3_1", EnemyArchetype.FROST_GOLEM, -7f, -158f, ChapterZone.CHAPTER_3_COLOSSUS),
    EnemySpawn("e_ch3_2", EnemyArchetype.RUNIC_LURKER, 8f, -162f, ChapterZone.CHAPTER_3_COLOSSUS),
    EnemySpawn("e_ch3_3", EnemyArchetype.SHADOW_MAGE, -19f, -172f, ChapterZone.CHAPTER_3_COLOSSUS),
    EnemySpawn("e_ch3_4", EnemyArchetype.SHADOW_MAGE, 0f, -168f, ChapterZone.CHAPTER_3_COLOSSUS),

    // Cap 4 — Templo Celestial e Galerias Laterais
    EnemySpawn("e_ch4_1", EnemyArchetype.VOID_HORROR, -16f, -236f, ChapterZone.CHAPTER_4_HEART_OF_AURORA),
    EnemySpawn("e_ch4_2", EnemyArchetype.VOID_HORROR, 16f, -236f, ChapterZone.CHAPTER_4_HEART_OF_AURORA),
    EnemySpawn("e_ch4_3", EnemyArchetype.FROST_GOLEM, 0f, -244f, ChapterZone.CHAPTER_4_HEART_OF_AURORA)
  )
}
