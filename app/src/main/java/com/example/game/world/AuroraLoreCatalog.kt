package com.example.game.world

import com.example.game.model.BossArchetype
import com.example.game.model.ChapterZone
import com.example.game.model.LoreEntry
import com.example.game.model.StoryNotification

/**
 * Catálogo narrativo e Códice de Histórias de Projeto Aurora.
 * Contém os capítulos da campanha, crônicas ocultas no mapa e falas de chefões.
 */
object AuroraLoreCatalog {

  val chapterIntros: Map<ChapterZone, StoryNotification> = mapOf(
    ChapterZone.CHAPTER_1_AWAKENING to StoryNotification(
      speaker = "Crônica I — O Despertar",
      title = "A Floresta dos Sussurros Antigos",
      text = "Séculos após a Ruptura do Sol Azul, Malachai desperta sob raízes petrificadas. As runas da floresta voltam a pulsar: o Coração de Aurora chama seu último guardião."
    ),
    ChapterZone.CHAPTER_2_ASH_REALM to StoryNotification(
      speaker = "Crônica II — Reino das Cinzas",
      title = "A Fortaleza de Obsidiana",
      text = "Além da clareira, a terra sangra fogo. Aqui a Ordem da Chama tentou forjar uma nova aurora com cinzas e sangue — e despertou a fúria eterna de Ignisur."
    ),
    ChapterZone.CHAPTER_3_COLOSSUS to StoryNotification(
      speaker = "Crônica III — O Colosso",
      title = "O Anfiteatro de Vorghan",
      text = "O solo treme sob passos de vinte e cinco metros. Vorghan, o gigante esculpido da própria montanha, guarda a ponte celestial com seu machado ancestral e seu núcleo azul."
    ),
    ChapterZone.CHAPTER_4_HEART_OF_AURORA to StoryNotification(
      speaker = "Crônica IV — O Coração de Aurora",
      title = "O Templo Entre as Estrelas",
      text = "No cume do firmamento estilhaçado, os cristais flutuam sobre o abismo. Val'Keth, o Guardião Celestial, sucumbiu ao vazio e impede o renascimento do mundo."
    )
  )

  val loreEntries: List<LoreEntry> = listOf(
    LoreEntry(
      id = "lore_01_rupture",
      title = "I. A Noite da Ruptura",
      chapter = ChapterZone.CHAPTER_1_AWAKENING,
      author = "Arquivista Soren",
      summary = "Como o Sol Azul de Aurora se partiu e mergulhou os reinos no crepúsculo eterno.",
      fullText = "Quando os sete arcanistas tentaram aprisionar o Coração de Aurora em pedra viva, o céu rasgou-se em relâmpagos ciano. O sol apagou-se em um crepúsculo sem fim, e fragmentos de mana pura caíram sobre as florestas antigas, dando vida às raízes e corrompendo os fracos de espírito.",
      worldX = -18f,
      worldZ = -26f
    ),
    LoreEntry(
      id = "lore_02_oath_blade",
      title = "II. O Juramento da Lâmina Rúnica",
      chapter = ChapterZone.CHAPTER_1_AWAKENING,
      author = "Ordem dos Despertos",
      summary = "A origem da espada que canaliza energia arcana diretamente do portador.",
      fullText = "Apenas um Desperto pode empunhar aço gravado em safira estelar sem ser consumido. Cada golpe libera ecos da antiga magia de Aurora, permitindo cortar tanto a carne das criaturas das cinzas quanto as barreiras do vazio.",
      worldX = 17f,
      worldZ = -52f
    ),
    LoreEntry(
      id = "lore_03_ash_pact",
      title = "III. O Pacto das Cinzas",
      chapter = ChapterZone.CHAPTER_2_ASH_REALM,
      author = "General Kaelen (Último Registro)",
      summary = "Ignisur sacrificou suas asas para conter a escuridão, mas enlouqueceu nas chamas.",
      fullText = "Nossa fortaleza arde há trezentos invernos. Ignisur prometeu que o fogo substituiria a luz perdida de Aurora. Quando o vulcão despertou sob nossos pés, suas asas viraram brasas vivas e ele trancou os portões para que ninguém jamais alcançasse a ponte do Colosso.",
      worldX = -22f,
      worldZ = -96f
    ),
    LoreEntry(
      id = "lore_04_forging_vorghan",
      title = "IV. A Forja de Vorghan",
      chapter = ChapterZone.CHAPTER_3_COLOSSUS,
      author = "Mestre Escultor Thrain",
      summary = "O segredo do núcleo azul brilhante dentro do peito do gigante de pedra.",
      fullText = "Ergue-se entre as nuvens com quase trinta metros de granito e runas: Vorghan não nasceu, foi esculpido da espinha da montanha. Selamos um fragmento vivo de Aurora em seu tórax e fechamos seu elmo para que só enxergasse invasores. Apenas quem romper seu ritmo e sobreviver ao seu machado poderá atravessar.",
      worldX = 20f,
      worldZ = -162f
    ),
    LoreEntry(
      id = "lore_05_star_bridge",
      title = "V. Os Degraus do Firmamento",
      chapter = ChapterZone.CHAPTER_4_HEART_OF_AURORA,
      author = "Sacerdotisa Lyra",
      summary = "O templo celestial onde a magia azul nasceu antes da era dos homens.",
      fullText = "Aqui o tempo repousa sobre mármore e obsidiana. Os cristais cantam para aqueles que ainda carregam a centelha intacta. Se você lê esta inscrição, o Colosso tombou e o destino da luz está em suas mãos.",
      worldX = -17f,
      worldZ = -232f
    ),
    LoreEntry(
      id = "lore_06_valketh_fall",
      title = "VI. A Queda de Val'Keth",
      chapter = ChapterZone.CHAPTER_4_HEART_OF_AURORA,
      author = "Inscrição do Trono Partido",
      summary = "O último guardião celestial tentou absorver a corrupção para salvar Aurora.",
      fullText = "Val'Keth ergueu seis braços contra a maré abissal. Para proteger o Coração, ele absorveu o vazio em sua própria estátua de mármore e ouro. Hoje, metade anjo e metade eclipse, ele aguarda um sucessor digno de libertá-lo pelo combate.",
      worldX = 18f,
      worldZ = -242f
    )
  )

  fun bossIntroDialogue(boss: BossArchetype): StoryNotification = when (boss) {
    BossArchetype.IGNISUR -> StoryNotification(
      speaker = "IGNISUR, O SENHOR DAS CINZAS",
      title = "Chefe do Capítulo II",
      text = "\"Trazes a chama azul ao meu túmulo de brasas? Prove que teu despertar sobrevive ao fogo eterno!\"",
      isBossDialogue = true
    )
    BossArchetype.VORGHAN -> StoryNotification(
      speaker = "VORGHAN, O COLOSSO DE PEDRA",
      title = "Chefe Monumental do Capítulo III",
      text = "\"A MONTANHA NÃO SE CURVA. NENHUM MORTAL ATRAVESSARÁ O ANFITEATRO ENQUANTO MEU NÚCLEO PULSAR!\"",
      isBossDialogue = true
    )
    BossArchetype.VALKETH -> StoryNotification(
      speaker = "VAL'KETH, GUARDIÃO CORROMPIDO",
      title = "Chefe Final do Capítulo IV",
      text = "\"Guardei o Coração de Aurora através das eras... Liberta-me desta corrupção ou junta-te às estrelas partidas!\"",
      isBossDialogue = true
    )
  }

  fun bossDefeatDialogue(boss: BossArchetype): StoryNotification = when (boss) {
    BossArchetype.IGNISUR -> StoryNotification(
      speaker = "Ignisur Derrotado",
      title = "Caminho para o Colosso Aberto",
      text = "As chamas de Ignisur se aquietam em cinzas douradas. A ponte de pedra para o Anfiteatro de Vorghan está livre ao norte!",
      isBossDialogue = true
    )
    BossArchetype.VORGHAN -> StoryNotification(
      speaker = "Vorghan Derrotado",
      title = "O Colosso Tombou!",
      text = "O núcleo azul de Vorghan ressoa com sua lâmina, abrindo os degraus celestiais do Coração de Aurora!",
      isBossDialogue = true
    )
    BossArchetype.VALKETH -> StoryNotification(
      speaker = "A Nova Aurora Desperta",
      title = "Campanha Concluída!",
      text = "A corrupção se dissipa em luz safira. O Coração de Aurora volta a brilhar sobre todos os reinos — você completou a jornada!",
      isBossDialogue = true
    )
  }
}
