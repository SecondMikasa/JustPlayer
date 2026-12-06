package xyz.mpv.rex.ui.onboarding

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.ImageView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import xyz.mpv.rex.BuildConfig
import xyz.mpv.rex.R
import xyz.mpv.rex.preferences.AudioPreferences
import xyz.mpv.rex.ui.browser.cards.PlayingEqualizerIndicator
import xyz.mpv.rex.utils.permission.PermissionUtils
import kotlin.math.absoluteValue

// ---------------------------------------------------------------------------
// Data model
// ---------------------------------------------------------------------------

private enum class OnboardingPage(
  val tabLabel: String,
  val tabIcon: ImageVector,
) {
  NOTIFICATIONS("Alerts", Icons.Rounded.Notifications),
  STORAGE("Storage", Icons.Rounded.Folder),
  MICROPHONE("Visualizer", Icons.Rounded.GraphicEq),
}

private data class FeatureHighlight(
  val icon: ImageVector,
  val title: String,
  val subtitle: String,
)

// ---------------------------------------------------------------------------
// Root composable
// ---------------------------------------------------------------------------

/**
 * Full-screen Material 3 Expressive onboarding flow shown once at first launch.
 * Users can freely switch between all three tabs by swiping, tapping the top
 * pill switcher, or using the Back/Next navigation dock.
 *
 * @param onFinished Called when the user finishes or exits onboarding.
 */
@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val audioPreferences = koinInject<AudioPreferences>()
  val scope = rememberCoroutineScope()

  val pages = remember { OnboardingPage.entries }
  val pagerState = rememberPagerState(
    initialPage = 0,
    pageCount = { pages.size },
  )

  var resumeTick by remember { mutableIntStateOf(0) }
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        resumeTick++
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  // ---- Permission states (automatically synced on resume) ----
  val isScopedStorageBuild = remember { BuildConfig.SCOPED_STORAGE_ONLY }

  var notificationsGranted by remember(resumeTick) {
    mutableStateOf(hasNotificationPermission(context))
  }
  var storageGranted by remember(resumeTick) {
    mutableStateOf(hasStoragePermission(context, isScopedStorageBuild))
  }
  var microphoneGranted by remember(resumeTick) {
    mutableStateOf(hasMicrophonePermission(context))
  }

  var showStorageRequiredDialog by remember { mutableStateOf(false) }

  // ---- Permission launchers ----
  val notificationLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { isGranted ->
    notificationsGranted = isGranted
  }

  val storageSettingsLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.StartActivityForResult(),
  ) {
    storageGranted = hasStoragePermission(context, isScopedStorageBuild)
  }

  val legacyStorageLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { isGranted ->
    storageGranted = isGranted
  }

  val scopedStorageLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions(),
  ) { results ->
    storageGranted = results.values.all { it }
  }

  val microphoneLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { isGranted ->
    microphoneGranted = isGranted
    audioPreferences.audioReactiveVisualizer.set(isGranted)
  }

  fun scrollToPage(index: Int) {
    scope.launch {
      pagerState.animateScrollToPage(
        page = index.coerceIn(0, pages.lastIndex),
        animationSpec = spring(
          dampingRatio = Spring.DampingRatioNoBouncy,
          stiffness = Spring.StiffnessMediumLow,
        ),
      )
    }
  }

  fun attemptFinish() {
    if (storageGranted) {
      onFinished()
    } else {
      showStorageRequiredDialog = true
    }
  }

  BackHandler(enabled = pagerState.currentPage > 0) {
    scrollToPage(pagerState.currentPage - 1)
  }

  // ---- Theme-adaptive ambient tint per tab ----
  val cs = MaterialTheme.colorScheme
  val targetAmbientColor = when (pages[pagerState.currentPage]) {
    OnboardingPage.NOTIFICATIONS -> cs.primaryContainer
    OnboardingPage.STORAGE -> if (storageGranted) cs.primaryContainer else cs.secondaryContainer
    OnboardingPage.MICROPHONE -> cs.tertiaryContainer
  }
  val ambientColor by animateColorAsState(
    targetValue = targetAmbientColor,
    animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
    label = "onboardingAmbient",
  )

  Surface(
    modifier = Modifier.fillMaxSize(),
    color = cs.background,
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .drawBehind {
          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(
                ambientColor.copy(alpha = 0.24f),
                Color.Transparent,
              ),
              center = Offset(size.width * 0.5f, size.height * 0.18f),
              radius = size.width * 0.9f,
            ),
            center = Offset(size.width * 0.5f, size.height * 0.18f),
            radius = size.width * 0.9f,
          )
        },
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding(),
      ) {
        // ---- Top App Header ----
        OnboardingHeader(
          onSkipClick = { attemptFinish() },
        )

        // ---- Interactive Floating Pill Tab Bar (matches MainScreen's FloatingPillBottomBar) ----
        OnboardingPillTabBar(
          pages = pages,
          selectedIndex = pagerState.currentPage,
          grantedStates = listOf(notificationsGranted, storageGranted, microphoneGranted),
          onTabSelected = { index -> scrollToPage(index) },
          modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        )

        // ---- Swipeable Content Pager ----
        HorizontalPager(
          state = pagerState,
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
          beyondViewportPageCount = 2,
          userScrollEnabled = true,
        ) { pageIndex ->
          val pageOffset = ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction)
            .absoluteValue
            .coerceIn(0f, 1f)

          val pageModifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
              alpha = lerp(0.30f, 1f, 1f - pageOffset)
              val scale = lerp(0.94f, 1f, 1f - pageOffset)
              scaleX = scale
              scaleY = scale
            }

          when (pages[pageIndex]) {
            OnboardingPage.NOTIFICATIONS -> NotificationsOnboardingTab(
              granted = notificationsGranted,
              onRequestPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted) {
                  notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
              },
              modifier = pageModifier,
            )

            OnboardingPage.STORAGE -> StorageOnboardingTab(
              granted = storageGranted,
              isScopedStorageBuild = isScopedStorageBuild,
              onRequestPermission = {
                if (isScopedStorageBuild) {
                  scopedStorageLauncher.launch(PermissionUtils.getMediaLibraryPermissions().toTypedArray())
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                  try {
                    val intent = Intent(
                      Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                      Uri.parse("package:${context.packageName}"),
                    )
                    storageSettingsLauncher.launch(intent)
                  } catch (_: Exception) {
                    val fallbackIntent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                    storageSettingsLauncher.launch(fallbackIntent)
                  }
                } else {
                  legacyStorageLauncher.launch(PermissionUtils.getStoragePermission())
                }
              },
              modifier = pageModifier,
            )

            OnboardingPage.MICROPHONE -> MicrophoneOnboardingTab(
              granted = microphoneGranted,
              onRequestPermission = {
                if (!microphoneGranted) {
                  microphoneLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
              },
              modifier = pageModifier,
            )
          }
        }

        // ---- Bottom Navigation Dock (Free Back / Next / Get Started) ----
        OnboardingBottomDock(
          currentPage = pagerState.currentPage,
          totalPages = pages.size,
          onBack = { scrollToPage(pagerState.currentPage - 1) },
          onNext = { scrollToPage(pagerState.currentPage + 1) },
          onFinish = { attemptFinish() },
        )
      }
    }
  }

  // ---- Friendly storage confirmation dialog (never traps user) ----
  if (showStorageRequiredDialog) {
    AlertDialog(
      onDismissRequest = { showStorageRequiredDialog = false },
      icon = {
        Icon(
          imageVector = Icons.Rounded.Folder,
          contentDescription = null,
          tint = cs.primary,
        )
      },
      title = {
        Text(
          text = stringResource(R.string.storage_access_required),
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text = "JustPlayer needs storage access to scan and play your videos and music. You can grant it now or set it up later from the library.",
          style = MaterialTheme.typography.bodyMedium,
          color = cs.onSurfaceVariant,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showStorageRequiredDialog = false
            scrollToPage(OnboardingPage.STORAGE.ordinal)
          },
          shape = RoundedCornerShape(14.dp),
        ) {
          Text("Go to Storage")
        }
      },
      dismissButton = {
        TextButton(
          onClick = {
            showStorageRequiredDialog = false
            onFinished()
          },
        ) {
          Text("Continue Anyway")
        }
      },
      shape = RoundedCornerShape(24.dp),
    )
  }
}

// ---------------------------------------------------------------------------
// Top Header & Interactive Pill Tab Switcher
// ---------------------------------------------------------------------------

@Composable
private fun OnboardingHeader(
  onSkipClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      AndroidView(
        modifier = Modifier
          .size(30.dp)
          .clip(RoundedCornerShape(8.dp)),
        factory = { ctx ->
          ImageView(ctx).apply {
            setImageResource(R.mipmap.ic_launcher)
          }
        },
      )
      Text(
        text = "JustPlayer",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.primary,
      )
    }

    TextButton(
      onClick = onSkipClick,
      shape = RoundedCornerShape(14.dp),
    ) {
      Text(
        text = "Skip",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun OnboardingPillTabBar(
  pages: List<OnboardingPage>,
  selectedIndex: Int,
  grantedStates: List<Boolean>,
  onTabSelected: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .widthIn(max = 420.dp)
      .fillMaxWidth(),
    shape = RoundedCornerShape(36.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
    tonalElevation = 4.dp,
    shadowElevation = 4.dp,
    border = BorderStroke(
      width = 1.dp,
      color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      pages.forEachIndexed { index, page ->
        val isSelected = selectedIndex == index
        val isGranted = grantedStates.getOrElse(index) { false }

        val animatedBgColor by animateColorAsState(
          targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
          animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
          label = "onboardingTabBg",
        )
        val contentColor by animateColorAsState(
          targetValue = if (isSelected) {
            MaterialTheme.colorScheme.onPrimary
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
          },
          animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
          label = "onboardingTabContent",
        )

        Box(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(28.dp))
            .background(animatedBgColor)
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = ripple(bounded = true),
              onClick = { onTabSelected(index) },
            )
            .padding(horizontal = 8.dp, vertical = 10.dp),
          contentAlignment = Alignment.Center,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = if (isGranted) Icons.Rounded.CheckCircle else page.tabIcon,
              contentDescription = page.tabLabel,
              tint = if (isGranted && !isSelected) MaterialTheme.colorScheme.primary else contentColor,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = page.tabLabel,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
              color = contentColor,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

// ---------------------------------------------------------------------------
// Individual Tabs
// ---------------------------------------------------------------------------

@Composable
private fun NotificationsOnboardingTab(
  granted: Boolean,
  onRequestPermission: () -> Unit,
  modifier: Modifier = Modifier,
) {
  OnboardingTabContent(
    modifier = modifier,
    icon = Icons.Rounded.NotificationsActive,
    containerColor = MaterialTheme.colorScheme.primaryContainer,
    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    badgeLabel = if (granted) "Granted" else "Optional",
    isRequired = false,
    granted = granted,
    title = "Stay in the Loop",
    subtitle = "Keep playback controls and timers right where you can reach them.",
    highlights = listOf(
      FeatureHighlight(
        icon = Icons.Rounded.PlayCircle,
        title = "Lock-screen & media controls",
        subtitle = "Play, pause, or skip tracks from your notification shade",
      ),
      FeatureHighlight(
        icon = Icons.Rounded.Alarm,
        title = "Sleep timer alerts",
        subtitle = "Know when playback is scheduled to fade out",
      ),
    ),
    primaryLabel = if (granted) "Notifications Allowed" else "Allow Notifications",
    onPrimaryClick = onRequestPermission,
  )
}

@Composable
private fun StorageOnboardingTab(
  granted: Boolean,
  isScopedStorageBuild: Boolean,
  onRequestPermission: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showExplanationDialog by remember { mutableStateOf(false) }

  OnboardingTabContent(
    modifier = modifier,
    icon = Icons.Rounded.Folder,
    containerColor = if (granted) {
      MaterialTheme.colorScheme.primaryContainer
    } else {
      MaterialTheme.colorScheme.secondaryContainer
    },
    contentColor = if (granted) {
      MaterialTheme.colorScheme.onPrimaryContainer
    } else {
      MaterialTheme.colorScheme.onSecondaryContainer
    },
    badgeLabel = if (granted) "Granted" else "Required",
    isRequired = true,
    granted = granted,
    title = stringResource(R.string.storage_access_required),
    subtitle = if (isScopedStorageBuild) {
      "Allow media access so JustPlayer can scan your videos and audio library."
    } else {
      "Grant All Files access to browse folders, videos, music, and external subtitles."
    },
    highlights = listOf(
      FeatureHighlight(
        icon = Icons.Rounded.VideoLibrary,
        title = "Instant media discovery",
        subtitle = "Automatically finds video folders and audio tracks on your device",
      ),
      FeatureHighlight(
        icon = Icons.Rounded.Subtitles,
        title = "Subtitles & file management",
        subtitle = "Load external .srt/.ass files, rename, or organize folders",
      ),
    ),
    primaryLabel = if (granted) "Storage Access Granted" else stringResource(R.string.allow_access),
    onPrimaryClick = onRequestPermission,
    secondaryAction = {
      TextButton(
        onClick = { showExplanationDialog = true },
        shape = RoundedCornerShape(12.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.Info,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = stringResource(R.string.why_do_i_see_this),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    },
  )

  if (showExplanationDialog) {
    StorageExplanationDialog(
      isPlayStoreBuild = isScopedStorageBuild,
      onDismiss = { showExplanationDialog = false },
    )
  }
}

@Composable
private fun MicrophoneOnboardingTab(
  granted: Boolean,
  onRequestPermission: () -> Unit,
  modifier: Modifier = Modifier,
) {
  OnboardingTabContent(
    modifier = modifier,
    icon = Icons.Rounded.Mic,
    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    badgeLabel = if (granted) "Granted" else "Optional",
    isRequired = false,
    granted = granted,
    title = "Make Music Come Alive",
    subtitle = "Let the built-in music visualizer pulse and react to your songs in real time.",
    heroOverlay = {
      // Live mini equalizer preview matching MusicLibrary / Player cards
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        tonalElevation = 2.dp,
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(4.dp),
      ) {
        PlayingEqualizerIndicator(
          isPaused = false,
          color = MaterialTheme.colorScheme.tertiary,
          height = 18.dp,
          barWidth = 3.dp,
          barSpacing = 2.dp,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
        )
      }
    },
    highlights = listOf(
      FeatureHighlight(
        icon = Icons.Rounded.Equalizer,
        title = "Real-time beat reaction",
        subtitle = "Radial spectrum and equalizer bars move with every beat",
      ),
      FeatureHighlight(
        icon = Icons.Rounded.LibraryMusic,
        title = "Processed strictly on-device",
        subtitle = "Audio amplitude is read locally and never recorded or saved",
      ),
    ),
    primaryLabel = if (granted) "Live Visualizer Enabled" else "Allow Microphone",
    onPrimaryClick = onRequestPermission,
  )
}

// ---------------------------------------------------------------------------
// Shared Material 3 Expressive Page Layout
// ---------------------------------------------------------------------------

@Composable
private fun OnboardingTabContent(
  icon: ImageVector,
  containerColor: Color,
  contentColor: Color,
  badgeLabel: String,
  isRequired: Boolean,
  granted: Boolean,
  title: String,
  subtitle: String,
  highlights: List<FeatureHighlight>,
  primaryLabel: String,
  onPrimaryClick: () -> Unit,
  modifier: Modifier = Modifier,
  heroOverlay: (@Composable androidx.compose.foundation.layout.BoxScope.() -> Unit)? = null,
  secondaryAction: (@Composable () -> Unit)? = null,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "onboarding_hero")
  val breathingScale by infiniteTransition.animateFloat(
    initialValue = 1f,
    targetValue = 1.05f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "heroBreathing",
  )

  val grantBounceScale by animateFloatAsState(
    targetValue = if (granted) 1.04f else 1f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessLow,
    ),
    label = "grantBounce",
  )

  val animatedHeroColor by animateColorAsState(
    targetValue = if (granted) MaterialTheme.colorScheme.primaryContainer else containerColor,
    animationSpec = tween(350),
    label = "heroColor",
  )
  val animatedHeroTint by animateColorAsState(
    targetValue = if (granted) MaterialTheme.colorScheme.onPrimaryContainer else contentColor,
    animationSpec = tween(350),
    label = "heroTint",
  )

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 24.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Spacer(modifier = Modifier.height(8.dp))

    // ---- Expressive Hero Icon Surface ----
    Box(
      modifier = Modifier
        .size(124.dp)
        .scale(if (granted) grantBounceScale else breathingScale),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        modifier = Modifier.size(108.dp),
        shape = RoundedCornerShape(32.dp),
        color = animatedHeroColor,
        tonalElevation = 4.dp,
        shadowElevation = 2.dp,
      ) {
        Box(contentAlignment = Alignment.Center) {
          AnimatedContent(
            targetState = granted,
            transitionSpec = {
              (scaleIn(tween(320, easing = EaseOutBack)) + fadeIn(tween(260))) togetherWith
                (scaleOut(tween(180)) + fadeOut(tween(180)))
            },
            label = "heroIconTransition",
          ) { isGranted ->
            Icon(
              imageVector = if (isGranted) Icons.Rounded.CheckCircle else icon,
              contentDescription = null,
              tint = animatedHeroTint,
              modifier = Modifier.size(50.dp),
            )
          }
        }
      }

      heroOverlay?.invoke(this)
    }

    Spacer(modifier = Modifier.height(16.dp))

    // ---- Status Pill ----
    AnimatedContent(
      targetState = granted,
      transitionSpec = {
        (fadeIn(tween(240)) + scaleIn(initialScale = 0.92f, animationSpec = tween(240))) togetherWith
          fadeOut(tween(160))
      },
      label = "statusBadge",
    ) { isGranted ->
      val pillContainer = when {
        isGranted -> MaterialTheme.colorScheme.primaryContainer
        isRequired -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
      }
      val pillText = when {
        isGranted -> MaterialTheme.colorScheme.onPrimaryContainer
        isRequired -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
      }
      Surface(
        shape = CircleShape,
        color = pillContainer,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          if (isGranted) {
            Icon(
              imageVector = Icons.Rounded.Check,
              contentDescription = null,
              tint = pillText,
              modifier = Modifier.size(14.dp),
            )
          }
          Text(
            text = badgeLabel,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = pillText,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // ---- Title & Subtitle ----
    Text(
      text = title,
      style = MaterialTheme.typography.headlineSmall,
      fontWeight = FontWeight.ExtraBold,
      textAlign = TextAlign.Center,
      color = MaterialTheme.colorScheme.onBackground,
    )

    Spacer(modifier = Modifier.height(8.dp))

    Text(
      text = subtitle,
      style = MaterialTheme.typography.bodyMedium,
      textAlign = TextAlign.Center,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(horizontal = 8.dp),
    )

    Spacer(modifier = Modifier.height(20.dp))

    // ---- Structured Feature Card (matches PreferencesCard style) ----
    Surface(
      modifier = Modifier
        .widthIn(max = 480.dp)
        .fillMaxWidth(),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surfaceContainer,
      tonalElevation = 1.dp,
      border = BorderStroke(
        width = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
      ),
    ) {
      Column(
        modifier = Modifier.padding(vertical = 6.dp),
      ) {
        highlights.forEachIndexed { idx, item ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              modifier = Modifier.size(40.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = item.icon,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          if (idx < highlights.lastIndex) {
            HorizontalDivider(
              modifier = Modifier.padding(horizontal = 18.dp),
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(20.dp))

    // ---- Primary Permission Action ----
    Box(
      modifier = Modifier
        .widthIn(max = 480.dp)
        .fillMaxWidth(),
    ) {
      if (granted) {
        FilledTonalButton(
          onClick = onPrimaryClick,
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
          shape = RoundedCornerShape(18.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = primaryLabel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
        }
      } else {
        Button(
          onClick = onPrimaryClick,
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
          shape = RoundedCornerShape(18.dp),
        ) {
          Text(
            text = primaryLabel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }

    if (secondaryAction != null) {
      Spacer(modifier = Modifier.height(6.dp))
      secondaryAction()
    }

    Spacer(modifier = Modifier.height(8.dp))
  }
}

// ---------------------------------------------------------------------------
// Bottom Navigation Dock
// ---------------------------------------------------------------------------

@Composable
private fun OnboardingBottomDock(
  currentPage: Int,
  totalPages: Int,
  onBack: () -> Unit,
  onNext: () -> Unit,
  onFinish: () -> Unit,
) {
  val isFirstPage = currentPage == 0
  val isLastPage = currentPage == totalPages - 1

  Surface(
    modifier = Modifier.fillMaxWidth(),
    color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.9f),
    tonalElevation = 2.dp,
  ) {
    Column {
      HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
      )
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        // Back button (smoothly appears on pages 2 & 3)
        AnimatedVisibility(
          visible = !isFirstPage,
          enter = fadeIn(tween(220)) + expandHorizontally(tween(220)),
          exit = fadeOut(tween(180)) + shrinkHorizontally(tween(180)),
        ) {
          OutlinedButton(
            onClick = onBack,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.height(48.dp),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "Back",
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Back",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }

        if (isFirstPage) {
          Text(
            text = "Step ${currentPage + 1} of $totalPages",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        // Next / Get Started button
        AnimatedContent(
          targetState = isLastPage,
          transitionSpec = {
            (fadeIn(tween(220)) + scaleIn(initialScale = 0.94f, animationSpec = tween(220))) togetherWith
              (fadeOut(tween(160)) + scaleOut(targetScale = 0.94f, animationSpec = tween(160)))
          },
          label = "dockPrimaryCta",
        ) { last ->
          if (last) {
            Button(
              onClick = onFinish,
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.height(48.dp),
            ) {
              Text(
                text = "Get Started",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
              )
              Spacer(modifier = Modifier.width(6.dp))
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
            }
          } else {
            FilledTonalButton(
              onClick = onNext,
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.height(48.dp),
            ) {
              Text(
                text = "Next",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
              )
              Spacer(modifier = Modifier.width(6.dp))
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }
  }
}

// ---------------------------------------------------------------------------
// Storage Explanation Dialog (consistent with PermissionDeniedState)
// ---------------------------------------------------------------------------

@Suppress("DEPRECATION")
@Composable
private fun StorageExplanationDialog(
  isPlayStoreBuild: Boolean,
  onDismiss: () -> Unit,
) {
  val uriHandler = LocalUriHandler.current
  val githubUrl = "https://github.com/SecondMikasa/JustPlayer"

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Outlined.Info,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
    },
    title = {
      Text(
        text = stringResource(R.string.why_this_permission_is_needed),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        modifier = Modifier
          .heightIn(max = 400.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (isPlayStoreBuild) {
          Text(
            text = stringResource(R.string.permission_explanation_playstore_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              stringResource(R.string.permission_explanation_tiramisu_plus)
            } else {
              stringResource(R.string.permission_explanation_pre_tiramisu)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = stringResource(R.string.permission_used_exclusively_for),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
          )
          Text(
            text = stringResource(R.string.permission_usage_bullet_list),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          Text(
            text = stringResource(R.string.permission_explanation_standard_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = stringResource(R.string.permission_security_policy_change),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = stringResource(R.string.permission_privacy_assurance_standard),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Text(
          text = stringResource(R.string.opensource_github_notice),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        val annotatedString = buildAnnotatedString {
          pushStringAnnotation(tag = "URL", annotation = githubUrl)
          withStyle(
            style = SpanStyle(
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Medium,
              textDecoration = TextDecoration.Underline,
            ),
          ) {
            append(githubUrl)
          }
          pop()
        }

        ClickableText(
          text = annotatedString,
          style = MaterialTheme.typography.bodyMedium,
          onClick = { offset ->
            annotatedString
              .getStringAnnotations(tag = "URL", start = offset, end = offset)
              .firstOrNull()
              ?.let { uriHandler.openUri(it.item) }
          },
        )

        Text(
          text = stringResource(R.string.privacy_assurance_final),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = FontWeight.Medium,
        )
      }
    },
    confirmButton = {
      FilledTonalButton(
        onClick = onDismiss,
        shape = RoundedCornerShape(12.dp),
      ) {
        Text(stringResource(R.string.got_it))
      }
    },
    shape = RoundedCornerShape(24.dp),
  )
}

// ---------------------------------------------------------------------------
// Permission helpers
// ---------------------------------------------------------------------------

private fun hasNotificationPermission(context: android.content.Context): Boolean =
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.POST_NOTIFICATIONS,
    ) == PackageManager.PERMISSION_GRANTED
  } else {
    true
  }

private fun hasStoragePermission(
  context: android.content.Context,
  isScopedStorageBuild: Boolean,
): Boolean =
  if (isScopedStorageBuild) {
    PermissionUtils.getMediaLibraryPermissions().all { perm ->
      ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
    }
  } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
    Environment.isExternalStorageManager()
  } else {
    ContextCompat.checkSelfPermission(
      context,
      PermissionUtils.getStoragePermission(),
    ) == PackageManager.PERMISSION_GRANTED
  }

private fun hasMicrophonePermission(context: android.content.Context): Boolean =
  ContextCompat.checkSelfPermission(
    context,
    Manifest.permission.RECORD_AUDIO,
  ) == PackageManager.PERMISSION_GRANTED
