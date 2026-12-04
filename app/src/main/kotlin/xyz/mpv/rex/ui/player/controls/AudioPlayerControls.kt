package xyz.mpv.rex.ui.player.controls
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.unit.Dp
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.platform.LocalDensity
import xyz.mpv.rex.preferences.GesturePreferences
import xyz.mpv.rex.ui.player.SwipeDownSensitivity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.DisposableEffect
import android.content.res.Configuration
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOn
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.ShuffleOn
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import android.widget.Toast
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import xyz.mpv.rex.preferences.MusicVisualizerStyle
import xyz.mpv.rex.utils.media.AudioAmplitudeTracker
import xyz.mpv.rex.utils.media.AudioAnalyzer
import xyz.mpv.rex.utils.media.BandState
import xyz.mpv.rex.utils.media.SPECTRUM_BINS
import xyz.mpv.rex.utils.media.SPECTROGRAM_COLS
import xyz.mpv.rex.utils.media.rememberBandState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalViewConfiguration
import kotlinx.coroutines.coroutineScope
import androidx.compose.material.icons.filled.Audiotrack
import xyz.mpv.rex.preferences.PlayerButton
import xyz.mpv.rex.R
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.core.content.FileProvider
import java.io.File
import android.net.Uri
import `is`.xyz.mpv.MPVLib
import xyz.mpv.rex.ui.player.controls.components.VolumeSlider
import xyz.mpv.rex.ui.player.controls.components.BrightnessSlider
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import org.koin.compose.koinInject
import xyz.mpv.rex.preferences.AudioPreferences
import xyz.mpv.rex.preferences.AppearancePreferences
import xyz.mpv.rex.preferences.PlayerPreferences
import xyz.mpv.rex.preferences.preference.collectAsState
import xyz.mpv.rex.preferences.preference.deleteAndGet
import xyz.mpv.rex.preferences.preference.minusAssign
import xyz.mpv.rex.preferences.preference.plusAssign
import xyz.mpv.rex.ui.player.Decoder
import xyz.mpv.rex.ui.player.EqualizerPreset
import xyz.mpv.rex.ui.player.EqualizerState
import xyz.mpv.rex.ui.player.Panels
import xyz.mpv.rex.ui.player.PlayerActivity
import xyz.mpv.rex.ui.player.PlayerViewModel
import xyz.mpv.rex.ui.player.RepeatMode
import xyz.mpv.rex.ui.player.ResumePlaybackOverlay
import xyz.mpv.rex.ui.player.Sheets
import xyz.mpv.rex.ui.player.controls.components.SeekbarWithTimers
import xyz.mpv.rex.ui.player.controls.components.sheets.PlaylistItem
import xyz.mpv.rex.ui.player.controls.components.sheets.toFixed
import xyz.mpv.rex.domain.media.model.Video
import xyz.mpv.rex.ui.browser.dialogs.AddToPlaylistDialog
import xyz.mpv.rex.ui.theme.spacing
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Now Playing screen for audio-only media.
 *
 * UI matches the existing audio player layout:
 *  ┌─────────────────────────────────┐
 *  │  ‹  │  Now Playing  │  ⓘ        │
 *  │                                 │
 *  │   [Cover art / wireframe sphere]│
 *  │                                 │
 *  │  Title                          │
 *  │  Artist                         │
 *  │  Track N/M  · ⏱1.00x · A·B  ≡+ │
 *  │  ───── seekbar ──────────────── │
 *  │  |◄   ◄◄   ▶   ▶▶   ►|         │
 *  │  [  EQ  shuf  rpt  spd  ⏱  ≡ ] │
 *  └─────────────────────────────────┘
 */
@OptIn(
  ExperimentalAnimationGraphicsApi::class,
  ExperimentalMaterial3Api::class,
  ExperimentalMaterial3ExpressiveApi::class,
  ExperimentalFoundationApi::class,
)
@Composable
fun AudioPlayerControls(
  viewModel: PlayerViewModel,
  onBackPress: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val activity = LocalActivity.current as PlayerActivity
  val spacing = MaterialTheme.spacing
  val coroutineScope = rememberCoroutineScope()
  val haptic = LocalHapticFeedback.current

  // ── Playback state ───────────────────────────────────────────────────────
  val paused       by MPVLib.propBoolean["pause"].collectAsState()
  val mpvVolume    by MPVLib.propInt["volume"].collectAsState()
  val mpvMute      by MPVLib.propBoolean["mute"].collectAsState()
  val isSilent     = (mpvVolume ?: 100) <= 0 || mpvMute == true
  val duration     by MPVLib.propInt["duration"].collectAsState()
  val precisePosition by viewModel.precisePosition.collectAsState()
  val preciseDuration by viewModel.preciseDuration.collectAsState()

  // ── Metadata ─────────────────────────────────────────────────────────────
  val currentPath     by MPVLib.propString["path"].collectAsState()
  val rawArtist       by MPVLib.propString["metadata/by-key/artist"].collectAsState()
  val rawAlbumArtist  by MPVLib.propString["metadata/by-key/album_artist"].collectAsState()
  val mediaTitle = activity.getTitleForControls()
  
  var activeArtist by remember { mutableStateOf<String?>(null) }
  
  LaunchedEffect(currentPath, rawArtist, rawAlbumArtist) {
    val directArtist = runCatching { MPVLib.getPropertyString("metadata/by-key/artist") }.getOrNull()
    val directAlbumArtist = runCatching { MPVLib.getPropertyString("metadata/by-key/album_artist") }.getOrNull()
    
    activeArtist = directArtist?.takeIf { it.isNotBlank() }
      ?: directAlbumArtist?.takeIf { it.isNotBlank() }
  }
  
  val artist = activeArtist ?: "Unknown Artist"
  val artwork by viewModel.currentThumbnail.collectAsState()
  val currentArtwork = artwork
  val artworkResolved = true // extracted eagerly in VM/Activity

  // ── Playlist ─────────────────────────────────────────────────────────────
  val hasPlaylist  = viewModel.hasPlaylistSupport()
  val hasNext      = hasPlaylist && viewModel.hasNext()
  val hasPrevious  = hasPlaylist && viewModel.hasPrevious()
  val playlistInfo = if (hasPlaylist) viewModel.getPlaylistInfo() else null

  // ── Preferences ──────────────────────────────────────────────────────────
  val playerPrefs      = koinInject<PlayerPreferences>()
  val audioPrefs       = koinInject<AudioPreferences>()
  val appearancePrefs  = koinInject<AppearancePreferences>()
  val seekbarStyle     by appearancePrefs.seekbarStyle.collectAsState()
  val hideButtonsBackground by appearancePrefs.hidePlayerButtonsBackground.collectAsState()
  val enableGlass      by appearancePrefs.enableGlassPlayerControls.collectAsState()
  val enableBounceAnimation by appearancePrefs.enableBounceAnimation.collectAsState()
  val whiteSeekBar     by playerPrefs.whiteSeekBar.collectAsState()
  val invertDuration   by playerPrefs.invertDuration.collectAsState()

  val buttonContainerColor = if (hideButtonsBackground) Color.Transparent
                             else if (enableGlass) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                             else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)

  val visualizerStyle  by audioPrefs.musicPlaceholderVisualizer.collectAsState()
  val audioReactive    by audioPrefs.audioReactiveVisualizer.collectAsState()
  val context = LocalContext.current
  var hasMicPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    )
  }
  // If the user already has mic permission granted but the reactive visualizer preference hasn't
  // been explicitly set yet, turn it on by default. If the user denies or revokes mic permission,
  // ensure reactive mode stays off.
  LaunchedEffect(hasMicPermission) {
    if (hasMicPermission && !audioPrefs.audioReactiveVisualizer.isSet()) {
      audioPrefs.audioReactiveVisualizer.set(true)
    } else if (!hasMicPermission && audioReactive) {
      audioPrefs.audioReactiveVisualizer.set(false)
    }
  }

  // Re-check on resume so granting or revoking permission from system settings takes effect
  // without leaving the screen.
  DisposableEffect(activity) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        val granted =
          ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        hasMicPermission = granted
        if (granted && !audioPrefs.audioReactiveVisualizer.isSet()) {
          audioPrefs.audioReactiveVisualizer.set(true)
        } else if (!granted && audioReactive) {
          audioPrefs.audioReactiveVisualizer.set(false)
        }
      }
    }
    activity.lifecycle.addObserver(observer)
    onDispose { activity.lifecycle.removeObserver(observer) }
  }

  // Single frame-clock loop that turns raw analysis into bass / mid / treble / beat / spectrum.
  val bandState = rememberBandState(paused = paused == true, silent = isSilent)

  // Audio source selection. Preferred: Visualizer on the output mix (real FFT of the playing
  // audio, low latency, no room noise). Fallback: microphone amplitude. If neither is
  // available the visualizers fall back to their synthetic idle animation.
  LaunchedEffect(paused, audioReactive, hasMicPermission, isSilent) {
    if (paused == true || !audioReactive || !hasMicPermission || isSilent) {
      AudioAnalyzer.stopAll()
      return@LaunchedEffect
    }
    var trackerJob: Job? = null
    try {
      var useMic = !AudioAnalyzer.startVisualizer()
      if (!useMic) {
        // Some devices/OS versions accept the Visualizer but deliver only silence.
        delay(1200L)
        if (!AudioAnalyzer.visualizerSignalSeen) {
          AudioAnalyzer.stopVisualizer()
          useMic = true
        }
      }
      if (useMic) {
        AudioAnalyzer.setMicActive()
        trackerJob = launch { AudioAmplitudeTracker.startListening() }
      }
      awaitCancellation()
    } finally {
      trackerJob?.cancel()
      AudioAnalyzer.stopAll()
    }
  }

  // ── Visualizer Toggle State ───────────────────────────────────────────────
  var showVisualizerOverArt by remember { mutableStateOf(false) }
  val displayVisualizer = showVisualizerOverArt

  // ── Cover Art Animation ──────────────────────────────────────────────────
  val isPaused = paused == true
  val artScale by animateFloatAsState(
    targetValue = if (isPaused) 0.94f else 1.0f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioNoBouncy,
      stiffness = Spring.StiffnessMediumLow,
    ),
    label = "artScale",
  )

  val configuration = LocalConfiguration.current
  val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
  val isPortrait = configuration.orientation == Configuration.ORIENTATION_PORTRAIT

  // Mirrored EQ Bars (and Spectrogram Scroll) require a rectangular container.
  val isRectangularVisualizer = displayVisualizer && (
    visualizerStyle == MusicVisualizerStyle.MIRRORED_EQ_BARS ||
    visualizerStyle == MusicVisualizerStyle.SPECTROGRAM_SCROLL
  )

  // Rounded squircle (22dp paused, 28dp playing) for album artwork and rectangular visualizers;
  // circular shape for radial visualizers / vinyl disc placeholder.
  val artCornerRadius by animateDpAsState(
    targetValue = if (isPaused) 22.dp else 28.dp,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioNoBouncy,
      stiffness = Spring.StiffnessMediumLow,
    ),
    label = "artCornerRadius",
  )

  val isCircularContainer = (displayVisualizer && !isRectangularVisualizer) || (currentArtwork == null)
  val coverShape = if (isCircularContainer) CircleShape else RoundedCornerShape(artCornerRadius)
  val isStandbyMode by viewModel.isAudioStandbyMode.collectAsState()
  val artElevation by animateDpAsState(
    targetValue = if (isPaused) 6.dp else 14.dp,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioNoBouncy,
      stiffness = Spring.StiffnessMediumLow,
    ),
    label = "artElevation",
  )

  // Vinyl disc rotation — continuously spins while playing, freezes in place when paused
  val vinylRotation = remember { Animatable(0f) }
  LaunchedEffect(isPaused) {
    if (!isPaused) {
      while (isActive) {
        val currentAngle = vinylRotation.value
        vinylRotation.animateTo(
          targetValue = currentAngle + 360f,
          animationSpec = tween(durationMillis = 8000, easing = LinearEasing),
        )
        vinylRotation.snapTo(vinylRotation.value % 360f)
      }
    }
  }

  // ── Play/Pause Button Animation ──────────────────────────────────────────
  val playToPauseIcon = AnimatedImageVector.animatedVectorResource(R.drawable.anim_play_to_pause)
  val playButtonInteractionSource = remember { MutableInteractionSource() }
  val isPlayButtonPressed by playButtonInteractionSource.collectIsPressedAsState()
  val playButtonScale by animateFloatAsState(
    targetValue = if (isPlayButtonPressed && enableBounceAnimation) 0.90f else 1.0f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMediumLow,
    ),
    label = "playButtonScale",
  )

  // ── Sheet / panel state ──────────────────────────────────────────────────
  val sheetShown by viewModel.sheetShown.collectAsState()
  val panelShown by viewModel.panelShown.collectAsState()
  val noSheetOpen = sheetShown == Sheets.None && panelShown == Panels.None

  val onOpenSheet: (Sheets) -> Unit = { viewModel.sheetShown.value = it }
  val onOpenPanel: (Panels) -> Unit = { viewModel.panelShown.value = it }

  var showAddToPlaylistDialog by remember { mutableStateOf(false) }

  val gesturePreferences = koinInject<GesturePreferences>()
  val swipeDownEnabled by gesturePreferences.swipeDownToDismissAudio.collectAsState()
  val swipeDownSensitivity by gesturePreferences.swipeDownDismissSensitivity.collectAsState()

  val density = LocalDensity.current
  val thresholdPx = with(density) { swipeDownSensitivity.thresholdDp.dp.toPx() }

  val dismissOffsetY = remember { Animatable(0f) }
  var isDismissing by remember { mutableStateOf(false) }

  // Guarantee that dismissOffsetY is reset whenever the controls are composed or re-entered
  LaunchedEffect(Unit) {
    dismissOffsetY.snapTo(0f)
    isDismissing = false
  }

  val performDismiss: () -> Unit = {
    if (!isDismissing) {
      isDismissing = true
      coroutineScope.launch {
        dismissOffsetY.snapTo(0f)
        onBackPress()
        kotlinx.coroutines.delay(300)
        isDismissing = false
      }
    }
  }

  BackHandler(enabled = noSheetOpen && !isDismissing) {
    performDismiss()
  }

  val artworkGestureModifier = if (noSheetOpen && swipeDownEnabled) {
    Modifier.pointerInput(noSheetOpen, swipeDownEnabled, thresholdPx) {
      awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var isDragStarted = false
        var totalDragY = 0f
        val touchSlop = viewConfiguration.touchSlop
        var lastDragDelta = 0f

        val longPressJob = coroutineScope.launch {
          kotlinx.coroutines.delay(viewConfiguration.longPressTimeoutMillis)
          if (!isDragStarted) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            showVisualizerOverArt = !showVisualizerOverArt
          }
        }

        try {
          do {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break

            if (change.pressed) {
              val dy = change.position.y - down.position.y
              val dx = change.position.x - down.position.x

              if (!isDragStarted) {
                if (dy > touchSlop && dy > kotlin.math.abs(dx)) {
                  isDragStarted = true
                  longPressJob.cancel()
                  change.consume()
                }
              }

              if (isDragStarted) {
                change.consume()
                val deltaY = change.position.y - change.previousPosition.y
                lastDragDelta = deltaY
                totalDragY = (totalDragY + deltaY).coerceAtLeast(0f)
                coroutineScope.launch {
                  dismissOffsetY.snapTo(totalDragY)
                }
              }
            } else {
              longPressJob.cancel()
              if (isDragStarted) {
                change.consume()
                val isFling = lastDragDelta > 8f && totalDragY > 20f
                if (totalDragY >= thresholdPx || isFling) {
                  performDismiss()
                } else {
                  coroutineScope.launch {
                    dismissOffsetY.animateTo(
                      targetValue = 0f,
                      animationSpec = spring(
                        stiffness = Spring.StiffnessMediumLow,
                        dampingRatio = Spring.DampingRatioLowBouncy,
                      ),
                    )
                  }
                }
              }
              break
            }
          } while (true)
        } finally {
          longPressJob.cancel()
          if (isDragStarted && totalDragY < thresholdPx && !isDismissing) {
            coroutineScope.launch {
              dismissOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                  stiffness = Spring.StiffnessMediumLow,
                  dampingRatio = Spring.DampingRatioLowBouncy,
                ),
              )
            }
          }
        }
      }
    }
  } else {
    Modifier.combinedClickable(
      onClick = {},
      onLongClick = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        showVisualizerOverArt = !showVisualizerOverArt
      },
    )
  }

  val generalSwipeDownModifier = if (noSheetOpen && swipeDownEnabled) {
    Modifier.pointerInput(noSheetOpen, swipeDownEnabled, thresholdPx) {
      awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var isDragStarted = false
        var totalDragY = 0f
        val touchSlop = viewConfiguration.touchSlop
        var lastDragDelta = 0f

        do {
          val event = awaitPointerEvent()
          val change = event.changes.firstOrNull { it.id == down.id } ?: break

          if (change.pressed) {
            val dy = change.position.y - down.position.y
            val dx = change.position.x - down.position.x

            if (!isDragStarted) {
              if (dy > touchSlop && dy > kotlin.math.abs(dx)) {
                isDragStarted = true
                change.consume()
              }
            }

            if (isDragStarted) {
              change.consume()
              val deltaY = change.position.y - change.previousPosition.y
              lastDragDelta = deltaY
              totalDragY = (totalDragY + deltaY).coerceAtLeast(0f)
              coroutineScope.launch {
                dismissOffsetY.snapTo(totalDragY)
              }
            }
          } else {
            if (isDragStarted) {
              change.consume()
              val isFling = lastDragDelta > 8f && totalDragY > 20f
              if (totalDragY >= thresholdPx || isFling) {
                performDismiss()
              } else {
                coroutineScope.launch {
                  dismissOffsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                      stiffness = Spring.StiffnessMediumLow,
                      dampingRatio = Spring.DampingRatioLowBouncy,
                    ),
                  )
                }
              }
            }
            break
          }
        } while (true)
      }
    }
  } else {
    Modifier
  }

  // Show the system status bar and navigation bar while the audio player is visible,
  // and restore the video-player fullscreen state when it is disposed.
  val view = LocalView.current
  val backgroundColor = MaterialTheme.colorScheme.background
  val isLight = backgroundColor.luminance() > 0.5f

  DisposableEffect(view, activity, isLight) {
    val window = activity.window
    if (window != null) {
      // Drop FLAG_LAYOUT_NO_LIMITS so the system can push insets into our layout when the
      // notification shade is pulled down (status bar expanding moves the UI downward).
      // Keep edge-to-edge (setDecorFitsSystemWindows = false) so our own padding modifiers
      // still control the insets; only remove the flag that pins the window at no-limit size.
      window.clearFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
      val controller = WindowCompat.getInsetsController(window, view)
      controller.show(WindowInsetsCompat.Type.systemBars())
      // BEHAVIOR_DEFAULT: status bar responds normally to swipe gestures and the
      // notification shade expands on pull, reflowing the layout via statusBarsPadding().
      controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
      controller.isAppearanceLightStatusBars = isLight
      controller.isAppearanceLightNavigationBars = isLight
    }
    onDispose {
      // Restore fullscreen / hide bars when switching back to video player
      if (window != null) {
        // Re-add FLAG_LAYOUT_NO_LIMITS for the video player's immersive mode
        window.setFlags(
          WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
          WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        )
        val controller = WindowCompat.getInsetsController(window, view)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
          WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
      }
    }
  }

  LaunchedEffect(hasPlaylist) {
    if (hasPlaylist) viewModel.refreshPlaylistItems()
  }

  // Keep playlist fresh whenever the sheet is open
  LaunchedEffect(sheetShown) {
    if (sheetShown == Sheets.Playlist) viewModel.refreshPlaylistItems()
  }

  // ── Root ─────────────────────────────────────────────────────────────────
  CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
    Box(
      modifier = modifier
        .fillMaxSize()
        .background(if (isStandbyMode) Color.Black else MaterialTheme.colorScheme.background)
        .then(
          if (isStandbyMode) {
            Modifier.clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ) {
              viewModel.isAudioStandbyMode.value = false
            }
          } else {
            Modifier
          }
        ),
    ) {

    // Blurred album-art backdrop (only when artwork exists and not in standby mode)
    if (!isStandbyMode && currentArtwork != null && !currentArtwork.isRecycled) {
      Image(
        bitmap = remember(currentArtwork) { currentArtwork.asImageBitmap() },
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().blur(60.dp),
      )
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background.copy(alpha = 0.72f)),
      )
    } else if (!isStandbyMode) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.radialGradient(
              colors = listOf(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.04f),
                Color.Transparent,
              ),
              center = Offset(Float.POSITIVE_INFINITY, 0f),
            )
          ),
      )
    }

    if (isLandscape) {
      Row(
        modifier = Modifier
          .fillMaxSize()
          .graphicsLayer {
            val pullProgress = (dismissOffsetY.value / 800f).coerceIn(0f, 1f)
            translationY = (dismissOffsetY.value * 0.35f).coerceIn(0f, 60.dp.toPx())
            scaleX = 1f - (pullProgress * 0.04f)
            scaleY = 1f - (pullProgress * 0.04f)
          }
          .statusBarsPadding()
          .navigationBarsPadding()
          .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        // ── Left Side: Album Art / Visualizer ──
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
          contentAlignment = Alignment.Center
        ) {
          Box(
            modifier = Modifier
              .fillMaxHeight(0.88f)
              .aspectRatio(1f)
              .graphicsLayer {
                scaleX = artScale
                scaleY = artScale
                rotationZ = if (isCircularContainer && !displayVisualizer) vinylRotation.value else 0f
                this.shadowElevation = if (isStandbyMode) 0f else artElevation.toPx()
                this.shape = coverShape
                this.clip = true
              }
              .clip(coverShape),
          ) {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .then(if (!isStandbyMode) artworkGestureModifier else Modifier),
            ) {
              if (displayVisualizer) {
                if (artworkResolved) {
                  AnimatedMusicBlob(
                    paused = paused == true,
                    style = visualizerStyle,
                    bands = bandState,
                    modifier = Modifier.fillMaxSize(),
                  )
                }
              } else {
                AudioCoverArt(currentArtwork)
              }
            }
          }
        }

        Spacer(modifier = Modifier.width(24.dp))

        // ── Right Side: Controls ──
        Column(
          modifier = Modifier
            .weight(1.25f)
            .fillMaxHeight()
            .padding(vertical = 4.dp),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          // Top bar: AudioTopBar
          AnimatedVisibility(
            visible = !isStandbyMode,
            enter = fadeIn(),
            exit = fadeOut(),
          ) {
            AudioTopBar(
              onDismiss = performDismiss,
              onShowProperties = { viewModel.showAudioProperties.value = true },
              buttonContainerColor = buttonContainerColor,
              modifier = generalSwipeDownModifier,
            )
          }

          // Title & artist + Share & Add to Playlist row
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
              Text(
                text = mediaTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (isStandbyMode) Color.White else MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                if (!artist.isNullOrBlank()) {
                  Text(
                    text = artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isStandbyMode) Color.White.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                  )
                }
                if (hasPlaylist && playlistInfo != null) {
                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier
                      .clip(RoundedCornerShape(10.dp))
                      .clickable { onOpenSheet(Sheets.Playlist) },
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                        contentDescription = "Queue",
                        modifier = Modifier.size(13.dp),
                        tint = MaterialTheme.colorScheme.primary,
                      )
                      Text(
                        text = "Track $playlistInfo",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                    }
                  }
                }
              }
            }

            AnimatedVisibility(
              visible = !isStandbyMode,
              enter = fadeIn(),
              exit = fadeOut(),
            ) {
              // Add to playlist button
              Surface(
                shape = CircleShape,
                color = buttonContainerColor,
                modifier = Modifier
                  .size(38.dp)
                  .clip(CircleShape)
                  .clickable { showAddToPlaylistDialog = true },
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Outlined.PlaylistAdd,
                    contentDescription = "Add to playlist",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }
          }

          // Seekbar
          SeekbarWithTimers(
            position            = { precisePosition },
            duration            = if (preciseDuration > 0) preciseDuration else (duration ?: 0).toFloat(),
            onValueChange       = { viewModel.seekTo(it.toInt()) },
            onValueChangeFinished = {},
            timersInverted      = Pair(false, invertDuration),
            positionTimerOnClick = {},
            durationTimerOnCLick = { playerPrefs.invertDuration.set(!invertDuration) },
            chapters            = persistentListOf(),
            paused              = paused == true,
            seekbarStyle        = seekbarStyle,
            timerColor          = if (whiteSeekBar || isStandbyMode) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
            timersBelow         = true,
            modifier            = Modifier.fillMaxWidth(),
          )

          // Transport: |<<  <<  Play/Pause pill  >>  >>|
          AnimatedVisibility(
            visible = !isStandbyMode,
            enter = fadeIn(),
            exit = fadeOut(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              // Merged Previous track (tap) / Rewind 5s (hold)
              AudioTrackSeekButton(
                painter = painterResource(R.drawable.ic_skip_previous_fast),
                contentDescription = "Previous track (tap), Rewind 5s (hold)",
                onClick = { if (hasPrevious) viewModel.playPrevious() else viewModel.seekTo(0) },
                onHoldSeek = { viewModel.seekBy(-5) },
                enabled = true,
                containerColor = buttonContainerColor,
                contentColor = MaterialTheme.colorScheme.onBackground,
                buttonSize = 52.dp,
                iconSize = 26.dp,
              )

              Surface(
                onClick = { viewModel.pauseUnpause() },
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                  .weight(1f)
                  .height(52.dp)
                  .graphicsLayer {
                    scaleX = playButtonScale
                    scaleY = playButtonScale
                  },
                interactionSource = playButtonInteractionSource,
                shadowElevation = 2.dp,
              ) {
                Row(
                  modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                ) {
                  Image(
                    painter = rememberAnimatedVectorPainter(playToPauseIcon, atEnd = paused == false),
                    contentDescription = if (paused == true) "Play" else "Pause",
                    modifier = Modifier.size(24.dp),
                    colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onPrimary),
                  )
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = if (paused == true) "Play" else "Pause",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxLines = 1,
                  )
                }
              }

              // Merged Next track (tap) / Fast Forward 5s (hold)
              AudioTrackSeekButton(
                painter = painterResource(R.drawable.ic_skip_next_fast),
                contentDescription = "Next track (tap), Forward 5s (hold)",
                onClick = { if (hasNext) viewModel.playNext() },
                onHoldSeek = { viewModel.seekBy(5) },
                enabled = true,
                containerColor = buttonContainerColor,
                contentColor = MaterialTheme.colorScheme.onBackground,
                buttonSize = 52.dp,
                iconSize = 26.dp,
              )
            }
          }

          if (isStandbyMode) {
            Box(
              modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "Tap anywhere to exit standby",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.4f),
              )
            }
          } else {
            AudioBottomBar(
              viewModel = viewModel,
              onOpenSheet = onOpenSheet,
              buttonContainerColor = buttonContainerColor,
            )
          }
        }
      }
    } else {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .graphicsLayer {
            val pullProgress = (dismissOffsetY.value / 800f).coerceIn(0f, 1f)
            translationY = (dismissOffsetY.value * 0.35f).coerceIn(0f, 60.dp.toPx())
            scaleX = 1f - (pullProgress * 0.04f)
            scaleY = 1f - (pullProgress * 0.04f)
          }
          .windowInsetsPadding(
            if (isPortrait) WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
            else WindowInsets.statusBars
          )
          .navigationBarsPadding()
          .padding(horizontal = spacing.medium, vertical = spacing.small),
      ) {

        // ── Top Bar ──
        AnimatedVisibility(
          visible = !isStandbyMode,
          enter = fadeIn(),
          exit = fadeOut(),
        ) {
          AudioTopBar(
            onDismiss = performDismiss,
            onShowProperties = { viewModel.showAudioProperties.value = true },
            buttonContainerColor = buttonContainerColor,
            modifier = generalSwipeDownModifier,
          )
        }

        Spacer(
          modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .then(if (!isStandbyMode) generalSwipeDownModifier else Modifier)
        )

        // ── Cover art / Visualizer (prominent 92% width) ──
        Surface(
          modifier = Modifier
            .fillMaxWidth(0.92f)
            .aspectRatio(1f)
            .align(Alignment.CenterHorizontally)
            .graphicsLayer {
              scaleX = artScale
              scaleY = artScale
              rotationZ = if (isCircularContainer && !displayVisualizer) vinylRotation.value else 0f
              this.shadowElevation = if (isStandbyMode) 0f else artElevation.toPx()
              this.shape = coverShape
              this.clip = true
            }
            .clip(coverShape),
          shape = coverShape,
          shadowElevation = if (isStandbyMode) 0.dp else artElevation,
          color = Color.Transparent,
        ) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .then(if (!isStandbyMode) artworkGestureModifier else Modifier),
          ) {
            if (displayVisualizer) {
              if (artworkResolved) {
                AnimatedMusicBlob(
                  paused = paused == true,
                  style = visualizerStyle,
                  bands = bandState,
                  modifier = Modifier.fillMaxSize(),
                )
              }
            } else {
              AudioCoverArt(currentArtwork)
            }
          }
        }

        AudioResumePlaybackSection(
          viewModel = viewModel,
          isStandbyMode = isStandbyMode,
          noSheetOpen = noSheetOpen,
          modifier = Modifier
            .fillMaxWidth()
            .weight(1.0f)
            .heightIn(min = 28.dp, max = 56.dp)
            .then(if (!isStandbyMode) generalSwipeDownModifier else Modifier),
        )

        // ── Title / artist + Share & Add to Playlist row ──
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(
            modifier = Modifier.weight(1f).padding(end = 12.dp)
          ) {
            Text(
              text = mediaTitle,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = if (isStandbyMode) Color.White else MaterialTheme.colorScheme.onBackground,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (!artist.isNullOrBlank()) {
                Text(
                  text = artist,
                  style = MaterialTheme.typography.bodyMedium,
                  color = if (isStandbyMode) Color.White.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f, fill = false),
                )
              }
              if (hasPlaylist && playlistInfo != null) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                  modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onOpenSheet(Sheets.Playlist) },
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                      contentDescription = "Queue",
                      modifier = Modifier.size(13.dp),
                      tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                      text = "Track $playlistInfo",
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                }
              }
            }
          }

          AnimatedVisibility(
            visible = !isStandbyMode,
            enter = fadeIn(),
            exit = fadeOut(),
          ) {
            // Add to playlist button
            Surface(
              shape = CircleShape,
              color = buttonContainerColor,
              modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable { showAddToPlaylistDialog = true },
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.AutoMirrored.Outlined.PlaylistAdd,
                  contentDescription = "Add to playlist",
                  tint = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(21.dp),
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.weight(0.7f).heightIn(min = 14.dp, max = 28.dp))

        // ── Seekbar ──
        SeekbarWithTimers(
          position            = { precisePosition },
          duration            = if (preciseDuration > 0) preciseDuration else (duration ?: 0).toFloat(),
          onValueChange       = { viewModel.seekTo(it.toInt()) },
          onValueChangeFinished = {},
          timersInverted      = Pair(false, invertDuration),
          positionTimerOnClick = {},
          durationTimerOnCLick = { playerPrefs.invertDuration.set(!invertDuration) },
          chapters            = persistentListOf(),
          paused              = paused == true,
          seekbarStyle        = seekbarStyle,
          timerColor          = if (whiteSeekBar || isStandbyMode) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
          timersBelow         = true,
          modifier            = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.weight(0.42f).heightIn(min = 8.dp, max = 16.dp))

        // ── Transport: |<<  <<  Play/Pause pill  >>  >>| ──
        AnimatedVisibility(
          visible = !isStandbyMode,
          enter = fadeIn(),
          exit = fadeOut(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            // Merged Previous track (tap) / Rewind 5s (hold)
            AudioTrackSeekButton(
              painter = painterResource(R.drawable.ic_skip_previous_fast),
              contentDescription = "Previous track (tap), Rewind 5s (hold)",
              onClick = { if (hasPrevious) viewModel.playPrevious() else viewModel.seekTo(0) },
              onHoldSeek = { viewModel.seekBy(-5) },
              enabled = true,
              containerColor = buttonContainerColor,
              contentColor = MaterialTheme.colorScheme.onBackground,
              buttonSize = 60.dp,
              iconSize = 30.dp,
            )

            // Prominent center pill with animated icon and text label
            Surface(
              onClick = { viewModel.pauseUnpause() },
              shape = RoundedCornerShape(30.dp),
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier
                .weight(1f)
                .height(60.dp)
                .graphicsLayer {
                  scaleX = playButtonScale
                  scaleY = playButtonScale
                },
              interactionSource = playButtonInteractionSource,
              shadowElevation = 2.dp,
            ) {
              Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
              ) {
                Image(
                  painter = rememberAnimatedVectorPainter(playToPauseIcon, atEnd = paused == false),
                  contentDescription = if (paused == true) "Play" else "Pause",
                  modifier = Modifier.size(26.dp),
                  colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onPrimary),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                  text = if (paused == true) "Play" else "Pause",
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                  ),
                  color = MaterialTheme.colorScheme.onPrimary,
                  maxLines = 1,
                )
              }
            }

            // Merged Next track (tap) / Fast Forward 5s (hold)
            AudioTrackSeekButton(
              painter = painterResource(R.drawable.ic_skip_next_fast),
              contentDescription = "Next track (tap), Forward 5s (hold)",
              onClick = { if (hasNext) viewModel.playNext() },
              onHoldSeek = { viewModel.seekBy(5) },
              enabled = true,
              containerColor = buttonContainerColor,
              contentColor = MaterialTheme.colorScheme.onBackground,
              buttonSize = 60.dp,
              iconSize = 30.dp,
            )
          }
        }

        Spacer(modifier = Modifier.weight(0.8f).heightIn(min = 16.dp, max = 32.dp))

        // ── Bottom Action Bar / Standby Exit Hint ──
        if (isStandbyMode) {
          Box(
            modifier = Modifier.fillMaxWidth().padding(bottom = spacing.medium),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Tap anywhere to exit standby",
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.4f),
            )
          }
        } else {
          AudioBottomBar(
            viewModel = viewModel,
            onOpenSheet = onOpenSheet,
            buttonContainerColor = buttonContainerColor,
          )
        }

        Spacer(modifier = Modifier.height(12.dp))
      } // end Column
    }

    // ── Volume Slider ───────────────────────────────────────────────────
    AudioVolumeSliderOverlay(
      viewModel = viewModel,
      modifier = Modifier
        .align(Alignment.CenterEnd)
        .padding(end = spacing.extraLarge),
    )

    // ── Resume Playback Floating Overlay (landscape only, non-displacing) ─────────────────
    if (isLandscape) {
      AudioLandscapeResumeOverlay(
        viewModel = viewModel,
        isStandbyMode = isStandbyMode,
        noSheetOpen = noSheetOpen,
      )
    }

    // ── A-B Loop floating panel ───────────────────────────────────────────
    AudioABLoopOverlay(
      viewModel = viewModel,
      modifier = Modifier
        .align(Alignment.CenterEnd)
        .padding(end = spacing.large),
    )
  } // end root Box
  }

  // ── Sheets, Dialogs & Overlays ──
  AudioPlayerDialogs(
    viewModel = viewModel,
    sheetShown = sheetShown,
    onOpenSheet = onOpenSheet,
    panelShown = panelShown,
    onOpenPanel = onOpenPanel,
    showAddToPlaylistDialog = showAddToPlaylistDialog,
    onDismissAddToPlaylistDialog = { showAddToPlaylistDialog = false },
    mediaTitle = mediaTitle,
    artist = activeArtist,
    currentPath = currentPath,
    duration = duration,
  )
}

// ─────────────────────────────────────────────────────────────────────────────
// Animated Music Visualizer  — band-reactive visualizers for missing art
// ─────────────────────────────────────────────────────────────────────────────

private const val VIZ_POINTS = 180
private const val MAX_RADIUS_FRAC = 0.84f

/** Overall pulse scale: idle sine (shrinks when real audio drives it) + bass + beat kick. */
private fun blobPulse(bands: BandState, pausedScale: Float): Float {
  val idleAmp = (0.08f - 0.05f * bands.audioMix) * (1f - bands.audioMix)
  val raw = pausedScale * (1f + sin(bands.time * 2.4f) * idleAmp) +
    bands.bass * 0.28f + bands.beat * 0.16f
  return raw.coerceAtMost(1.0f)
}

private fun lerpColor(c1: Color, c2: Color, fraction: Float): Color {
  val f = fraction.coerceIn(0f, 1f)
  return Color(
    red = c1.red + (c2.red - c1.red) * f,
    green = c1.green + (c2.green - c1.green) * f,
    blue = c1.blue + (c2.blue - c1.blue) * f,
    alpha = c1.alpha + (c2.alpha - c1.alpha) * f,
  )
}

/**
 * Blends a bar's base token color toward [onSurface].copy(0.6f) during quiet passages.
 * At [overall] == 1f (loud) the blend is 0 and the base color is returned unchanged.
 * At [overall] == 0f (silent) the blend is 0.25f, nudging the bar toward the surface foreground.
 */
private fun themedBarColor(base: Color, onSurface: Color, overall: Float): Color {
  val blend = (1f - overall) * 0.25f
  return Color(
    red   = base.red   + (onSurface.copy(alpha = 0.6f).red   - base.red)   * blend,
    green = base.green + (onSurface.copy(alpha = 0.6f).green - base.green) * blend,
    blue  = base.blue  + (onSurface.copy(alpha = 0.6f).blue  - base.blue)  * blend,
    alpha = base.alpha,
  )
}

/**
 * Modern Material 3 music visualizers:
 * 1. Radial spectrum: bars arranged in a circle around center core, peak-hold caps, pulsing core.
 * 2. Mirrored equalizer bars: classic bottom-up spectrum with falling peak dots.
 * 3. Oscilloscope ring: glowing ring following actual audio waveform.
 * 4. Scrolling history: spectrogram ribbon showing drops and builds over time.
 */
@Composable
fun AnimatedMusicBlob(
  paused: Boolean,
  bands: BandState,
  modifier: Modifier = Modifier,
  style: MusicVisualizerStyle = MusicVisualizerStyle.RADIAL_SPECTRUM,
) {
  val primaryColor = MaterialTheme.colorScheme.primary
  val tertiaryColor = MaterialTheme.colorScheme.tertiary
  val secondaryColor = MaterialTheme.colorScheme.secondary
  val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
  val surface = MaterialTheme.colorScheme.surface
  val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
  val onSurface = MaterialTheme.colorScheme.onSurface

  val pausedScale by animateFloatAsState(
    targetValue = if (paused) 0.95f else 1f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioNoBouncy,
      stiffness = Spring.StiffnessMediumLow,
    ),
    label = "vizPausedScale",
  )

  // Persistent visualizer states across frames (draw phase)
  val radialPeaks = remember { FloatArray(64) }
  val radialPeakVels = remember { FloatArray(64) }

  val eqPeaks = remember { FloatArray(36) }
  val eqPeakVels = remember { FloatArray(36) }

  val oscPath = remember { Path() }

  Box(
    modifier = modifier
      .background(
        Brush.radialGradient(
          colors = listOf(
            primaryColor.copy(alpha = 0.12f + bands.bass * 0.08f),
            surface.copy(alpha = 0.95f),
          )
        )
      ),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      // Subscribe to per-frame updates (draw-phase only, no recomposition).
      if (bands.tick < 0L) return@Canvas

      val dt = bands.lastDt.coerceIn(0.001f, 0.05f)

      val bass = bands.bass
      val mid = bands.mid
      val treble = bands.treble
      val overall = bands.overall
      val beat = bands.beat
      val spectrum = bands.spectrum

      val cx = size.width / 2f
      val cy = size.height / 2f
      val minDimension = minOf(size.width, size.height)

      when (style) {
        MusicVisualizerStyle.RADIAL_SPECTRUM -> {
          // ── 1. Radial Spectrum: Circular bars radiating outward all around, bass=bright,
          //    treble=dim, bars go from coreRadius outward, peak-hold caps. ──
          val alphaMix = 0.55f + 0.45f * bands.audioMix
          val corePulse = blobPulse(bands, pausedScale)
          val coreRadiusRaw = minDimension * 0.26f * corePulse
          val coreRadius = coreRadiusRaw.coerceAtMost((minDimension / 2f) * 0.50f)
          val numBars = 64
          val barGap = 4.dp.toPx()
          val minBarLen = 5.dp.toPx()
          val startDist = coreRadius + barGap
          val maxReach = minDimension * 0.40f
          val maxBarLen = (maxReach - startDist).coerceAtLeast(minDimension * 0.16f)
          val barWidth = 3.6.dp.toPx()
          val angleStep = (2f * PI.toFloat()) / numBars
          val halfBars = numBars / 2

          // Core ambient glow
          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(
                primaryColor.copy(alpha = (0.40f + bass * 0.35f + beat * 0.20f).coerceAtMost(1f) * alphaMix),
                tertiaryColor.copy(alpha = (0.20f + mid * 0.20f).coerceAtMost(1f) * alphaMix),
                Color.Transparent,
              ),
              center = Offset(cx, cy),
              radius = coreRadius * 1.55f,
            ),
            radius = coreRadius * 1.55f,
            center = Offset(cx, cy),
          )

          // Inner solid pulsing core
          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(
                primaryColor.copy(alpha = (0.92f + overall * 0.08f).coerceAtMost(1f) * alphaMix),
                tertiaryColor.copy(alpha = (0.82f + overall * 0.15f).coerceAtMost(1f) * alphaMix),
              ),
              center = Offset(cx - coreRadius * 0.15f, cy - coreRadius * 0.15f),
              radius = coreRadius * 1.35f,
            ),
            radius = coreRadius,
            center = Offset(cx, cy),
          )

          // Core accent ring
          drawCircle(
            color = onPrimaryColor.copy(alpha = (0.25f + beat * 0.25f) * alphaMix),
            radius = coreRadius * 0.76f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.8.dp.toPx()),
          )

          for (bar in 0 until numBars) {
            val mirrorIdx = if (bar < halfBars) bar else (numBars - 1 - bar)
            val binFrac = (mirrorIdx.toFloat() / (halfBars - 1f)) * (SPECTRUM_BINS - 1)
            val binLow = binFrac.toInt().coerceIn(0, SPECTRUM_BINS - 1)
            val binHigh = (binLow + 1).coerceIn(0, SPECTRUM_BINS - 1)
            val f = binFrac - binLow
            val rawMag = spectrum[binLow] * (1f - f) + spectrum[binHigh] * f

            // Non-linear perceptual scaling so bars extend visibly even on subtle passages
            val dynamicMag = (rawMag.pow(0.80f) * 1.12f).coerceIn(0f, 1f)
            val barLen = minBarLen + dynamicMag * (maxBarLen - minBarLen)

            // Peak-hold with smooth gravity-based fall
            if (barLen >= radialPeaks[bar]) {
              radialPeaks[bar] = barLen
              radialPeakVels[bar] = 0f
            } else {
              radialPeakVels[bar] += 200.dp.toPx() * dt
              // Cap so a single frame cannot overshoot below the floor
              val maxVel = (radialPeaks[bar] - minBarLen) / dt
              radialPeakVels[bar] = radialPeakVels[bar].coerceAtMost(maxVel.coerceAtLeast(0f))
              radialPeaks[bar] = (radialPeaks[bar] - radialPeakVels[bar] * dt).coerceAtLeast(minBarLen)
            }

            // Angle: bar 0 = top (−π/2), going clockwise
            val angle = -PI.toFloat() / 2f + bar * angleStep
            val cosA = cos(angle)
            val sinA = sin(angle)
            val halfCapWidth = barWidth / 2f
            val maxEndDist = (minDimension / 2f) * MAX_RADIUS_FRAC - halfCapWidth
            val endDist = (startDist + barLen).coerceAtMost(maxEndDist)
            val peakDist = (startDist + radialPeaks[bar] + 3.dp.toPx()).coerceAtMost(maxEndDist)

            val fraction = mirrorIdx.toFloat() / (halfBars - 1f)
            val baseBarColor = if (fraction < 0.5f) {
              lerpColor(primaryColor, secondaryColor, fraction * 2f)
            } else {
              lerpColor(secondaryColor, tertiaryColor, (fraction - 0.5f) * 2f)
            }
            val barColor = themedBarColor(baseBarColor, onSurface, overall)

            // Spectrum bar line
            drawLine(
              color = barColor.copy(alpha = (0.82f + dynamicMag * 0.18f) * alphaMix),
              start = Offset(cx + cosA * startDist, cy + sinA * startDist),
              end   = Offset(cx + cosA * endDist,   cy + sinA * endDist),
              strokeWidth = barWidth,
              cap = StrokeCap.Round,
            )

            // Peak-hold cap dot
            if (radialPeaks[bar] > minBarLen + 2.dp.toPx()) {
              drawCircle(
                color = barColor.copy(alpha = 0.95f * alphaMix),
                radius = barWidth * 0.55f,
                center = Offset(cx + cosA * peakDist, cy + sinA * peakDist),
              )
            }
          }
        }

        MusicVisualizerStyle.MIRRORED_EQ_BARS -> {
          // ── 2. Mirrored Equalizer Bars: Classic left-right symmetric spectrum, centered vertically.
          //    Bars grow upward from a centered baseline; reflection fades downward. ──
          val alphaMix = 0.55f + 0.45f * bands.audioMix
          val numBars = 36
          val totalWidth = minDimension * 0.82f
          val barW = (totalWidth / numBars) * 0.65f
          val gapW = (totalWidth / numBars) * 0.35f
          val startX = cx - totalWidth / 2f
          // Baseline sits slightly below center so bars have room to grow up
          val baselineY = cy + minDimension * 0.08f
          val maxBarHeight = minDimension * 0.38f
          val minBarHeight = 5.dp.toPx()

          // Ambient bloom behind the equalizer bars
          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(
                primaryColor.copy(alpha = (0.28f + bass * 0.30f + beat * 0.15f).coerceAtMost(0.70f) * alphaMix),
                tertiaryColor.copy(alpha = (0.12f + mid * 0.15f).coerceAtMost(0.40f) * alphaMix),
                Color.Transparent,
              ),
              center = Offset(cx, baselineY - minDimension * 0.12f),
              radius = minDimension * 0.45f,
            ),
            radius = minDimension * 0.45f,
            center = Offset(cx, baselineY - minDimension * 0.12f),
          )

          // Illuminated gradient baseline
          drawLine(
            brush = Brush.horizontalGradient(
              colors = listOf(
                Color.Transparent,
                primaryColor.copy(alpha = (0.70f + beat * 0.25f) * alphaMix),
                secondaryColor.copy(alpha = (0.85f + beat * 0.15f) * alphaMix),
                primaryColor.copy(alpha = (0.70f + beat * 0.25f) * alphaMix),
                Color.Transparent,
              ),
              startX = startX - 12.dp.toPx(),
              endX   = startX + totalWidth + 12.dp.toPx(),
            ),
            start = Offset(startX - 12.dp.toPx(), baselineY),
            end   = Offset(startX + totalWidth + 12.dp.toPx(), baselineY),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
          )

          for (b in 0 until numBars) {
            // Left half mirrors right half so bin 0 (bass) is in the center on both sides.
            val halfIdx = if (b < numBars / 2) (numBars / 2 - 1 - b) else (b - numBars / 2)
            val binIndex = (halfIdx.toFloat() / (numBars / 2 - 1f)) * (SPECTRUM_BINS - 1)
            val binLow  = binIndex.toInt().coerceIn(0, SPECTRUM_BINS - 1)
            val binHigh = (binLow + 1).coerceIn(0, SPECTRUM_BINS - 1)
            val fracBin = binIndex - binLow
            val rawMag = (spectrum[binLow] * (1f - fracBin) + spectrum[binHigh] * fracBin).coerceIn(0f, 1f)

            // Dynamic perceptual scaling: boosts low/mid amplitudes so movement is vivid and clear
            val dynamicMag = (rawMag.pow(0.75f) * 1.15f).coerceIn(0f, 1f)
            val barHeight = minBarHeight + dynamicMag * (maxBarHeight - minBarHeight)

            // Falling peak dots physics
            if (barHeight >= eqPeaks[b]) {
              eqPeaks[b] = barHeight
              eqPeakVels[b] = 0f
            } else {
              eqPeakVels[b] += 220.dp.toPx() * dt
              val maxVelEq = (eqPeaks[b] - minBarHeight) / dt
              eqPeakVels[b] = eqPeakVels[b].coerceAtMost(maxVelEq.coerceAtLeast(0f))
              eqPeaks[b] = (eqPeaks[b] - eqPeakVels[b] * dt).coerceAtLeast(minBarHeight)
            }

            val barX = startX + b * (barW + gapW)
            // Color: center (bass) = primary, edges (treble) = tertiary
            val colorFrac = halfIdx.toFloat() / (numBars / 2 - 1f)
            val baseBarColor  = lerpColor(primaryColor, tertiaryColor, colorFrac)
            val barColor = themedBarColor(baseBarColor, onSurface, overall)

            // Equalizer bar (grows upward from baseline)
            drawRoundRect(
              brush = Brush.verticalGradient(
                colors = listOf(
                  barColor.copy(alpha = 0.98f * alphaMix),
                  secondaryColor.copy(alpha = 0.88f * alphaMix),
                  primaryColor.copy(alpha = 0.70f * alphaMix),
                ),
                startY = baselineY - barHeight,
                endY   = baselineY,
              ),
              topLeft = Offset(barX, baselineY - barHeight),
              size    = Size(barW, barHeight),
              cornerRadius = CornerRadius(2.dp.toPx()),
            )

            // Mirror reflection (fades downward)
            val reflHeight = minBarHeight * 0.5f + dynamicMag * (maxBarHeight * 0.38f)
            drawRoundRect(
              brush = Brush.verticalGradient(
                colors = listOf(
                  barColor.copy(alpha = (0.35f + dynamicMag * 0.20f) * alphaMix),
                  primaryColor.copy(alpha = 0.15f * alphaMix),
                  Color.Transparent,
                ),
                startY = baselineY + 1.dp.toPx(),
                endY   = (baselineY + reflHeight + 1.dp.toPx()).coerceAtLeast(baselineY + 2.dp.toPx()),
              ),
              topLeft = Offset(barX, baselineY + 1.dp.toPx()),
              size    = Size(barW, reflHeight.coerceAtLeast(1.dp.toPx())),
              cornerRadius = CornerRadius(1.5.dp.toPx()),
            )

            // Falling peak cap
            if (eqPeaks[b] > minBarHeight + 2.dp.toPx()) {
              val peakDotY = baselineY - eqPeaks[b] - 3.dp.toPx()
              drawRoundRect(
                color    = barColor.copy(alpha = 0.95f * alphaMix),
                topLeft  = Offset(barX, peakDotY),
                size     = Size(barW, 2.5.dp.toPx()),
                cornerRadius = CornerRadius(1.2.dp.toPx()),
              )
            }
          }
        }

        MusicVisualizerStyle.OSCILLOSCOPE_RING -> {
          // ── 3. Oscilloscope Ring: Glowing ring following real PCM waveform, smooth curves ──
          val alphaMix = 0.55f + 0.45f * bands.audioMix
          val waveform = AudioAnalyzer.latestWaveform
          val pulse = blobPulse(bands, pausedScale)
          val baseRadius = minDimension * 0.32f * (0.92f + pulse * 0.08f)
          val pts = VIZ_POINTS
          val step = (2f * PI.toFloat()) / pts

          // Ambient radial bloom behind the ring
          val glowAlpha = (0.35f + overall * 0.35f + bass * 0.25f + beat * 0.15f).coerceAtMost(0.90f)
          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(
                tertiaryColor.copy(alpha = glowAlpha * 0.65f * alphaMix),
                primaryColor.copy(alpha = glowAlpha * 0.40f * alphaMix),
                Color.Transparent,
              ),
              center = Offset(cx, cy),
              radius = baseRadius * 1.22f,
            ),
            radius = baseRadius * 1.22f,
            center = Offset(cx, cy),
          )

          // Inner solid core disc with depth and popping pulse
          val coreDiscRadius = (baseRadius * 0.55f * pulse).coerceAtMost(baseRadius * 0.78f)
          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(
                primaryColor.copy(alpha = (0.88f + overall * 0.12f).coerceAtMost(1f) * alphaMix),
                tertiaryColor.copy(alpha = (0.78f + overall * 0.18f).coerceAtMost(1f) * alphaMix),
                primaryColor.copy(alpha = 0.25f * alphaMix),
              ),
              center = Offset(cx - coreDiscRadius * 0.15f, cy - coreDiscRadius * 0.15f),
              radius = coreDiscRadius * 1.3f,
            ),
            radius = coreDiscRadius,
            center = Offset(cx, cy),
          )

          // Core accent ring that expands with beat
          drawCircle(
            color = onPrimaryColor.copy(alpha = (0.30f + beat * 0.35f) * alphaMix),
            radius = coreDiscRadius * 0.82f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.8.dp.toPx()),
          )

          // Pre-compute all ring points
          val ringPoints = Array(pts) { i ->
            val theta = i * step - PI.toFloat() / 2f
            val wSample = if (waveform != null && waveform.isNotEmpty()) {
              val idx = ((i.toFloat() / pts) * (waveform.size - 1)).toInt().coerceIn(0, waveform.size - 1)
              waveform[idx]
            } else {
              // Smooth idle harmonic: three overlapping sinusoids driven by phase
              sin(theta * 3f + bands.phase * 1.6f) * (0.075f + bass * 0.14f) +
                cos(theta * 7f - bands.phase * 2.1f) * (0.045f + mid * 0.18f) +
                sin(theta * 13f + bands.phase * 3.0f) * (0.022f + treble * 0.12f)
            }
            val waveAmp = baseRadius * 0.18f * (1f + mid * 0.40f + beat * 0.25f)
            val strokeHalf = (8.dp.toPx() + mid * 5.dp.toPx()) / 2f
            val maxRingR = (minDimension / 2f) * MAX_RADIUS_FRAC - strokeHalf
            val r = (baseRadius + wSample * waveAmp)
              .coerceIn(baseRadius * 0.65f, maxRingR)
            Offset(cx + cos(theta) * r, cy + sin(theta) * r)
          }

          // Smooth closed path using midpoint quadratic Béziers
          oscPath.reset()
          val first = ringPoints[0]
          val last  = ringPoints[pts - 1]
          oscPath.moveTo((first.x + last.x) / 2f, (first.y + last.y) / 2f)
          for (i in 0 until pts) {
            val curr = ringPoints[i]
            val next = ringPoints[(i + 1) % pts]
            val midX = (curr.x + next.x) / 2f
            val midY = (curr.y + next.y) / 2f
            oscPath.quadraticTo(curr.x, curr.y, midX, midY)
          }
          oscPath.close()

          val sweepBrush = Brush.sweepGradient(
            colors = listOf(
              themedBarColor(primaryColor, onSurface, overall).copy(alpha = 0.95f * alphaMix),
              themedBarColor(secondaryColor, onSurface, overall).copy(alpha = 0.90f * alphaMix),
              themedBarColor(tertiaryColor, onSurface, overall).copy(alpha = 0.95f * alphaMix),
              themedBarColor(primaryColor, onSurface, overall).copy(alpha = 0.95f * alphaMix),
            ),
            center = Offset(cx, cy),
          )

          // Outer soft bloom stroke
          drawPath(
            path  = oscPath,
            brush = sweepBrush,
            style = Stroke(width = 8.dp.toPx() + mid * 5.dp.toPx(), cap = StrokeCap.Round),
            alpha = 0.40f * alphaMix,
          )

          // Core crisp glowing ring
          drawPath(
            path  = oscPath,
            brush = sweepBrush,
            style = Stroke(width = 3.2.dp.toPx() + mid * 2.dp.toPx(), cap = StrokeCap.Round),
          )
        }

        MusicVisualizerStyle.SPECTROGRAM_SCROLL -> {
          // ── 4. Scrolling Spectrogram: Frequency on Y-axis, time scrolls left.
          //    Uses the global AudioAnalyzer.spectrogramHistory (updated at audio capture rate
          //    ~25 Hz) so the scroll speed is tied to audio, not the 60fps draw clock. ──
          val alphaMix = 0.55f + 0.45f * bands.audioMix
          val cols   = SPECTROGRAM_COLS
          val rows   = SPECTRUM_BINS
          val totalWidth  = minDimension * 0.90f
          val totalHeight = minDimension * 0.74f
          val startX = cx - totalWidth / 2f
          val startY = cy - totalHeight / 2f
          val colWidth  = totalWidth  / cols
          val rowHeight = totalHeight / rows

          // Ambient soft bloom behind spectrogram
          drawRoundRect(
            brush = Brush.radialGradient(
              colors = listOf(
                primaryColor.copy(alpha = (0.24f + bass * 0.25f + beat * 0.15f).coerceAtMost(0.60f) * alphaMix),
                tertiaryColor.copy(alpha = 0.12f * alphaMix),
                Color.Transparent,
              ),
              center = Offset(cx, cy),
              radius = minDimension * 0.45f,
            ),
            topLeft = Offset(startX - 10.dp.toPx(), startY - 10.dp.toPx()),
            size    = Size(totalWidth + 20.dp.toPx(), totalHeight + 20.dp.toPx()),
            cornerRadius = CornerRadius(16.dp.toPx()),
          )

          // Background card
          drawRoundRect(
            color  = surfaceVariant.copy(alpha = 0.40f * alphaMix),
            topLeft = Offset(startX - 4.dp.toPx(), startY - 4.dp.toPx()),
            size    = Size(totalWidth + 8.dp.toPx(), totalHeight + 8.dp.toPx()),
            cornerRadius = CornerRadius(14.dp.toPx()),
          )

          // Snapshot the deque under the lock once per draw frame.
          val history: Array<FloatArray> = synchronized(AudioAnalyzer.spectrogramHistory) {
            val h = AudioAnalyzer.spectrogramHistory
            if (h.isEmpty()) null
            else Array(h.size) { i -> h[i].copyOf() }
          } ?: Array(1) { FloatArray(SPECTRUM_BINS) } // blank until data arrives

          val numCols = history.size // may be < SPECTROGRAM_COLS until history fills up

          // Draw: column 0 (oldest) on left, column N-1 (newest) on right.
          // We pad on the left with empty space when history hasn't filled yet.
          val colOffset = cols - numCols // empty columns on the left
          for (c in 0 until numCols) {
            val specSlice = history[c]
            val drawCol = colOffset + c
            val colX = startX + drawCol * colWidth

            for (r in 0 until rows) {
              val rawMag = specSlice[r].coerceIn(0f, 1f)
              if (rawMag < 0.03f) continue

              // Non-linear perceptual scaling so cells illuminate vibrantly
              val mag = (rawMag.pow(0.78f) * 1.15f).coerceIn(0f, 1f)

              // Bin 0 = bass at bottom, bin (rows-1) = treble at top
              val rowY = startY + totalHeight - (r + 1) * rowHeight

              val cellColor = themedBarColor(
                base = when {
                  mag < 0.30f -> primaryColor.copy(alpha = (0.30f + mag * 1.6f) * alphaMix)
                  mag < 0.65f -> lerpColor(primaryColor, secondaryColor, (mag - 0.30f) / 0.35f)
                                .copy(alpha = (0.80f + mag * 0.20f) * alphaMix)
                  else        -> lerpColor(secondaryColor, tertiaryColor, (mag - 0.65f) / 0.35f)
                                .copy(alpha = 0.96f * alphaMix)
                },
                onSurface = onSurface,
                overall = overall,
              )

              drawRoundRect(
                color        = cellColor,
                topLeft      = Offset(colX, rowY),
                size         = Size((colWidth * 0.90f).coerceAtLeast(1.5.dp.toPx()), (rowHeight * 0.88f).coerceAtLeast(1.5.dp.toPx())),
                cornerRadius = CornerRadius(1.2.dp.toPx()),
              )
            }
          }

          // Glowing leading-edge cursor at the right (newest data side)
          val edgeX = startX + totalWidth
          drawLine(
            brush = Brush.verticalGradient(
              colors = listOf(
                tertiaryColor.copy(alpha = 0.95f * alphaMix),
                secondaryColor.copy(alpha = 0.90f * alphaMix),
                primaryColor.copy(alpha = 0.95f * alphaMix),
              ),
              startY = startY - 2.dp.toPx(),
              endY   = startY + totalHeight + 2.dp.toPx(),
            ),
            start = Offset(edgeX, startY - 2.dp.toPx()),
            end   = Offset(edgeX, startY + totalHeight + 2.dp.toPx()),
            strokeWidth = (2.5f + bass * 2.5f + beat * 2f).dp.toPx(),
            cap = StrokeCap.Round,
          )
        }
      }
    }

    // Stylized floating music glyph in center for circular visualizers
    if (style == MusicVisualizerStyle.RADIAL_SPECTRUM ||
      style == MusicVisualizerStyle.OSCILLOSCOPE_RING
    ) {
      val iconSize = if (style == MusicVisualizerStyle.OSCILLOSCOPE_RING) 56.dp else 50.dp
      val iconTint = if (primaryColor.luminance() > 0.4f) {
        onPrimaryColor.copy(alpha = 0.92f)
      } else {
        onSurface.copy(alpha = 0.85f)
      }
      Icon(
        imageVector = Icons.Filled.Audiotrack,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier
          .size(iconSize)
          .graphicsLayer {
            if (bands.tick < 0L) return@graphicsLayer
            val s = blobPulse(bands, pausedScale)
            scaleX = s
            scaleY = s
          },
      )
    }
  }
}

// ─────────────────────────────────────────────────────────────────────────────
// Small helpers
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun InfoRowDot() {
  Text(
    text = "·",
    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
    style = MaterialTheme.typography.bodySmall,
  )
}


// ─────────────────────────────────────────────────────────────────────────────
// Combined Skip & 5-Second Seek Button (Tap = Skip Track, Long Hold = Seek 5s)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun AudioTrackSeekButton(
  painter: androidx.compose.ui.graphics.painter.Painter,
  contentDescription: String,
  onClick: () -> Unit,
  onHoldSeek: () -> Unit,
  enabled: Boolean,
  containerColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
  buttonSize: Dp = 52.dp,
  iconSize: Dp = 30.dp,
) {
  val haptic = LocalHapticFeedback.current
  val currentOnClick by rememberUpdatedState(onClick)
  val currentOnHoldSeek by rememberUpdatedState(onHoldSeek)
  val viewConfiguration = LocalViewConfiguration.current
  var isPressed by remember { mutableStateOf(false) }

  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.88f else 1.0f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMediumLow
    ),
    label = "trackSeekScale"
  )

  Surface(
    shape = CircleShape,
    color = containerColor,
    contentColor = if (enabled) contentColor else contentColor.copy(alpha = 0.35f),
    modifier = modifier
      .size(buttonSize)
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .clip(CircleShape)
      .pointerInput(enabled) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false)
          down.consume()
          isPressed = true

          val upBeforeTimeout = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            waitForUpOrCancellation()
          }

          if (upBeforeTimeout != null) {
            // Released before long press timeout -> Single tap
            upBeforeTimeout.consume()
            currentOnClick()
            isPressed = false
          } else {
            // Held past timeout -> Long press seeking 5s
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            currentOnHoldSeek()

            // Continue seeking while held
            while (true) {
              val up = withTimeoutOrNull(350L) {
                waitForUpOrCancellation()
              }
              if (up != null) {
                up.consume()
                break
              }
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              currentOnHoldSeek()
            }
            isPressed = false
          }
        }
      },
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        painter = painter,
        contentDescription = contentDescription,
        modifier = Modifier.size(iconSize),
      )
    }
  }
}

@Composable
private fun ActionBarButton(
  icon: @Composable () -> Unit,
  active: Boolean,
  onClick: () -> Unit,
  onLongClick: (() -> Unit)? = null,
  shape: androidx.compose.ui.graphics.Shape = CircleShape,
  modifier: Modifier = Modifier.size(48.dp),
  inactiveColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
) {
  val haptic = LocalHapticFeedback.current
  val containerColor = if (active) {
    MaterialTheme.colorScheme.primary
  } else {
    inactiveColor
  }
  val contentColor = if (active) {
    MaterialTheme.colorScheme.onPrimary
  } else {
    MaterialTheme.colorScheme.onSurface
  }

  Surface(
    shape = shape,
    color = containerColor,
    contentColor = contentColor,
    modifier = modifier
      .clip(shape)
      .combinedClickable(
        onClick = onClick,
        onLongClick = {
          if (onLongClick != null) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onLongClick()
          }
        },
      ),
  ) {
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.Center,
    ) {
      androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.material3.LocalContentColor provides contentColor,
      ) {
        icon()
      }
    }
  }
}

@Composable
private fun RotatingVinylDisc(
  modifier: Modifier = Modifier,
) {
  val primaryColor = MaterialTheme.colorScheme.primary
  val secondaryColor = MaterialTheme.colorScheme.secondary
  val onPrimaryColor = MaterialTheme.colorScheme.onPrimary

  Box(
    modifier = modifier,
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val radius = (kotlin.math.min(size.width, size.height) / 2f) * 0.96f

      // ── 1. Vinyl Body: Anisotropic lighting with authentic dual specular cones ──
      val vinylGradient = Brush.sweepGradient(
        colors = listOf(
          Color(0xFF0C0C0E),
          Color(0xFF1C1D24),
          Color(0xFF2E303C), // Specular reflection 1
          Color(0xFF1C1D24),
          Color(0xFF0C0C0E),
          Color(0xFF15161C),
          Color(0xFF0C0C0E),
          Color(0xFF1C1D24),
          Color(0xFF2E303C), // Specular reflection 2
          Color(0xFF1C1D24),
          Color(0xFF0C0C0E),
          Color(0xFF15161C),
          Color(0xFF0C0C0E),
        ),
        center = center
      )
      drawCircle(
        brush = vinylGradient,
        radius = radius,
        center = center
      )

      // ── 2. Outer Beveled Rim & Run-in Groove ──
      drawCircle(
        color = Color(0xFF383A47).copy(alpha = 0.5f),
        radius = radius,
        center = center,
        style = Stroke(width = 1.5.dp.toPx())
      )
      drawCircle(
        color = Color(0xFF08080A),
        radius = radius * 0.985f,
        center = center,
        style = Stroke(width = 2.dp.toPx())
      )

      // ── 3. Realistic Audio Groove Tracks (Clusters with silent band gaps) ──
      // Track 1 (Outer): 0.77f .. 0.95f
      for (i in 0..14) {
        val rFrac = 0.77f + 0.18f * (i / 14f)
        val alpha = if (i % 3 == 0) 0.35f else 0.18f
        drawCircle(
          color = Color(0xFF000000).copy(alpha = alpha),
          radius = radius * rFrac,
          center = center,
          style = Stroke(width = (0.75f + (i % 2) * 0.5f).dp.toPx())
        )
      }

      // Inter-track silence gap 1
      drawCircle(
        color = Color(0xFF0A0A0D),
        radius = radius * 0.755f,
        center = center,
        style = Stroke(width = 2.5.dp.toPx())
      )

      // Track 2 (Mid): 0.57f .. 0.74f
      for (i in 0..12) {
        val rFrac = 0.57f + 0.17f * (i / 12f)
        val alpha = if (i % 3 == 0) 0.32f else 0.16f
        drawCircle(
          color = Color(0xFF000000).copy(alpha = alpha),
          radius = radius * rFrac,
          center = center,
          style = Stroke(width = (0.75f + (i % 2) * 0.5f).dp.toPx())
        )
      }

      // Inter-track silence gap 2
      drawCircle(
        color = Color(0xFF0A0A0D),
        radius = radius * 0.555f,
        center = center,
        style = Stroke(width = 2.5.dp.toPx())
      )

      // Track 3 (Inner): 0.42f .. 0.54f
      for (i in 0..8) {
        val rFrac = 0.42f + 0.12f * (i / 8f)
        val alpha = if (i % 2 == 0) 0.30f else 0.15f
        drawCircle(
          color = Color(0xFF000000).copy(alpha = alpha),
          radius = radius * rFrac,
          center = center,
          style = Stroke(width = 0.8.dp.toPx())
        )
      }

      // ── 4. Dead Wax / Lead-out Groove (Smooth inner vinyl before label) ──
      drawCircle(
        color = Color(0xFF0F0F13),
        radius = radius * 0.40f,
        center = center
      )
      drawCircle(
        color = Color(0xFF1E2028).copy(alpha = 0.45f),
        radius = radius * 0.38f,
        center = center,
        style = Stroke(width = 0.9.dp.toPx())
      )
      drawCircle(
        color = Color(0xFF1E2028).copy(alpha = 0.35f),
        radius = radius * 0.36f,
        center = center,
        style = Stroke(width = 0.9.dp.toPx())
      )

      // ── 5. Center Label Edge & Paper Bevel ──
      val labelRadius = radius * 0.335f

      // Outer label shadow/groove
      drawCircle(
        color = Color(0xFF070709),
        radius = labelRadius + 1.5.dp.toPx(),
        center = center,
        style = Stroke(width = 2.dp.toPx())
      )

      // Label background (luxurious radial gradient with primary tint)
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            primaryColor.copy(alpha = 0.92f),
            primaryColor.copy(alpha = 0.78f),
            secondaryColor.copy(alpha = 0.85f),
          ),
          center = center,
          radius = labelRadius
        ),
        radius = labelRadius,
        center = center
      )

      // Decorative golden/subtle label border ring
      drawCircle(
        color = onPrimaryColor.copy(alpha = 0.35f),
        radius = labelRadius * 0.92f,
        center = center,
        style = Stroke(width = 1.2.dp.toPx())
      )
      drawCircle(
        color = onPrimaryColor.copy(alpha = 0.20f),
        radius = labelRadius * 0.87f,
        center = center,
        style = Stroke(width = 0.8.dp.toPx())
      )

      // ── 6. Center Spindle Hole ──
      // Outer black grommet shadow
      drawCircle(
        color = Color(0xFF0E0E12),
        radius = radius * 0.085f,
        center = center
      )
      // Metallic silver spindle washer/ring
      drawCircle(
        brush = Brush.sweepGradient(
          colors = listOf(
            Color(0xFFD4D6DC),
            Color(0xFF8A8D98),
            Color(0xFFECEEF2),
            Color(0xFF8A8D98),
            Color(0xFFD4D6DC)
          ),
          center = center
        ),
        radius = radius * 0.072f,
        center = center
      )
      // Spindle hole center (dark hole)
      drawCircle(
        color = Color(0xFF14151A),
        radius = radius * 0.052f,
        center = center
      )

      // ── 7. Center Label Typography (Authentic Vinyl LP Aesthetics) ──
      val nativeCanvas = drawContext.canvas.nativeCanvas
      val labelTypeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)

      // Arched "JUSTPLAYER" along the upper circular arc (drawn character by character for 100% reliable Skia rendering)
      val labelTextRadius = labelRadius * 0.62f
      val topPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = onPrimaryColor.copy(alpha = 0.95f).toArgb()
        textSize = labelRadius * 0.165f
        typeface = labelTypeface
        textAlign = android.graphics.Paint.Align.CENTER
      }
      val brandText = "JUSTPLAYER"
      val charWidths = FloatArray(brandText.length)
      topPaint.getTextWidths(brandText, charWidths)
      val extraSpacingDeg = 2.4f
      val charAngleSpans = FloatArray(brandText.length) { i ->
        (charWidths[i] / (2f * PI.toFloat() * labelTextRadius)) * 360f + extraSpacingDeg
      }
      val totalBrandAngle = charAngleSpans.sum() - extraSpacingDeg
      var currentAngle = -90f - (totalBrandAngle / 2f)
      for (i in brandText.indices) {
        val midAngle = currentAngle + charAngleSpans[i] / 2f
        nativeCanvas.save()
        nativeCanvas.rotate(midAngle + 90f, center.x, center.y)
        nativeCanvas.drawText(brandText[i].toString(), center.x, center.y - labelTextRadius, topPaint)
        nativeCanvas.restore()
        currentAngle += charAngleSpans[i]
      }

      // Horizontal "STEREO" format badge in lower section
      val stereoY = center.y + labelRadius * 0.52f
      val stereoPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = onPrimaryColor.copy(alpha = 0.92f).toArgb()
        textSize = labelRadius * 0.115f
        typeface = labelTypeface
        textAlign = android.graphics.Paint.Align.CENTER
        letterSpacing = 0.28f
      }
      nativeCanvas.drawText(
        "STEREO",
        center.x,
        stereoY,
        stereoPaint,
      )

      // Flanking horizontal accent lines on sides of "STEREO"
      val lineY = stereoY - labelRadius * 0.038f
      val linePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = onPrimaryColor.copy(alpha = 0.35f).toArgb()
        strokeWidth = 1.dp.toPx()
      }
      nativeCanvas.drawLine(
        center.x - labelRadius * 0.65f,
        lineY,
        center.x - labelRadius * 0.26f,
        lineY,
        linePaint,
      )
      nativeCanvas.drawLine(
        center.x + labelRadius * 0.26f,
        lineY,
        center.x + labelRadius * 0.65f,
        lineY,
        linePaint,
      )

      // Speed marking "33 1/3 RPM" below STEREO
      val rpmPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = onPrimaryColor.copy(alpha = 0.60f).toArgb()
        textSize = labelRadius * 0.085f
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.NORMAL)
        textAlign = android.graphics.Paint.Align.CENTER
        letterSpacing = 0.14f
      }
      nativeCanvas.drawText(
        "33 1/3 RPM",
        center.x,
        stereoY + labelRadius * 0.18f,
        rpmPaint,
      )
    }
  }
}

// ─────────────────────────────────────────────────────────────────────────────
// Cover art  (when artwork bitmap is present)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun AudioCoverArt(
  bitmap: Bitmap?,
) {
  if (bitmap != null && !bitmap.isRecycled) {
    Image(
      bitmap = remember(bitmap) { bitmap.asImageBitmap() },
      contentDescription = null,
      contentScale = ContentScale.Crop,
      modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.surfaceVariant),
    )
  } else {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f)),
      contentAlignment = Alignment.Center,
    ) {
      RotatingVinylDisc(
        modifier = Modifier.fillMaxSize()
      )
    }
  }
}

// ─────────────────────────────────────────────────────────────────────────────
// Audio Properties bottom sheet  (screenshot 2)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun AudioPropertiesSheet(
  path: String?,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  // Properties that MPV reliably pushes updates for when the track changes:
  val sampleRate by MPVLib.propInt["audio-params/samplerate"].collectAsState()
  val bitrateRaw by MPVLib.propInt["audio-bitrate"].collectAsState()
  val channels   by MPVLib.propString["audio-params/channels"].collectAsState()

  // Metadata & codec properties are read directly from MPV via produceState,
  // keyed on `path`. When a new file loads without certain tags (e.g. no artist),
  // MPV never emits a property-change event — the old StateFlow value would linger.
  // Direct reads return null for missing tags, preventing stale data.
  data class AudioMeta(
    val codec: String? = null,
    val fileFormat: String? = null,
    val title: String? = null,
    val artist: String? = null,
    val albumArtist: String? = null,
    val album: String? = null,
  )

  val meta by produceState(initialValue = AudioMeta(), key1 = path) {
    // Wait for MPV to finish parsing the new file's tags
    kotlinx.coroutines.delay(200)
    value = AudioMeta(
      codec       = runCatching { MPVLib.getPropertyString("audio-codec-name") }.getOrNull(),
      fileFormat  = runCatching { MPVLib.getPropertyString("file-format") }.getOrNull(),
      title       = runCatching { MPVLib.getPropertyString("metadata/by-key/title") }.getOrNull(),
      artist      = runCatching { MPVLib.getPropertyString("metadata/by-key/artist") }.getOrNull(),
      albumArtist = runCatching { MPVLib.getPropertyString("metadata/by-key/album_artist") }.getOrNull(),
      album       = runCatching { MPVLib.getPropertyString("metadata/by-key/album") }.getOrNull(),
    )
  }

  // `meta` resets to all-null on path change, then populates after 200ms.
  // While meta hasn't loaded yet, show placeholders.
  val ready = meta.codec != null || meta.fileFormat != null || meta.title != null

  val codecStr = if (ready) meta.codec ?: "—" else "—"
  val formatStr = if (ready) meta.fileFormat
    ?.uppercase(Locale.US)?.split(",")?.firstOrNull() ?: "—" else "—"
  val sampleRateStr = if (ready && sampleRate != null && sampleRate!! > 0)
    "${sampleRate!! / 1000.0} kHz" else "—"
  val bitrateStr = if (ready && bitrateRaw != null && bitrateRaw!! > 0)
    "${bitrateRaw!! / 1000} kbps" else "—"
  val channelStr = if (ready) when {
    channels?.contains("stereo", ignoreCase = true) == true -> "Stereo (2.0)"
    channels?.contains("mono",   ignoreCase = true) == true -> "Mono (1.0)"
    channels?.contains("5.1") == true                       -> "Surround (5.1)"
    channels?.contains("7.1") == true                       -> "Surround (7.1)"
    else -> channels ?: "—"
  } else "—"
  val titleStr = if (ready) meta.title
    ?: path?.substringAfterLast('/')?.substringBeforeLast('.') ?: "—" else "—"
  val artistStr = if (ready) meta.artist ?: meta.albumArtist ?: "—" else "—"
  val albumStr  = if (ready) meta.album ?: "—" else "—"

  val fileSizeStr = remember(path) {
    if (path.isNullOrBlank()) return@remember "—"
    try {
      val bytes = java.io.File(path.removePrefix("file://")).length()
      when {
        bytes >= 1_048_576L -> String.format(Locale.US, "%.2f MB", bytes / 1_048_576.0)
        bytes >= 1024L      -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else                -> "$bytes B"
      }
    } catch (_: Exception) { "—" }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxHeight(0.85f),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
      item {
        Text(
          text = "AUDIO PROPERTIES",
          style = MaterialTheme.typography.labelSmall.copy(
            letterSpacing = 1.5.sp,
            fontWeight = FontWeight.Bold,
          ),
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(bottom = 16.dp),
        )
      }
      item { PropRow("TITLE",          titleStr) }
      item { PropRow("ARTIST",         artistStr) }
      item { PropRow("ALBUM",          albumStr) }
      item { PropRow("FORMAT / CODEC", "$formatStr ($codecStr)") }
      item { PropRow("SAMPLE RATE",    sampleRateStr) }
      item { PropRow("BITRATE",        bitrateStr) }
      item { PropRow("CHANNELS",       channelStr) }
      item { PropRow("FILE SIZE",      fileSizeStr) }
      if (!path.isNullOrBlank()) {
        item { PropRow("FILE LOCATION", path.removePrefix("file://")) }
      }
      item { Spacer(Modifier.height(24.dp)) }
    }
  }
}

@Composable
private fun PropRow(label: String, value: String) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(8.dp))
      .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
      .padding(horizontal = 14.dp, vertical = 10.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(
        letterSpacing = 1.2.sp,
        fontWeight = FontWeight.SemiBold,
      ),
      color = MaterialTheme.colorScheme.primary,
    )
    Spacer(Modifier.height(2.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onBackground,
    )
  }
  Spacer(Modifier.height(6.dp))
}

// ─────────────────────────────────────────────────────────────────────────────
// Extracted Subcomposables (dalvik register reduction)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun AudioTopBar(
  onDismiss: () -> Unit,
  onShowProperties: () -> Unit,
  buttonContainerColor: Color,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // Left: Circular collapse button
    Surface(
      shape = CircleShape,
      color = buttonContainerColor,
      modifier = Modifier
        .size(42.dp)
        .clip(CircleShape)
        .clickable(onClick = onDismiss),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.Filled.KeyboardArrowDown,
          contentDescription = "Collapse",
          tint = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.size(24.dp),
        )
      }
    }

    // Center: "Now Playing" title
    Text(
      text = "Now Playing",
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurface,
    )

    // Right: Song Info button (Queue button removed as already beside album artist)
    Surface(
      shape = CircleShape,
      color = buttonContainerColor,
      modifier = Modifier
        .size(42.dp)
        .clip(CircleShape)
        .clickable(onClick = onShowProperties),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.Filled.Info,
          contentDescription = "Song info",
          tint = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
private fun AudioBottomBar(
  viewModel: PlayerViewModel,
  onOpenSheet: (Sheets) -> Unit,
  buttonContainerColor: Color,
  modifier: Modifier = Modifier,
) {
  val appearancePrefs = koinInject<AppearancePreferences>()
  val playerPrefs = koinInject<PlayerPreferences>()

  val audioBottomControlsPref by appearancePrefs.audioBottomControls.collectAsState()
  val audioBottomButtons = remember(audioBottomControlsPref) {
    appearancePrefs.parseButtons(audioBottomControlsPref, mutableSetOf())
  }

  val equalizerState by viewModel.equalizerState.collectAsState()
  val shuffleEnabled by viewModel.shuffleEnabled.collectAsState()
  val repeatMode by viewModel.repeatMode.collectAsState()
  val sleepTimerTimeRemaining by viewModel.remainingTime.collectAsState()
  val playbackSpeed by MPVLib.propFloat["speed"].collectAsState()
  val abLoopA by viewModel.abLoopA.collectAsState()
  val abLoopB by viewModel.abLoopB.collectAsState()
  val isABLoopExpanded by viewModel.isABLoopExpanded.collectAsState()
  val abLoopActive = abLoopA != null || abLoopB != null || isABLoopExpanded
  val customSkipDuration by playerPrefs.customSkipDuration.collectAsState()

  val isMuted by MPVLib.propBoolean["mute"].collectAsState()
  val currentVolume by viewModel.currentVolume.collectAsState()
  val mpvVolume by MPVLib.propInt["volume"].collectAsState()
  val isVolumeMuted = isMuted == true || currentVolume <= 0 || (mpvVolume ?: 100) <= 0

  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (audioBottomButtons.isNotEmpty()) {
      Row(
        modifier = Modifier
          .weight(1f)
          .height(48.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        audioBottomButtons.forEachIndexed { index, button ->
          val segmentShape = when {
            audioBottomButtons.size == 1 -> RoundedCornerShape(24.dp)
            index == 0 -> RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 8.dp, bottomEnd = 8.dp)
            index == audioBottomButtons.size - 1 -> RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 24.dp, bottomEnd = 24.dp)
            else -> RoundedCornerShape(8.dp)
          }
          val buttonModifier = Modifier
            .weight(1f)
            .fillMaxHeight()

          when (button) {
            PlayerButton.EQUALIZER -> {
              ActionBarButton(
                icon = { Icon(Icons.Filled.Tune, contentDescription = stringResource(R.string.btn_label_equalizer), modifier = Modifier.size(22.dp)) },
                active = equalizerState.isEnabled,
                onClick = { onOpenSheet(Sheets.Equalizer) },
                shape = segmentShape,
                modifier = buttonModifier,
                inactiveColor = buttonContainerColor,
              )
            }
            PlayerButton.SHUFFLE -> {
              ActionBarButton(
                icon = {
                  Icon(
                    if (shuffleEnabled) Icons.Filled.ShuffleOn else Icons.Filled.Shuffle,
                    contentDescription = stringResource(R.string.btn_label_shuffle),
                    modifier = Modifier.size(22.dp),
                  )
                },
                active = shuffleEnabled,
                onClick = { viewModel.toggleShuffle() },
                shape = segmentShape,
                modifier = buttonModifier,
                inactiveColor = buttonContainerColor,
              )
            }
            PlayerButton.REPEAT_MODE -> {
              ActionBarButton(
                icon = {
                  Icon(
                    when (repeatMode) {
                      RepeatMode.OFF -> Icons.Filled.Repeat
                      RepeatMode.ONE -> Icons.Filled.RepeatOne
                      RepeatMode.ALL -> Icons.Filled.RepeatOn
                    },
                    contentDescription = stringResource(R.string.btn_label_repeat_mode),
                    modifier = Modifier.size(22.dp),
                  )
                },
                active = repeatMode != RepeatMode.OFF,
                onClick = { viewModel.cycleRepeatMode() },
                shape = segmentShape,
                modifier = buttonModifier,
                inactiveColor = buttonContainerColor,
              )
            }
            PlayerButton.SLEEP_TIMER -> {
              ActionBarButton(
                icon = { Icon(Icons.Filled.Bedtime, contentDescription = stringResource(R.string.btn_label_sleep_timer), modifier = Modifier.size(22.dp)) },
                active = sleepTimerTimeRemaining > 0,
                onClick = { onOpenSheet(Sheets.SleepTimer) },
                shape = segmentShape,
                modifier = buttonModifier,
                inactiveColor = buttonContainerColor,
              )
            }
            PlayerButton.VOLUME -> {
              ActionBarButton(
                icon = {
                  Icon(
                    if (isVolumeMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = stringResource(R.string.btn_label_volume),
                    modifier = Modifier.size(22.dp),
                  )
                },
                active = isVolumeMuted,
                onClick = {
                  if (currentVolume <= 0) {
                    viewModel.changeVolumeTo((viewModel.maxVolume * 0.25f).toInt().coerceAtLeast(1))
                  } else if ((mpvVolume ?: 100) <= 0) {
                    viewModel.changeMPVVolumeTo(100)
                  } else {
                    viewModel.toggleMute()
                  }
                },
                onLongClick = { viewModel.displayVolumeSlider() },
                shape = segmentShape,
                modifier = buttonModifier,
                inactiveColor = buttonContainerColor,
              )
            }
            PlayerButton.PLAYBACK_SPEED -> {
              ActionBarButton(
                icon = { Icon(Icons.Filled.Speed, contentDescription = stringResource(R.string.btn_label_speed), modifier = Modifier.size(22.dp)) },
                active = (playbackSpeed ?: 1f) != 1f,
                onClick = {
                  val cur = playbackSpeed ?: 1f
                  val next = if (cur >= 2f) 0.25f else cur + 0.25f
                  MPVLib.setPropertyFloat("speed", next.toFixed(2))
                },
                onLongClick = { onOpenSheet(Sheets.PlaybackSpeed) },
                shape = segmentShape,
                modifier = buttonModifier,
                inactiveColor = buttonContainerColor,
              )
            }
            PlayerButton.AB_LOOP -> {
              ActionBarButton(
                icon = {
                  Text(
                    text = "AB",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  )
                },
                active = abLoopActive,
                onClick = { viewModel.toggleABLoopExpanded() },
                shape = segmentShape,
                modifier = buttonModifier,
                inactiveColor = buttonContainerColor,
              )
            }
            PlayerButton.CUSTOM_SKIP -> {
              ActionBarButton(
                icon = { Icon(Icons.Filled.FastForward, contentDescription = stringResource(R.string.btn_label_custom_skip), modifier = Modifier.size(22.dp)) },
                active = false,
                onClick = { viewModel.seekBy(customSkipDuration) },
                onLongClick = { onOpenSheet(Sheets.CustomSkipDuration) },
                shape = segmentShape,
                modifier = buttonModifier,
                inactiveColor = buttonContainerColor,
              )
            }
            PlayerButton.CUSTOM_SKIP_BACK -> {
              ActionBarButton(
                icon = { Icon(Icons.Filled.FastRewind, contentDescription = stringResource(R.string.btn_label_custom_skip_back), modifier = Modifier.size(22.dp)) },
                active = false,
                onClick = { viewModel.seekBy(-customSkipDuration) },
                onLongClick = { onOpenSheet(Sheets.CustomSkipDuration) },
                shape = segmentShape,
                modifier = buttonModifier,
                inactiveColor = buttonContainerColor,
              )
            }
            PlayerButton.AUDIO_TRACK -> {
              ActionBarButton(
                icon = { Icon(Icons.Filled.Audiotrack, contentDescription = stringResource(R.string.btn_label_audio), modifier = Modifier.size(22.dp)) },
                active = false,
                onClick = { onOpenSheet(Sheets.AudioTracks) },
                shape = segmentShape,
                modifier = buttonModifier,
                inactiveColor = buttonContainerColor,
              )
            }
            PlayerButton.MORE_OPTIONS -> {
              ActionBarButton(
                icon = { Icon(Icons.Filled.Info, contentDescription = stringResource(R.string.btn_label_more), modifier = Modifier.size(22.dp)) },
                active = false,
                onClick = { viewModel.showAudioProperties.value = true },
                shape = segmentShape,
                modifier = buttonModifier,
                inactiveColor = buttonContainerColor,
              )
            }
            PlayerButton.BOOKMARKS_CHAPTERS, PlayerButton.CURRENT_CHAPTER -> {
              ActionBarButton(
                icon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = stringResource(R.string.btn_label_bookmarks), modifier = Modifier.size(22.dp)) },
                active = false,
                onClick = { onOpenSheet(Sheets.Playlist) },
                shape = segmentShape,
                modifier = buttonModifier,
                inactiveColor = buttonContainerColor,
              )
            }
            else -> {
              ActionBarButton(
                icon = { Icon(button.icon, contentDescription = null, modifier = Modifier.size(22.dp)) },
                active = false,
                onClick = {},
                shape = segmentShape,
                modifier = buttonModifier,
                inactiveColor = buttonContainerColor,
              )
            }
          }
        }
      }
    }

    // Right circular More Options button
    Surface(
      shape = CircleShape,
      color = buttonContainerColor,
      modifier = Modifier
        .size(48.dp)
        .clip(CircleShape)
        .clickable { onOpenSheet(Sheets.More) },
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.Filled.MoreVert,
          contentDescription = stringResource(R.string.btn_label_more),
          tint = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.size(24.dp),
        )
      }
    }
  }
}

@Composable
private fun AudioResumePlaybackSection(
  viewModel: PlayerViewModel,
  isStandbyMode: Boolean,
  noSheetOpen: Boolean,
  modifier: Modifier = Modifier,
) {
  val currentResumeState by viewModel.resumeDialogState.collectAsState()
  val isLoading by viewModel.isLoading.collectAsState()
  val playerPrefs = koinInject<PlayerPreferences>()
  val overlayDurationSec by playerPrefs.resumeOverlayDuration.collectAsState()

  Box(
    modifier = modifier,
    contentAlignment = Alignment.Center,
  ) {
    if (!isStandbyMode && currentResumeState != null && noSheetOpen && !isLoading) {
      ResumePlaybackOverlay(
        positionText = currentResumeState!!.formattedTime,
        durationMs = overlayDurationSec * 1000L,
        onRestart = {
          viewModel.dismissResumeDialog()
          viewModel.seekTo(0)
          MPVLib.setPropertyInt("time-pos", 0)
        },
        onAutoDismiss = { viewModel.dismissResumeDialog() },
      )
    }
  }
}

@Composable
private fun AudioLandscapeResumeOverlay(
  viewModel: PlayerViewModel,
  isStandbyMode: Boolean,
  noSheetOpen: Boolean,
) {
  val currentResumeState by viewModel.resumeDialogState.collectAsState()
  val isLoading by viewModel.isLoading.collectAsState()
  val playerPrefs = koinInject<PlayerPreferences>()
  val overlayDurationSec by playerPrefs.resumeOverlayDuration.collectAsState()

  if (!isStandbyMode && currentResumeState != null && noSheetOpen && !isLoading) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.statusBars)
        .padding(16.dp),
      contentAlignment = Alignment.BottomStart,
    ) {
      ResumePlaybackOverlay(
        positionText = currentResumeState!!.formattedTime,
        durationMs = overlayDurationSec * 1000L,
        onRestart = {
          viewModel.dismissResumeDialog()
          viewModel.seekTo(0)
          MPVLib.setPropertyInt("time-pos", 0)
        },
        onAutoDismiss = { viewModel.dismissResumeDialog() },
      )
    }
  }
}

@Composable
private fun AudioVolumeSliderOverlay(
  viewModel: PlayerViewModel,
  modifier: Modifier = Modifier,
) {
  val isVolumeSliderShown by viewModel.isVolumeSliderShown.collectAsState()
  val volume by viewModel.currentVolume.collectAsState()
  val mpvVolume by MPVLib.propInt["volume"].collectAsState()
  val volumeSliderTimestamp by viewModel.volumeSliderTimestamp.collectAsState()
  var isVolumeSliderInteracting by remember { mutableStateOf(false) }

  val audioPrefs = koinInject<AudioPreferences>()
  val playerPrefs = koinInject<PlayerPreferences>()

  LaunchedEffect(volumeSliderTimestamp, isVolumeSliderInteracting) {
    if (isVolumeSliderShown && volumeSliderTimestamp > 0 && !isVolumeSliderInteracting) {
      delay(3000L)
      viewModel.isVolumeSliderShown.update { false }
    }
  }

  AnimatedVisibility(
    isVolumeSliderShown,
    enter = fadeIn() + slideInHorizontally { it },
    exit = fadeOut() + slideOutHorizontally { it },
    modifier = modifier,
  ) {
    val boostCap by audioPrefs.volumeBoostCap.collectAsState()
    val displayVolumeAsPercentage by playerPrefs.displayVolumeAsPercentage.collectAsState()

    val currentBoost = (mpvVolume ?: 100) - 100
    val showBoost = boostCap > 0 || currentBoost > 0
    val effBoostCap = maxOf(boostCap, currentBoost)

    VolumeSlider(
      volume,
      mpvVolume = mpvVolume ?: 100,
      range = 0..viewModel.maxVolume,
      boostRange = if (showBoost) 0..effBoostCap else null,
      displayAsPercentage = displayVolumeAsPercentage,
      isActive = isVolumeSliderInteracting,
      onVolumeChange = { newVol -> viewModel.changeVolumeTo(newVol) },
      onBoostVolumeChange = { newBoost -> viewModel.changeMPVVolumeTo(100 + newBoost) },
      onInteractionChange = { active ->
        isVolumeSliderInteracting = active
        if (active) viewModel.displayVolumeSlider()
      },
    )
  }
}

@Composable
private fun AudioABLoopOverlay(
  viewModel: PlayerViewModel,
  modifier: Modifier = Modifier,
) {
  val isABLoopExpanded by viewModel.isABLoopExpanded.collectAsState()
  val abLoopA by viewModel.abLoopA.collectAsState()
  val abLoopB by viewModel.abLoopB.collectAsState()

  AnimatedVisibility(
    visible = isABLoopExpanded,
    enter = fadeIn(tween(200)) + slideInHorizontally { it },
    exit  = fadeOut(tween(200)) + slideOutHorizontally { it },
    modifier = modifier,
  ) {
    val btnSize = 40.dp
    Surface(
      shape = MaterialTheme.shapes.extraLarge,
      color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
      modifier = Modifier.height(btnSize),
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 4.dp),
      ) {
        Surface(
          shape = CircleShape,
          color = if (abLoopA != null) MaterialTheme.colorScheme.tertiaryContainer else Color.Transparent,
          modifier = Modifier
            .height(btnSize - 4.dp).widthIn(min = btnSize - 4.dp)
            .clip(CircleShape).clickable { viewModel.setLoopA() },
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = if (abLoopA != null) viewModel.formatTimestamp(abLoopA!!) else "A",
              style = MaterialTheme.typography.labelLarge,
              color = if (abLoopA != null) MaterialTheme.colorScheme.onTertiaryContainer
                      else MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = if (abLoopA != null) 8.dp else 0.dp),
            )
          }
        }
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
          modifier = Modifier
            .size(btnSize - 4.dp).clip(CircleShape)
            .clickable { viewModel.clearABLoop(); viewModel.toggleABLoopExpanded() },
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Close, "Clear loop",
              tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
          }
        }
        Surface(
          shape = CircleShape,
          color = if (abLoopB != null) MaterialTheme.colorScheme.tertiaryContainer else Color.Transparent,
          modifier = Modifier
            .height(btnSize - 4.dp).widthIn(min = btnSize - 4.dp)
            .clip(CircleShape).clickable { viewModel.setLoopB() },
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = if (abLoopB != null) viewModel.formatTimestamp(abLoopB!!) else "B",
              style = MaterialTheme.typography.labelLarge,
              color = if (abLoopB != null) MaterialTheme.colorScheme.onTertiaryContainer
                      else MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = if (abLoopB != null) 8.dp else 0.dp),
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AudioPlayerDialogs(
  viewModel: PlayerViewModel,
  sheetShown: Sheets,
  onOpenSheet: (Sheets) -> Unit,
  panelShown: Panels,
  onOpenPanel: (Panels) -> Unit,
  showAddToPlaylistDialog: Boolean,
  onDismissAddToPlaylistDialog: () -> Unit,
  mediaTitle: String,
  artist: String?,
  currentPath: String?,
  duration: Int?,
) {
  val playerPrefs = koinInject<PlayerPreferences>()
  val speedPresets by playerPrefs.speedPresets.collectAsState()
  val playbackSpeed by MPVLib.propFloat["speed"].collectAsState()
  val sleepTimerTimeRemaining by viewModel.remainingTime.collectAsState()

  val isLoading by viewModel.isLoading.collectAsState()
  val showLoadingCircle by playerPrefs.showLoadingCircle.collectAsState()
  val isSpinnerVisible by viewModel.isSpinnerVisible.collectAsState()
  val showAudioProperties by viewModel.showAudioProperties.collectAsState()

  // ── Shared sheets (speed, playlist, sleep-timer, etc.) ────────────────────
  PlayerSheets(
    viewModel            = viewModel,
    sheetShown           = sheetShown,
    subtitles            = persistentListOf(),
    onAddSubtitle        = {},
    onToggleSubtitle     = {},
    isSubtitleSelected   = { false },
    onRemoveSubtitle     = {},
    audioTracks          = viewModel.audioTracks.collectAsState(persistentListOf()).value.toImmutableList(),
    onAddAudio           = viewModel::addAudio,
    onSelectAudio        = { viewModel.selectAudioTrack(it.id, it.title, it.lang) },
    chapter              = null,
    chapters             = persistentListOf(),
    onSeekToChapter      = {},
    decoder              = Decoder.AutoCopy,
    onUpdateDecoder      = {},
    speed                = playbackSpeed?.toFixed(2) ?: playerPrefs.defaultSpeed.get(),
    onSpeedChange        = { MPVLib.setPropertyFloat("speed", it.toFixed(2)) },
    onMakeDefaultSpeed   = { playerPrefs.defaultSpeed.set(it.toFixed(2)) },
    onAddSpeedPreset     = { playerPrefs.speedPresets += it.toFixed(2).toString() },
    onRemoveSpeedPreset  = { playerPrefs.speedPresets -= it.toFixed(2).toString() },
    onResetSpeedPresets  = playerPrefs.speedPresets::delete,
    speedPresets         = speedPresets.map { it.toFloat() }.sorted(),
    onResetDefaultSpeed  = {
      MPVLib.setPropertyFloat("speed", playerPrefs.defaultSpeed.deleteAndGet().toFixed(2))
    },
    sleepTimerTimeRemaining = sleepTimerTimeRemaining,
    onStartSleepTimer    = viewModel::startTimer,
    onOpenPanel          = onOpenPanel,
    onShowSheet          = onOpenSheet,
    onDismissRequest     = { onOpenSheet(Sheets.None) },
  )

  // Panels (EQ / audio delay)
  PlayerPanels(
    panelShown      = panelShown,
    onDismissRequest = { onOpenPanel(Panels.None) },
  )

  // ── Fullscreen loading overlay ──────────────────────────────────────────
  AnimatedVisibility(
    visible = isLoading && showLoadingCircle && isSpinnerVisible,
    enter = fadeIn(animationSpec = tween(150)),
    exit = fadeOut(animationSpec = tween(200)),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.85f)),
      contentAlignment = Alignment.Center,
    ) {
      LoadingIndicator(modifier = Modifier.size(96.dp))
    }
  }

  // Audio Properties sheet
  if (showAudioProperties) {
    AudioPropertiesSheet(path = currentPath, onDismiss = { viewModel.showAudioProperties.value = false })
  }

  // Add to Playlist dialog
  if (showAddToPlaylistDialog) {
    val resolvedPath = currentPath ?: ""
    val currentVideo = remember(resolvedPath, mediaTitle, artist, duration) {
      val uri = if (resolvedPath.isNotBlank()) resolvedPath.toUri() else android.net.Uri.EMPTY
      Video(
        id = 0L,
        title = mediaTitle,
        displayName = mediaTitle,
        path = resolvedPath,
        uri = uri,
        duration = (duration ?: 0).toLong() * 1000L,
        durationFormatted = "",
        size = 0L,
        sizeFormatted = "",
        dateModified = 0L,
        dateAdded = 0L,
        mimeType = "audio/*",
        bucketId = "",
        bucketDisplayName = "",
        width = 0,
        height = 0,
        fps = 0f,
        resolution = "",
        isAudio = true,
        artist = artist ?: "",
      )
    }
    AddToPlaylistDialog(
      isOpen = true,
      videos = listOf(currentVideo),
      onDismiss = onDismissAddToPlaylistDialog,
      onSuccess = onDismissAddToPlaylistDialog,
      isMusicContext = true,
    )
  }
}
