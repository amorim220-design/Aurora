package com.example.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.model.BossArchetype
import com.example.game.model.ChapterZone
import com.example.game.model.EnemyArchetype
import com.example.game.model.GameHudSnapshot
import com.example.game.world.AuroraLoreCatalog
import com.example.ui.theme.ArcaneBlue
import com.example.ui.theme.ArcaneCyan
import com.example.ui.theme.CrimsonHealth
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.DeepAbyss
import com.example.ui.theme.RunicGold
import com.example.ui.theme.SlateStone

/**
 * Códice de Aurora: Histórias descobertas, Mapa dos 4 Capítulos com Viagem Rápida e Bestiário de Chefões.
 */
@Composable
fun LoreCodexDialog(
  snapshot: GameHudSnapshot,
  onTeleportChapter: (ChapterZone) -> Unit,
  onDismiss: () -> Unit
) {
  var selectedTab by remember { mutableIntStateOf(0) }
  val tabs = listOf(
    "Histórias (${snapshot.discoveredLoreIds.size}/${AuroraLoreCatalog.loreEntries.size})",
    "Mapa & Capítulos",
    "Bestiário & Chefões (${snapshot.defeatedBosses.size}/3)"
  )

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Card(
      modifier = Modifier
        .fillMaxWidth(0.94f)
        .fillMaxHeight(0.92f)
        .testTag("lore_codex_dialog"),
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(containerColor = DeepAbyss),
      border = BorderStroke(1.5.dp, RunicGold.copy(alpha = 0.65f))
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        // Cabeçalho
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(DarkSurfaceElevated)
            .padding(horizontal = 20.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(RunicGold.copy(alpha = 0.18f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.AutoStories,
                contentDescription = null,
                tint = RunicGold,
                modifier = Modifier.size(20.dp)
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = "CÓDICE DE AURORA — HISTÓRIAS & EXPLORAÇÃO",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = Color.White
              )
              Text(
                text = "Relíquias: ${snapshot.stats.relicsCollected}/${snapshot.stats.totalRelics} • Inimigos derrotados: ${snapshot.stats.enemiesDefeated} • Poder: ${snapshot.stats.attackPower.toInt()}",
                fontSize = 11.sp,
                color = RunicGold
              )
            }
          }

          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("close_codex_btn")
          ) {
            Icon(Icons.Default.Close, contentDescription = "Fechar Códice", tint = Color.White)
          }
        }

        ScrollableTabRow(
          selectedTabIndex = selectedTab,
          containerColor = DarkSurface,
          contentColor = RunicGold,
          edgePadding = 16.dp,
          indicator = { tabPositions ->
            TabRowDefaults.SecondaryIndicator(
              Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
              color = RunicGold
            )
          }
        ) {
          tabs.forEachIndexed { index, title ->
            Tab(
              selected = selectedTab == index,
              onClick = { selectedTab = index },
              text = {
                Text(
                  text = title,
                  fontSize = 13.sp,
                  fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                  color = if (selectedTab == index) RunicGold else Color.LightGray
                )
              }
            )
          }
        }

        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
        ) {
          when (selectedTab) {
            0 -> LoreChroniclesTab(snapshot)
            1 -> ChaptersMapTab(snapshot, onTeleportChapter = {
              onTeleportChapter(it)
              onDismiss()
            })
            2 -> BestiaryBossesTab(snapshot)
          }
        }
      }
    }
  }
}

@Composable
private fun LoreChroniclesTab(snapshot: GameHudSnapshot) {
  val scrollState = rememberScrollState()
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(scrollState),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // Crônicas principais dos 4 capítulos
    Text(
      text = "Crônica da Campanha",
      fontWeight = FontWeight.Bold,
      fontSize = 15.sp,
      color = ArcaneCyan
    )
    for (zone in ChapterZone.values()) {
      val unlocked = zone in snapshot.unlockedChapters
      val intro = AuroraLoreCatalog.chapterIntros[zone]
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (unlocked) ArcaneCyan.copy(alpha = 0.45f) else SlateStone.copy(alpha = 0.25f))
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = if (unlocked) Icons.Default.AutoStories else Icons.Default.Lock,
              contentDescription = null,
              tint = if (unlocked) ArcaneCyan else SlateStone,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "${zone.title} — ${zone.subtitle}",
              fontWeight = FontWeight.Bold,
              fontSize = 13.sp,
              color = if (unlocked) Color.White else Color.Gray
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = if (unlocked && intro != null) intro.text else "Explore ao norte para revelar este capítulo da história de Aurora.",
            fontSize = 12.sp,
            color = if (unlocked) Color.LightGray else Color.Gray,
            lineHeight = 17.sp
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = "Monólitos e Pergaminhos Encontrados na Exploração",
      fontWeight = FontWeight.Bold,
      fontSize = 15.sp,
      color = RunicGold
    )

    for (entry in AuroraLoreCatalog.loreEntries) {
      val discovered = entry.id in snapshot.discoveredLoreIds
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (discovered) RunicGold.copy(alpha = 0.55f) else SlateStone.copy(alpha = 0.25f))
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = if (discovered) entry.title else "Monólito Oculto (${entry.chapter.title})",
              fontWeight = FontWeight.Bold,
              fontSize = 13.sp,
              color = if (discovered) RunicGold else Color.Gray
            )
            Text(
              text = if (discovered) entry.author else "Não descoberto",
              fontSize = 11.sp,
              fontStyle = FontStyle.Italic,
              color = Color.LightGray
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = if (discovered) entry.fullText else "Aproxime-se do monólito dourado em ${entry.chapter.subtitle} para desbloquear esta história.",
            fontSize = 12.sp,
            color = if (discovered) Color.White else Color.Gray,
            lineHeight = 17.sp
          )
        }
      }
    }
  }
}

@Composable
private fun ChaptersMapTab(
  snapshot: GameHudSnapshot,
  onTeleportChapter: (ChapterZone) -> Unit
) {
  val scrollState = rememberScrollState()
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(scrollState),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Text(
      text = "Mapa Interconectado (280m) — Viagem Rápida entre Capítulos",
      fontWeight = FontWeight.Bold,
      fontSize = 15.sp,
      color = ArcaneCyan
    )
    Text(
      text = "Você pode caminhar livremente sem telas de carregamento entre todos os 4 capítulos ou viajar diretamente para testar qualquer região e chefão.",
      fontSize = 12.sp,
      color = Color.LightGray
    )

    for (zone in ChapterZone.values()) {
      val isCurrent = snapshot.currentChapter == zone
      val bossForZone = BossArchetype.values().find { it.chapter == zone }
      val bossDefeated = bossForZone != null && bossForZone in snapshot.defeatedBosses
      val loreCount = AuroraLoreCatalog.loreEntries.count { it.chapter == zone }
      val loreFound = AuroraLoreCatalog.loreEntries.count { it.chapter == zone && it.id in snapshot.discoveredLoreIds }

      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, if (isCurrent) ArcaneCyan else SlateStone.copy(alpha = 0.35f))
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Explore, contentDescription = null, tint = if (isCurrent) ArcaneCyan else RunicGold, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = zone.title,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = Color.White
              )
              if (isCurrent) {
                Spacer(modifier = Modifier.width(8.dp))
                Text("[AQUI]", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ArcaneCyan)
              }
            }
            Text(text = zone.subtitle, fontSize = 12.sp, color = Color.LightGray)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = buildString {
                append("Histórias: $loreFound/$loreCount")
                if (bossForZone != null) {
                  append(" • Chefe: ${bossForZone.displayName}")
                  if (bossDefeated) append(" (Derrotado)")
                } else {
                  append(" • Altar do Despertar")
                }
              },
              fontSize = 11.sp,
              color = if (bossDefeated) ArcaneCyan else RunicGold
            )
          }

          Spacer(modifier = Modifier.width(12.dp))

          Button(
            onClick = { onTeleportChapter(zone) },
            colors = ButtonDefaults.buttonColors(containerColor = if (isCurrent) DarkSurface else ArcaneBlue),
            modifier = Modifier
              .height(48.dp)
              .testTag("teleport_chapter_${zone.number}")
          ) {
            Icon(Icons.Default.Place, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(if (isCurrent) "Reiniciar Zona" else "Viajar", fontSize = 12.sp, color = Color.White)
          }
        }
      }
    }
  }
}

@Composable
private fun BestiaryBossesTab(snapshot: GameHudSnapshot) {
  val scrollState = rememberScrollState()
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(scrollState),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Text(
      text = "Chefões Monumentais da Campanha",
      fontWeight = FontWeight.Bold,
      fontSize = 15.sp,
      color = CrimsonHealth
    )

    for (boss in BossArchetype.values()) {
      val defeated = boss in snapshot.defeatedBosses
      val tactics = when (boss) {
        BossArchetype.IGNISUR -> "Esquive das bolas de fogo em leque e pule ou dê dash através da Nova de Fogo ao chão."
        BossArchetype.VORGHAN -> "Gigante de pedra com núcleo azul e machado colossal. Salte sobre a onda sísmica azul e contra-ataque com Aurora Burst."
        BossArchetype.VALKETH -> "Guardião celestial levitante. Use esquiva com invulnerabilidade para atravessar a barragem espiral do vazio."
      }
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (defeated) ArcaneCyan else CrimsonHealth.copy(alpha = 0.6f))
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "${boss.displayName}, ${boss.title}",
              fontWeight = FontWeight.Bold,
              fontSize = 14.sp,
              color = Color.White
            )
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = if (defeated) ArcaneBlue.copy(alpha = 0.35f) else CrimsonHealth.copy(alpha = 0.25f)
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = if (defeated) Icons.Default.CheckCircle else Icons.Default.Shield,
                  contentDescription = null,
                  tint = if (defeated) ArcaneCyan else CrimsonHealth,
                  modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = if (defeated) "Derrotado" else "HP ${boss.maxHp.toInt()}",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = Color.White
                )
              }
            }
          }
          Text(text = boss.chapter.title, fontSize = 11.sp, color = RunicGold)
          Spacer(modifier = Modifier.height(4.dp))
          Text(text = tactics, fontSize = 12.sp, color = Color.LightGray)
        }
      }
    }

    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = "Inimigos dos Reinos (6 Arquétipos Ativos)",
      fontWeight = FontWeight.Bold,
      fontSize = 15.sp,
      color = ArcaneCyan
    )

    for (enemy in EnemyArchetype.values()) {
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, SlateStone.copy(alpha = 0.3f))
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(enemy.displayName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
            Text(
              text = if (enemy.isRanged) "Combate à distância • Projéteis mágicos" else "Combate corpo a corpo • Velocidade ${enemy.moveSpeed}",
              fontSize = 11.sp,
              color = Color.LightGray
            )
          }
          Text(
            text = "HP ${enemy.maxHp.toInt()} | ATQ ${enemy.attackDamage.toInt()}",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = ArcaneCyan
          )
        }
      }
    }
  }
}
