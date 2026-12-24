package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.North
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.ActiveBossHudState
import com.example.game.model.GameHudSnapshot
import com.example.game.model.MinimapMarkerType
import com.example.game.model.MovementState
import com.example.game.model.PlayerStats
import com.example.game.model.StoryNotification
import com.example.game.world.AuroraLoreCatalog
import com.example.ui.theme.ArcaneBlue
import com.example.ui.theme.ArcaneCyan
import com.example.ui.theme.CrimsonHealth
import com.example.ui.theme.CrimsonHealthDim
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.DeepAbyss
import com.example.ui.theme.RunicGold
import com.example.ui.theme.SapphireMana
import com.example.ui.theme.SapphireManaLight

/**
 * Interface mobile (HUD) completa de Projeto Aurora:
 * Barras HP/MP, Barra de Chefão Monumental, Minimapa de Exploração em tempo real,
 * Banner Narrativo de Histórias, Analógico Virtual e Botões de Combate.
 */
@Composable
fun GameHud(
  snapshot: GameHudSnapshot,
  cameraModeLabel: String,
  onMoveInput: (Float, Float, Boolean) -> Unit,
  onAttack: () -> Unit,
  onDodge: () -> Unit,
  onJump: () -> Unit,
  onMagic: () -> Unit,
  onToggleCamera: () -> Unit,
  onOpenCodex: () -> Unit,
  onOpenGodotHub: () -> Unit,
  onRespawn: () -> Unit,
  onRestartCampaign: () -> Unit
) {
  Box(modifier = Modifier.fillMaxSize()) {

    // 1. Barra de Status do Jogador + Capítulo Atual (Superior Esquerdo)
    PlayerStatusBar(
      stats = snapshot.stats,
      state = snapshot.movementState,
      chapterTitle = snapshot.currentChapter.title,
      loreFound = snapshot.discoveredLoreIds.size,
      loreTotal = AuroraLoreCatalog.loreEntries.size,
      modifier = Modifier
        .align(Alignment.TopStart)
        .padding(start = 18.dp, top = 14.dp)
    )

    // 2. Topo Central: Barra de Chefão (se em combate) ou Bússola de Objetivo + Narrativa
    Column(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = 12.dp)
        .widthIn(max = 380.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      if (snapshot.activeBoss != null) {
        BossHealthBar(boss = snapshot.activeBoss)
      } else {
        ObjectiveBanner(
          text = snapshot.objectiveText,
          distance = snapshot.objectiveDistance
        )
      }

      AnimatedVisibility(
        visible = snapshot.activeStoryBanner != null,
        enter = fadeIn(),
        exit = fadeOut()
      ) {
        snapshot.activeStoryBanner?.let { banner ->
          Spacer(modifier = Modifier.height(6.dp))
          StoryBannerOverlay(banner = banner)
        }
      }
    }

    // 3. Superior Direito: Botões Rápidos (Câmera, Histórias, Hub) + Minimapa de Exploração
    Column(
      modifier = Modifier
        .align(Alignment.TopEnd)
        .padding(end = 18.dp, top = 12.dp),
      horizontalAlignment = Alignment.End
    ) {
      TopActionButtons(
        cameraModeLabel = cameraModeLabel,
        loreCount = snapshot.discoveredLoreIds.size,
        onToggleCamera = onToggleCamera,
        onOpenCodex = onOpenCodex,
        onOpenGodotHub = onOpenGodotHub
      )

      Spacer(modifier = Modifier.height(8.dp))

      ExplorationMinimap(
        snapshot = snapshot,
        onClick = onOpenCodex
      )
    }

    // 4. Analógico Virtual Touch (Inferior Esquerdo)
    VirtualTouchJoystick(
      onMoveInput = onMoveInput,
      modifier = Modifier
        .align(Alignment.BottomStart)
        .padding(start = 32.dp, bottom = 26.dp)
    )

    // 5. Botões de Combate e Ação (Inferior Direito)
    ActionButtonsCluster(
      canCastMagic = snapshot.magicCooldownLeft <= 0f && snapshot.stats.currentMp >= 25f,
      magicCooldownLeft = snapshot.magicCooldownLeft,
      magicCooldownTotal = snapshot.magicCooldownTotal,
      onAttack = onAttack,
      onDodge = onDodge,
      onJump = onJump,
      onMagic = onMagic,
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(end = 32.dp, bottom = 24.dp)
    )

    // 6. Overlay de Derrota ("O Desperto Caiu")
    AnimatedVisibility(
      visible = snapshot.isPlayerDead,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.Center)
    ) {
      DefeatOverlayCard(
        chapterTitle = snapshot.currentChapter.title,
        onRespawn = onRespawn,
        onRestartCampaign = onRestartCampaign
      )
    }

    // 7. Overlay de Vitória Final da Campanha
    AnimatedVisibility(
      visible = snapshot.isCampaignCompleted && !snapshot.isPlayerDead,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.Center)
    ) {
      CampaignVictoryCard(
        snapshot = snapshot,
        onOpenCodex = onOpenCodex,
        onRestartCampaign = onRestartCampaign
      )
    }
  }
}

@Composable
private fun PlayerStatusBar(
  stats: PlayerStats,
  state: MovementState,
  chapterTitle: String,
  loreFound: Int,
  loreTotal: Int,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier.testTag("player_status_bar"),
    shape = RoundedCornerShape(12.dp),
    color = DarkSurface.copy(alpha = 0.88f),
    border = BorderStroke(1.5.dp, ArcaneCyan.copy(alpha = 0.45f))
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(9.dp)
            .clip(CircleShape)
            .background(if (stats.isInvulnerable) ArcaneCyan else RunicGold)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = chapterTitle,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          color = Color.White
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "[${state.label}]",
          fontSize = 10.sp,
          color = ArcaneCyan
        )
      }

      Spacer(modifier = Modifier.height(5.dp))

      // Barra de Vida (HP)
      Row(
        modifier = Modifier.width(185.dp),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(text = "VIDA", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = CrimsonHealth)
        Text(
          text = "${stats.currentHp.toInt()} / ${stats.maxHp.toInt()}",
          fontSize = 9.sp,
          fontWeight = FontWeight.Bold,
          color = Color.White
        )
      }
      Box(
        modifier = Modifier
          .width(185.dp)
          .height(9.dp)
          .clip(RoundedCornerShape(4.dp))
          .background(CrimsonHealthDim.copy(alpha = 0.4f))
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth((stats.currentHp / stats.maxHp).coerceIn(0f, 1f))
            .height(9.dp)
            .background(Brush.horizontalGradient(listOf(CrimsonHealthDim, CrimsonHealth)))
        )
      }

      Spacer(modifier = Modifier.height(5.dp))

      // Barra de Energia Mágica (MP)
      Row(
        modifier = Modifier.width(185.dp),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(text = "MANA", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = ArcaneCyan)
        Text(
          text = "${stats.currentMp.toInt()} / ${stats.maxMp.toInt()}",
          fontSize = 9.sp,
          fontWeight = FontWeight.Bold,
          color = Color.White
        )
      }
      Box(
        modifier = Modifier
          .width(185.dp)
          .height(7.dp)
          .clip(RoundedCornerShape(4.dp))
          .background(SapphireMana.copy(alpha = 0.3f))
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth((stats.currentMp / stats.maxMp).coerceIn(0f, 1f))
            .height(7.dp)
            .background(Brush.horizontalGradient(listOf(SapphireMana, SapphireManaLight)))
        )
      }

      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "Relíquias ${stats.relicsCollected}/${stats.totalRelics} • Crônicas $loreFound/$loreTotal • Abates ${stats.enemiesDefeated}",
        fontSize = 9.sp,
        color = RunicGold
      )
    }
  }
}

@Composable
private fun BossHealthBar(boss: ActiveBossHudState) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("boss_health_bar"),
    shape = RoundedCornerShape(12.dp),
    color = DeepAbyss.copy(alpha = 0.92f),
    border = BorderStroke(1.5.dp, if (boss.isEnraged) RunicGold else CrimsonHealth)
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "${boss.archetype.displayName}, ${boss.archetype.title}",
          fontSize = 12.sp,
          fontWeight = FontWeight.ExtraBold,
          color = Color.White
        )
        Text(
          text = "FASE ${boss.phase} • ${boss.currentHp.toInt()}/${boss.maxHp.toInt()}",
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
          color = if (boss.isEnraged) RunicGold else ArcaneCyan
        )
      }
      Spacer(modifier = Modifier.height(5.dp))
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(11.dp)
          .clip(RoundedCornerShape(6.dp))
          .background(CrimsonHealthDim.copy(alpha = 0.35f))
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth((boss.currentHp / boss.maxHp).coerceIn(0f, 1f))
            .height(11.dp)
            .background(
              Brush.horizontalGradient(
                if (boss.isEnraged) listOf(CrimsonHealth, RunicGold)
                else listOf(CrimsonHealthDim, CrimsonHealth)
              )
            )
        )
      }
    }
  }
}

@Composable
private fun ObjectiveBanner(text: String, distance: Float) {
  Surface(
    modifier = Modifier.testTag("objective_banner"),
    shape = RoundedCornerShape(20.dp),
    color = DarkSurface.copy(alpha = 0.85f),
    border = BorderStroke(1.dp, ArcaneCyan.copy(alpha = 0.5f))
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Icon(
        imageVector = Icons.Default.Navigation,
        contentDescription = null,
        tint = RunicGold,
        modifier = Modifier.size(15.dp)
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = if (distance > 1f) "$text (${distance.toInt()}m)" else text,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color.White
      )
    }
  }
}

@Composable
private fun StoryBannerOverlay(banner: StoryNotification) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("story_banner"),
    shape = RoundedCornerShape(10.dp),
    color = DeepAbyss.copy(alpha = 0.9f),
    border = BorderStroke(1.dp, if (banner.isBossDialogue) CrimsonHealth else RunicGold.copy(alpha = 0.7f))
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
      Text(
        text = "${banner.speaker} • ${banner.title}",
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = if (banner.isBossDialogue) CrimsonHealth else RunicGold
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = banner.text,
        fontSize = 11.sp,
        color = Color.White,
        lineHeight = 15.sp
      )
    }
  }
}

@Composable
private fun TopActionButtons(
  cameraModeLabel: String,
  loreCount: Int,
  onToggleCamera: () -> Unit,
  onOpenCodex: () -> Unit,
  onOpenGodotHub: () -> Unit
) {
  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    FilledTonalButton(
      onClick = onToggleCamera,
      colors = ButtonDefaults.filledTonalButtonColors(containerColor = DarkSurface.copy(alpha = 0.88f)),
      shape = RoundedCornerShape(12.dp),
      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
      modifier = Modifier
        .height(48.dp)
        .testTag("toggle_camera_btn")
    ) {
      Icon(Icons.Default.Videocam, contentDescription = "Alternar Câmera", tint = ArcaneCyan, modifier = Modifier.size(16.dp))
      Spacer(modifier = Modifier.width(4.dp))
      Text(text = cameraModeLabel, fontSize = 11.sp, color = Color.White)
    }

    Button(
      onClick = onOpenCodex,
      colors = ButtonDefaults.buttonColors(containerColor = RunicGold.copy(alpha = 0.9f)),
      shape = RoundedCornerShape(12.dp),
      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
      modifier = Modifier
        .height(48.dp)
        .testTag("open_codex_btn")
    ) {
      Icon(Icons.Default.AutoStories, contentDescription = "Códice de Histórias", tint = DeepAbyss, modifier = Modifier.size(16.dp))
      Spacer(modifier = Modifier.width(4.dp))
      Text(text = "Histórias ($loreCount)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DeepAbyss)
    }

    Button(
      onClick = onOpenGodotHub,
      colors = ButtonDefaults.buttonColors(containerColor = ArcaneBlue),
      shape = RoundedCornerShape(12.dp),
      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
      modifier = Modifier
        .height(48.dp)
        .testTag("open_godot_hub_btn")
    ) {
      Icon(Icons.Default.Hub, contentDescription = "Godot Hub", tint = Color.White, modifier = Modifier.size(16.dp))
      Spacer(modifier = Modifier.width(4.dp))
      Text(text = "Hub", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
  }
}

@Composable
private fun ExplorationMinimap(
  snapshot: GameHudSnapshot,
  onClick: () -> Unit
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(12.dp),
    color = DeepAbyss.copy(alpha = 0.85f),
    border = BorderStroke(1.5.dp, ArcaneCyan.copy(alpha = 0.55f)),
    modifier = Modifier
      .size(96.dp)
      .testTag("exploration_minimap")
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val scale = size.width / 82f // Mostra ~82m ao redor do jogador

        // Grade sutil
        drawLine(Color.White.copy(alpha = 0.08f), Offset(center.x, 0f), Offset(center.x, size.height))
        drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, center.y), Offset(size.width, center.y))

        for (m in snapshot.minimapMarkers) {
          val relX = (m.x - snapshot.playerX) * scale
          val relZ = (m.z - snapshot.playerZ) * scale
          val pos = Offset(center.x + relX, center.y + relZ)
          if (pos.x in 2f..(size.width - 2f) && pos.y in 2f..(size.height - 2f)) {
            val (color, radius) = when (m.type) {
              MinimapMarkerType.ENEMY -> Pair(CrimsonHealth, 3.2f)
              MinimapMarkerType.BOSS -> Pair(if (m.discoveredOrDefeated) Color.Gray else Color(0xFFFF6D00), 6.0f)
              MinimapMarkerType.LORE -> Pair(if (m.discoveredOrDefeated) ArcaneCyan.copy(alpha = 0.5f) else RunicGold, 3.8f)
              MinimapMarkerType.SANCTUARY -> Pair(Color(0xFF34D399), 4.0f)
              MinimapMarkerType.RELIC -> Pair(Color(0xFFFDE047), 4.2f)
              MinimapMarkerType.ALTAR -> Pair(ArcaneCyan, 4.5f)
            }
            drawCircle(color = color, radius = radius, center = pos)
          }
        }

        // Jogador no centro
        drawCircle(color = Color.White, radius = 4.6f, center = center)
        drawCircle(color = ArcaneCyan, radius = 3.0f, center = center)
      }

      Text(
        text = "N",
        fontSize = 8.sp,
        fontWeight = FontWeight.Bold,
        color = ArcaneCyan,
        modifier = Modifier
          .align(Alignment.TopCenter)
          .padding(top = 2.dp)
      )
    }
  }
}

@Composable
private fun VirtualTouchJoystick(
  onMoveInput: (Float, Float, Boolean) -> Unit,
  modifier: Modifier = Modifier
) {
  val baseRadius = 62f
  var knobOffset by remember { mutableStateOf(Offset.Zero) }

  Box(
    modifier = modifier
      .size(124.dp)
      .testTag("virtual_joystick")
      .clip(CircleShape)
      .background(DarkSurface.copy(alpha = 0.65f))
      .border(2.dp, ArcaneCyan.copy(alpha = 0.5f), CircleShape)
      .pointerInput(Unit) {
        detectDragGestures(
          onDragStart = { offset ->
            val center = Offset(baseRadius, baseRadius)
            val diff = offset - center
            val dist = diff.getDistance()
            val clamped = if (dist > baseRadius) diff * (baseRadius / dist) else diff
            knobOffset = clamped
            onMoveInput(clamped.x / baseRadius, -clamped.y / baseRadius, (dist / baseRadius) > 0.78f)
          },
          onDrag = { change, dragAmount ->
            change.consume()
            val next = knobOffset + dragAmount
            val dist = next.getDistance()
            val clamped = if (dist > baseRadius) next * (baseRadius / dist) else next
            knobOffset = clamped
            onMoveInput(clamped.x / baseRadius, -clamped.y / baseRadius, (dist / baseRadius) > 0.78f)
          },
          onDragEnd = {
            knobOffset = Offset.Zero
            onMoveInput(0f, 0f, false)
          },
          onDragCancel = {
            knobOffset = Offset.Zero
            onMoveInput(0f, 0f, false)
          }
        )
      },
    contentAlignment = Alignment.Center
  ) {
    Box(
      modifier = Modifier
        .size(8.dp)
        .clip(CircleShape)
        .background(ArcaneCyan.copy(alpha = 0.35f))
    )
    Box(
      modifier = Modifier
        .offset { IntOffset(knobOffset.x.toInt(), knobOffset.y.toInt()) }
        .size(52.dp)
        .clip(CircleShape)
        .background(Brush.radialGradient(listOf(ArcaneCyan, ArcaneBlue)))
        .border(1.5.dp, Color.White.copy(alpha = 0.8f), CircleShape)
    )
  }
}

@Composable
private fun ActionButtonsCluster(
  canCastMagic: Boolean,
  magicCooldownLeft: Float,
  magicCooldownTotal: Float,
  onAttack: () -> Unit,
  onDodge: () -> Unit,
  onJump: () -> Unit,
  onMagic: () -> Unit,
  modifier: Modifier = Modifier
) {
  Box(modifier = modifier.size(182.dp)) {
    ActionButton(
      label = "PULO",
      icon = Icons.Default.North,
      sizeDp = 54,
      bgColor = DarkSurfaceElevated,
      accentColor = RunicGold,
      onClick = onJump,
      modifier = Modifier
        .align(Alignment.TopEnd)
        .testTag("jump_button")
    )

    ActionButton(
      label = "ESQUIVA",
      icon = Icons.Default.Security,
      sizeDp = 54,
      bgColor = DarkSurfaceElevated,
      accentColor = ArcaneCyan,
      onClick = onDodge,
      modifier = Modifier
        .align(Alignment.TopStart)
        .testTag("dodge_button")
    )

    Box(
      modifier = Modifier
        .align(Alignment.BottomStart)
        .size(66.dp)
    ) {
      ActionButton(
        label = "MAGIA",
        icon = Icons.Default.AutoAwesome,
        sizeDp = 66,
        bgColor = if (canCastMagic) ArcaneBlue else DarkSurface,
        accentColor = if (canCastMagic) Color.White else Color.Gray,
        onClick = { if (canCastMagic) onMagic() },
        modifier = Modifier.testTag("magic_ability_button")
      )

      if (magicCooldownLeft > 0f) {
        CircularProgressIndicator(
          progress = { (magicCooldownLeft / magicCooldownTotal).coerceIn(0f, 1f) },
          modifier = Modifier.fillMaxSize(),
          color = ArcaneCyan,
          strokeWidth = 3.dp
        )
        Text(
          text = String.format("%.1fs", magicCooldownLeft),
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          color = Color.White,
          modifier = Modifier.align(Alignment.Center)
        )
      }
    }

    ActionButton(
      label = "ATAQUE",
      icon = Icons.Default.FlashOn,
      sizeDp = 74,
      bgColor = CrimsonHealth,
      accentColor = Color.White,
      onClick = onAttack,
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .testTag("attack_button")
    )
  }
}

@Composable
private fun ActionButton(
  label: String,
  icon: ImageVector,
  sizeDp: Int,
  bgColor: Color,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  var isPressed by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(if (isPressed) 0.88f else 1f, label = "button_scale")

  Surface(
    onClick = {
      isPressed = true
      onClick()
      isPressed = false
    },
    modifier = modifier
      .size(sizeDp.dp)
      .scale(scale),
    shape = CircleShape,
    color = bgColor,
    border = BorderStroke(2.dp, accentColor.copy(alpha = 0.8f)),
    shadowElevation = 6.dp
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = accentColor,
        modifier = Modifier.size((sizeDp * 0.4f).dp)
      )
      Text(
        text = label,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        color = accentColor
      )
    }
  }
}

@Composable
private fun DefeatOverlayCard(
  chapterTitle: String,
  onRespawn: () -> Unit,
  onRestartCampaign: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = DeepAbyss.copy(alpha = 0.95f),
    border = BorderStroke(2.dp, CrimsonHealth),
    modifier = Modifier
      .widthIn(max = 420.dp)
      .padding(16.dp)
      .testTag("defeat_overlay")
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(
        text = "O DESPERTO CAIU",
        fontWeight = FontWeight.ExtraBold,
        fontSize = 20.sp,
        color = CrimsonHealth
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "A luz de Aurora recua em $chapterTitle, mas sua lâmina ainda pode despertar.",
        fontSize = 13.sp,
        color = Color.LightGray,
        textAlign = TextAlign.Center
      )
      Spacer(modifier = Modifier.height(16.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
          onClick = onRespawn,
          colors = ButtonDefaults.buttonColors(containerColor = ArcaneBlue),
          modifier = Modifier.height(48.dp)
        ) {
          Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Renascer no Capítulo", color = Color.White)
        }
        FilledTonalButton(
          onClick = onRestartCampaign,
          modifier = Modifier.height(48.dp)
        ) {
          Text("Nova Run", color = Color.White)
        }
      }
    }
  }
}

@Composable
private fun CampaignVictoryCard(
  snapshot: GameHudSnapshot,
  onOpenCodex: () -> Unit,
  onRestartCampaign: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = DeepAbyss.copy(alpha = 0.95f),
    border = BorderStroke(2.dp, RunicGold),
    modifier = Modifier
      .widthIn(max = 440.dp)
      .padding(16.dp)
      .testTag("victory_overlay")
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = RunicGold, modifier = Modifier.size(36.dp))
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = "O CORAÇÃO DE AURORA DESPERTOU!",
        fontWeight = FontWeight.ExtraBold,
        fontSize = 18.sp,
        color = Color.White,
        textAlign = TextAlign.Center
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "Ignisur, Vorghan e Val'Keth foram libertados. Inimigos abatidos: ${snapshot.stats.enemiesDefeated} • Crônicas: ${snapshot.discoveredLoreIds.size}/${AuroraLoreCatalog.loreEntries.size} • Relíquias: ${snapshot.stats.relicsCollected}/${snapshot.stats.totalRelics}.",
        fontSize = 12.sp,
        color = Color.LightGray,
        textAlign = TextAlign.Center
      )
      Spacer(modifier = Modifier.height(14.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
          onClick = onOpenCodex,
          colors = ButtonDefaults.buttonColors(containerColor = RunicGold),
          modifier = Modifier.height(48.dp)
        ) {
          Text("Ler Códice Completo", color = DeepAbyss, fontWeight = FontWeight.Bold)
        }
        FilledTonalButton(
          onClick = onRestartCampaign,
          modifier = Modifier.height(48.dp)
        ) {
          Text("Jogar Novamente", color = Color.White)
        }
      }
    }
  }
}
