package com.example

import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.game.audio.SoundManager
import com.example.game.engine.Game3DRenderer
import com.example.game.engine.GameSurfaceView
import com.example.game.model.GameHudSnapshot
import com.example.game.ui.GameHud
import com.example.game.ui.GodotHubDialog
import com.example.game.ui.LoreCodexDialog
import com.example.ui.theme.MyApplicationTheme

/**
 * Atividade principal de Projeto Aurora.
 * Integra o motor 3D expandido (4 Capítulos, Exploração, Inimigos, 3 Chefões e Histórias)
 * com a interface mobile e o Códice de Histórias.
 */
class MainActivity : ComponentActivity() {

  private lateinit var soundManager: SoundManager
  private lateinit var gameRenderer: Game3DRenderer
  private var surfaceView: GameSurfaceView? = null

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    hideSystemUI()

    soundManager = SoundManager(this)
    gameRenderer = Game3DRenderer(this, soundManager)

    setContent {
      MyApplicationTheme {
        Box(modifier = Modifier.fillMaxSize()) {
          GameScreen(
            renderer = gameRenderer,
            onSurfaceCreated = { sv -> surfaceView = sv }
          )
        }
      }
    }
  }

  private fun hideSystemUI() {
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      window.insetsController?.let { controller ->
        controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
        controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
      }
    } else {
      @Suppress("DEPRECATION")
      window.decorView.systemUiVisibility = (
        View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
          or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
          or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
          or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
          or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
          or View.SYSTEM_UI_FLAG_FULLSCREEN
      )
    }
  }

  override fun onResume() {
    super.onResume()
    surfaceView?.onResume()
  }

  override fun onPause() {
    super.onPause()
    surfaceView?.onPause()
  }
}

@Composable
fun GameScreen(
  renderer: Game3DRenderer,
  onSurfaceCreated: (GameSurfaceView) -> Unit
) {
  var hudSnapshot by remember { mutableStateOf(GameHudSnapshot()) }
  var currentCameraMode by remember { mutableStateOf(Game3DRenderer.CameraMode.ISOMETRIC) }
  var showGodotHub by remember { mutableStateOf(false) }
  var showLoreCodex by remember { mutableStateOf(false) }
  androidx.compose.runtime.SideEffect { renderer.readingMenu = showLoreCodex || showGodotHub }

  DisposableEffect(renderer) {
    renderer.onHudSnapshot = { snapshot -> hudSnapshot = snapshot }
    onDispose {
      renderer.onHudSnapshot = null
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    AndroidView(
      factory = { ctx ->
        GameSurfaceView(ctx, renderer).also { sv ->
          onSurfaceCreated(sv)
        }
      },
      modifier = Modifier.fillMaxSize()
    )

    GameHud(
      snapshot = hudSnapshot,
      cameraModeLabel = currentCameraMode.label,
      onMoveInput = { x, z, run ->
        renderer.inputMoveX = x
        renderer.inputMoveZ = z
        renderer.inputIsRunning = run
      },
      onAttack = { renderer.executeAttack() },
      onDodge = { renderer.executeDodge() },
      onJump = { renderer.executeJump() },
      onMagic = { renderer.executeMagicAbility() },
      onToggleCamera = {
        currentCameraMode = when (currentCameraMode) {
          Game3DRenderer.CameraMode.ISOMETRIC -> Game3DRenderer.CameraMode.OVER_THE_SHOULDER
          Game3DRenderer.CameraMode.OVER_THE_SHOULDER -> Game3DRenderer.CameraMode.CINEMATIC
          Game3DRenderer.CameraMode.CINEMATIC -> Game3DRenderer.CameraMode.ISOMETRIC
        }
        renderer.cameraMode = currentCameraMode
      },
      onOpenCodex = { showLoreCodex = true },
      onOpenGodotHub = { showGodotHub = true },
      onRespawn = { renderer.respawnAtCurrentChapter() },
      onRestartCampaign = { renderer.restartCampaign() }
    )

    if (showLoreCodex) {
      LoreCodexDialog(
        snapshot = hudSnapshot,
        onTeleportChapter = { chapter -> renderer.teleportToChapter(chapter) },
        onDismiss = { showLoreCodex = false }
      )
    }

    if (showGodotHub) {
      GodotHubDialog(onDismiss = { showGodotHub = false })
    }
  }
}
