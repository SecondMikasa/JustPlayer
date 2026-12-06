package xyz.mpv.rex.ui.player.controls.components.sheets

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOn
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.ShuffleOn
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.draw.alpha
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import xyz.mpv.rex.R
import xyz.mpv.rex.domain.anime4k.Anime4KManager
import xyz.mpv.rex.preferences.AdvancedPreferences
import xyz.mpv.rex.preferences.AppearancePreferences
import xyz.mpv.rex.preferences.AudioPreferences
import xyz.mpv.rex.preferences.DecoderPreferences
import xyz.mpv.rex.preferences.GesturePreferences
import xyz.mpv.rex.preferences.PlayerButton
import xyz.mpv.rex.preferences.PlayerPreferences
import xyz.mpv.rex.preferences.audioPlayerButtons
import xyz.mpv.rex.preferences.getPlayerButtonLabel
import xyz.mpv.rex.preferences.preference.collectAsState
import xyz.mpv.rex.presentation.components.PlayerSheet
import xyz.mpv.rex.ui.preferences.components.SwitchPreference
import xyz.mpv.rex.ui.player.Panels
import xyz.mpv.rex.ui.player.PlayerActivity
import xyz.mpv.rex.ui.player.PlayerViewModel
import xyz.mpv.rex.ui.player.Sheets
import xyz.mpv.rex.ui.player.controls.RenderPlayerButton
import xyz.mpv.rex.ui.theme.spacing
import xyz.mpv.rex.ui.player.PlayerOrientation
import `is`.xyz.mpv.*
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MoreSheet(
  remainingTime: Int,
  onStartTimer: (Int) -> Unit,
  onDismissRequest: () -> Unit,
  onEnterFiltersPanel: () -> Unit,
  onAnime4KChanged: () -> Unit = {},
  viewModel: PlayerViewModel,
  onShowSheet: (Sheets) -> Unit,
  modifier: Modifier = Modifier,
) {
  val isAudioMedia by viewModel.isAudioMedia.collectAsState()
  val lastTab by viewModel.lastMoreSheetTab.collectAsState()
  val tabCount = if (isAudioMedia) 3 else 5
  val pagerState = rememberPagerState(initialPage = lastTab.coerceIn(0, tabCount - 1)) { tabCount }
  val scope = rememberCoroutineScope()
  val configuration = LocalConfiguration.current

  // Persist tab change
  LaunchedEffect(pagerState) {
    snapshotFlow { pagerState.currentPage }.collect {
      viewModel.lastMoreSheetTab.value = it
    }
  }

  val tabs = if (isAudioMedia) {
    listOf(
      stringResource(R.string.player_sheets_tab_controls),
      stringResource(R.string.player_sheets_tab_aesthetics),
      stringResource(R.string.player_sheets_tab_settings),
    )
  } else {
    listOf(
      stringResource(R.string.player_sheets_tab_controls),
      stringResource(R.string.player_sheets_tab_aesthetics),
      stringResource(R.string.player_sheets_tab_gestures),
      stringResource(R.string.player_sheets_tab_settings),
      stringResource(R.string.player_sheets_tab_interaction),
    )
  }

  PlayerSheet(
    onDismissRequest = onDismissRequest,
    modifier = modifier,
    customMaxHeight = if (isAudioMedia) (configuration.screenHeightDp.dp * 0.72f) else null,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .animateContentSize(animationSpec = tween(durationMillis = 300))
    ) {
      if (isAudioMedia) {
        PrimaryTabRow(
          selectedTabIndex = pagerState.currentPage,
          containerColor = Color.Transparent,
          contentColor = MaterialTheme.colorScheme.primary,
          divider = {},
          modifier = Modifier.padding(horizontal = 8.dp)
        ) {
          tabs.forEachIndexed { index, title ->
            Tab(
              selected = pagerState.currentPage == index,
              onClick = { 
                scope.launch { pagerState.animateScrollToPage(index) }
              },
              selectedContentColor = MaterialTheme.colorScheme.primary,
              unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.height(44.dp).padding(horizontal = 2.dp),
              text = {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Icon(
                    imageVector = when (index) {
                      0 -> Icons.Default.Widgets
                      1 -> Icons.Default.Palette
                      else -> Icons.Default.Settings
                    },
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                  )
                  Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (pagerState.currentPage == index) FontWeight.Bold else FontWeight.Medium
                  )
                }
              }
            )
          }
        }
      } else {
        PrimaryScrollableTabRow(
          selectedTabIndex = pagerState.currentPage,
          containerColor = Color.Transparent,
          contentColor = MaterialTheme.colorScheme.primary,
          edgePadding = 12.dp,
          divider = {}
        ) {
          tabs.forEachIndexed { index, title ->
            Tab(
              selected = pagerState.currentPage == index,
              onClick = { 
                scope.launch { pagerState.animateScrollToPage(index) }
              },
              selectedContentColor = MaterialTheme.colorScheme.primary,
              unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.height(44.dp).padding(horizontal = 4.dp),
              text = {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Icon(
                    imageVector = when (index) {
                      0 -> Icons.Default.Widgets
                      1 -> Icons.Default.Palette
                      2 -> Icons.Default.TouchApp
                      3 -> Icons.Default.Settings
                      else -> Icons.Default.Tune
                    },
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                  )
                  Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (pagerState.currentPage == index) FontWeight.Bold else FontWeight.Medium
                  )
                }
              }
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(MaterialTheme.spacing.medium))

      HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
      ) { page ->
        if (isAudioMedia) {
          when (page) {
            0 -> ControlsTab(
              viewModel = viewModel,
              onDismissRequest = onDismissRequest,
              onShowSheet = onShowSheet
            )
            1 -> AestheticsTab()
            2 -> AudioSettingsTab()
          }
        } else {
          when (page) {
            0 -> ControlsTab(
              viewModel = viewModel,
              onDismissRequest = onDismissRequest,
              onShowSheet = onShowSheet
            )
            1 -> AestheticsTab()
            2 -> GesturesTab(isAudioMedia = false)
            3 -> SettingsTab(
              remainingTime = remainingTime,
              onStartTimer = onStartTimer,
              onEnterFiltersPanel = onEnterFiltersPanel,
              onAnime4KChanged = onAnime4KChanged,
              onDismissRequest = onDismissRequest,
              onShowSheet = onShowSheet,
            )
            4 -> InteractionTab(isAudioMedia = false)
          }
        }
      }

      Spacer(modifier = Modifier.height(MaterialTheme.spacing.medium))
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsTab(
  remainingTime: Int,
  onStartTimer: (Int) -> Unit,
  onEnterFiltersPanel: () -> Unit,
  onAnime4KChanged: () -> Unit,
  onDismissRequest: () -> Unit,
  onShowSheet: (Sheets) -> Unit,
) {
  val advancedPreferences = koinInject<AdvancedPreferences>()
  val decoderPreferences = koinInject<DecoderPreferences>()
  val anime4kManager = koinInject<Anime4KManager>()
  val statisticsPage by advancedPreferences.enabledStatisticsPage.collectAsState()

  val enableAnime4K by decoderPreferences.enableAnime4K.collectAsState()
  val anime4kMode by decoderPreferences.anime4kMode.collectAsState()
  val anime4kQuality by decoderPreferences.anime4kQuality.collectAsState()
  val gpuNext by decoderPreferences.gpuNext.collectAsState()
  val useVulkan by decoderPreferences.useVulkan.collectAsState()

  val scope = rememberCoroutineScope()
  val activity = LocalContext.current as PlayerActivity

  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .padding(horizontal = MaterialTheme.spacing.medium)
        .verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
  ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(id = R.string.player_sheets_more_title),
          style = MaterialTheme.typography.titleLarge,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TextButton(onClick = { onShowSheet(Sheets.SleepTimer) }) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
            ) {
              Icon(imageVector = Icons.Outlined.Timer, contentDescription = null)
              Text(
                text =
                  if (remainingTime == 0) {
                    stringResource(R.string.timer_title)
                  } else {
                    stringResource(
                      R.string.timer_remaining,
                      DateUtils.formatElapsedTime(remainingTime.toLong()),
                    )
                  },
              )
            }
          }
          TextButton(onClick = onEnterFiltersPanel) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
            ) {
              Icon(imageVector = Icons.Default.Tune, contentDescription = null)
              Text(text = stringResource(id = R.string.player_sheets_filters_title))
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(MaterialTheme.spacing.extraSmall))

      Text(
        text = stringResource(R.string.player_sheets_stats_page_title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary
      )
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
      ) {
        items(6) { page ->
          FilterChip(
            label = {
              Text(
                stringResource(
                  if (page ==
                    0
                  ) {
                    R.string.player_sheets_tracks_off
                  } else {
                    R.string.player_sheets_stats_page_chip
                  },
                  page,
                ),
              )
            },
            onClick = {
              if ((page == 0) xor (statisticsPage == 0)) MPVLib.command("script-binding", "stats/display-stats-toggle")
              if (page != 0) MPVLib.command("script-binding", "stats/display-page-$page")
              advancedPreferences.enabledStatisticsPage.set(page)
            },
            selected = statisticsPage == page,
            leadingIcon = null,
          )
        }
      }

      // Shaders Controls
      if (enableAnime4K && (!gpuNext || useVulkan)) {
        // Auto-detect resolution to disable for 4K+
        val width = MPVLib.getPropertyInt("video-params/w") ?: 0
        val height = MPVLib.getPropertyInt("video-params/h") ?: 0
        val isHighRes = width >= 3840 || height >= 2160

        // Presets (Mode) - Now on Top
        Text(
            text = stringResource(R.string.anime4k_mode_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )

        if (isHighRes) {
            Text(
                text = stringResource(R.string.anime4k_not_available_high_res),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
        ) {
          items(Anime4KManager.Mode.entries) { mode ->
            FilterChip(
              label = { Text(stringResource(mode.titleRes)) },
              selected = anime4kMode == mode.name,
              enabled = !isHighRes,
              leadingIcon = null,
              onClick = {
                decoderPreferences.anime4kMode.set(mode.name)

                // Apply shaders immediately (runtime change)
                scope.launch(Dispatchers.IO) {
                  runCatching {
                    val qualityStr = decoderPreferences.anime4kQuality.get()
                    val quality = try {
                      Anime4KManager.Quality.valueOf(qualityStr)
                    } catch (e: IllegalArgumentException) {
                      Anime4KManager.Quality.BALANCED
                    }
                    val currentMode = try {
                        Anime4KManager.Mode.valueOf(mode.name)
                    } catch (e: IllegalArgumentException) {
                        Anime4KManager.Mode.OFF
                    }

                    val shaderChain = anime4kManager.getShaderChain(currentMode, quality)

                    // Use setPropertyString for runtime changes
                    MPVLib.setPropertyString("glsl-shaders", if (shaderChain.isNotEmpty()) shaderChain else "")
                    // Restart ambient mode if it was ON (Anime4K reset wiped it)
                    onAnime4KChanged()
                  }
                }
              }
            )
          }
        }

        Text(
            text = stringResource(R.string.anime4k_quality_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
        ) {
          items(Anime4KManager.Quality.entries) { quality ->
             FilterChip(
              label = { Text(stringResource(quality.titleRes)) },
              selected = anime4kQuality == quality.name,
              enabled = anime4kMode != "OFF" && !isHighRes,
              leadingIcon = null,
              onClick = {
                decoderPreferences.anime4kQuality.set(quality.name)

                // Apply shaders immediately (runtime change)
                scope.launch(Dispatchers.IO) {
                  runCatching {
                    val modeStr = decoderPreferences.anime4kMode.get()
                    val modeEnum = try {
                      Anime4KManager.Mode.valueOf(modeStr)
                    } catch (e: IllegalArgumentException) {
                      Anime4KManager.Mode.OFF
                    }
                    val currentQuality = try {
                        Anime4KManager.Quality.valueOf(quality.name)
                    } catch (e: IllegalArgumentException) {
                        Anime4KManager.Quality.BALANCED
                    }

                    val shaderChain = anime4kManager.getShaderChain(modeEnum, currentQuality)

                    // Use setPropertyString for runtime changes
                    MPVLib.setPropertyString("glsl-shaders", if (shaderChain.isNotEmpty()) shaderChain else "")
                    // Restart ambient mode if it was ON (Anime4K reset wiped it)
                    onAnime4KChanged()
                  }
                }
              }
            )
          }
        }
      }
  }
}

@Composable
fun ControlsTab(
  viewModel: PlayerViewModel,
  onDismissRequest: () -> Unit,
  onShowSheet: (Sheets) -> Unit,
) {
  val appearancePreferences = koinInject<AppearancePreferences>()
  val playerPreferences = koinInject<PlayerPreferences>()
  val isAudioMedia by viewModel.isAudioMedia.collectAsState()

  if (isAudioMedia) {
    AudioControlsContent(
      viewModel = viewModel,
      appearancePreferences = appearancePreferences,
      playerPreferences = playerPreferences,
      onDismissRequest = onDismissRequest,
      onShowSheet = onShowSheet,
    )
    return
  }

  val topRightControlsPref by appearancePreferences.topRightControls.collectAsState()
  val bottomRightControlsPref by appearancePreferences.bottomRightControls.collectAsState()
  val bottomLeftControlsPref by appearancePreferences.bottomLeftControls.collectAsState()
  val portraitBottomControlsPref by appearancePreferences.portraitBottomControls.collectAsState()
  val moreSheetControlsPref by appearancePreferences.moreSheetControls.collectAsState()

  val bottomControlsBelowSeekbar by playerPreferences.bottomControlsBelowSeekbar.collectAsState()
  val showControlsOnPlay by playerPreferences.showControlsOnPlay.collectAsState()

  val configuration = LocalConfiguration.current
  val isPortrait = configuration.orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT

  // Data needed for visibility checks
  val chapters by viewModel.chapters.collectAsState(persistentListOf())
  val playlist by viewModel.playlistManager.playlist.collectAsState(emptyList())
  val hasPlaylistSupport = playlist.size > 1

  // 1. Determine what's on screen (to hide from sheet)
  val visibleOnScreen = remember(
      isPortrait,
      topRightControlsPref,
      bottomRightControlsPref,
      bottomLeftControlsPref,
      portraitBottomControlsPref,
      chapters,
      hasPlaylistSupport
  ) {
      val visible = mutableSetOf<PlayerButton>()
      if (isPortrait) {
          val allPortrait = appearancePreferences.parseButtons(portraitBottomControlsPref, mutableSetOf())
          val visibleInRow = allPortrait.filter { button ->
              when (button) {
                  PlayerButton.BOOKMARKS_CHAPTERS -> chapters.isNotEmpty()
                  PlayerButton.SHUFFLE -> hasPlaylistSupport
                  PlayerButton.CURRENT_CHAPTER -> false
                  PlayerButton.NONE -> false
                  else -> true
              }
          }
          visible.addAll(visibleInRow)
      } else {
          // In landscape, add buttons that are actually configured in each position,
          // but apply functional filters (e.g. BOOKMARKS_CHAPTERS only if chapters exist)
          val allLandscape = buildList {
              addAll(appearancePreferences.parseButtons(topRightControlsPref, mutableSetOf()))
              addAll(appearancePreferences.parseButtons(bottomRightControlsPref, mutableSetOf()))
              addAll(appearancePreferences.parseButtons(bottomLeftControlsPref, mutableSetOf()))
          }
          val filteredLandscape = allLandscape.filter { button ->
              when (button) {
                  PlayerButton.BOOKMARKS_CHAPTERS -> chapters.isNotEmpty()
                  PlayerButton.SHUFFLE -> hasPlaylistSupport
                  PlayerButton.CURRENT_CHAPTER -> chapters.isNotEmpty()
                  PlayerButton.NONE -> false
                  else -> true
              }
          }
          visible.addAll(filteredLandscape)
      }
      // If either chapter button is visible on screen, consider both as visible so chapters don't duplicate
      if (visible.contains(PlayerButton.BOOKMARKS_CHAPTERS) || visible.contains(PlayerButton.CURRENT_CHAPTER)) {
          visible.add(PlayerButton.BOOKMARKS_CHAPTERS)
          visible.add(PlayerButton.CURRENT_CHAPTER)
      }
      // Always exclude these from the dynamic sheet calculations as they are static or special
      visible.add(PlayerButton.BACK_ARROW)
      visible.add(PlayerButton.VIDEO_TITLE)
      visible.add(PlayerButton.MORE_OPTIONS)
      visible
  }

  // 2. Calculate the dynamic list of buttons for the sheet
  val buttons = remember(moreSheetControlsPref, visibleOnScreen, chapters, hasPlaylistSupport) {
      // Start with buttons the user explicitly wants in the More Sheet (respect order)
      val userOrderedMoreButtons = appearancePreferences.parseButtons(moreSheetControlsPref, mutableSetOf())

      // Calculate "Orphaned" buttons: items in ALL buttons that are NOT on screen AND NOT in the More Sheet pref
      val allAvailable = xyz.mpv.rex.preferences.allPlayerButtons
      val orphanedButtons = allAvailable.filter { it !in visibleOnScreen && it !in userOrderedMoreButtons }

      // Combine them: User Order first, then the rest
      (userOrderedMoreButtons + orphanedButtons).filter { button ->
          // Don't show if already visible on screen
          if (visibleOnScreen.contains(button)) return@filter false

          // Functional filters (don't show buttons that can't work)
          when (button) {
              PlayerButton.SHUFFLE -> hasPlaylistSupport
              PlayerButton.BOOKMARKS_CHAPTERS -> hasPlaylistSupport || chapters.isNotEmpty()
              PlayerButton.CURRENT_CHAPTER -> chapters.isNotEmpty()
              PlayerButton.AB_LOOP -> true // Always show in more sheet if missing from UI
              else -> true
          }
      }
  }

  val currentChapter by MPVLib.propInt["chapter"].collectAsState(0)
  val playbackSpeed by MPVLib.propFloat["speed"].collectAsState(1f)
  val isSpeedNonOne by remember(playbackSpeed) {
    derivedStateOf { abs((playbackSpeed ?: 1f) - 1f) > 0.001f }
  }
  val currentZoom by viewModel.videoZoom.collectAsState()
  val aspect by viewModel.videoAspect.collectAsState()

  val activity = LocalContext.current as PlayerActivity
  val mpvDecoder by MPVLib.propString["hwdec-current"].collectAsState("")
  val decoder by remember { derivedStateOf { xyz.mpv.rex.ui.player.Decoder.getDecoderFromValue(mpvDecoder ?: "auto") } }

  val mediaTitle by remember(activity) {
      derivedStateOf {
          val title = activity.getTitleForControls()
          if (title.startsWith("http://") || title.startsWith("https://") || title.contains(".m3u8") || title.contains(".m3u")) {
              val raw = MPVLib.getPropertyString("media-title")
              if (raw != null && raw.isNotBlank() && !raw.startsWith("http://") && !raw.startsWith("https://") && !raw.contains(".m3u8") && !raw.contains(".m3u")) {
                  raw
              } else {
                  title
              }
          } else {
              title
          }
      }
  }

  Column(
      modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = MaterialTheme.spacing.medium)
          .verticalScroll(rememberScrollState())
  ) {
      Text(
          text = stringResource(R.string.player_sheets_extended_controls_title),
          style = MaterialTheme.typography.titleLarge,
          modifier = Modifier.padding(bottom = MaterialTheme.spacing.medium)
      )

      FlowRow(
          horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
          verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
          modifier = Modifier.fillMaxWidth().padding(bottom = MaterialTheme.spacing.medium)
      ) {
          buttons.forEach { button ->
              RenderPlayerButton(
                  button = button,
                  chapters = chapters,
                  currentChapter = currentChapter,
                  isPortrait = isPortrait, 
                  isSpeedNonOne = isSpeedNonOne,
                  currentZoom = currentZoom,
                  aspect = aspect,
                  mediaTitle = mediaTitle,
                  hideBackground = false, // Force background for better visibility on sheet surface
                  decoder = decoder,
                  playbackSpeed = playbackSpeed ?: 1f,
                  onBackPress = { activity.onBackPressedDispatcher.onBackPressed() },
                  onOpenSheet = {
                      onDismissRequest()
                      onShowSheet(it)
                  },
                  onOpenPanel = {
                      onDismissRequest()
                      viewModel.panelShown.value = it
                  },
                  viewModel = viewModel,
                  activity = activity,
                  buttonSize = 40.dp,
                  isMoreSheet = true
              )
          }
      }

      Spacer(modifier = Modifier.height(MaterialTheme.spacing.small))

      InteractionSwitch(
        label = stringResource(R.string.pref_controls_layout_below_seekbar_title),
        description = stringResource(if (bottomControlsBelowSeekbar) R.string.pref_controls_layout_below_seekbar_summary_true else R.string.pref_controls_layout_below_seekbar_summary_false),
        checked = bottomControlsBelowSeekbar,
        onCheckedChange = { playerPreferences.bottomControlsBelowSeekbar.set(it) }
      )

      Spacer(modifier = Modifier.height(MaterialTheme.spacing.smaller))

      InteractionSwitch(
        label = stringResource(R.string.pref_appearance_show_controls_on_play_title),
        description = stringResource(R.string.pref_appearance_show_controls_on_play_summary),
        checked = showControlsOnPlay,
        onCheckedChange = { playerPreferences.showControlsOnPlay.set(it) }
      )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AudioControlsContent(
  viewModel: PlayerViewModel,
  appearancePreferences: AppearancePreferences,
  playerPreferences: PlayerPreferences,
  onDismissRequest: () -> Unit,
  onShowSheet: (Sheets) -> Unit,
) {
  val audioBottomControlsPref by appearancePreferences.audioBottomControls.collectAsState()
  val equalizerState by viewModel.equalizerState.collectAsState()
  val shuffleEnabled by viewModel.shuffleEnabled.collectAsState()
  val repeatMode by viewModel.repeatMode.collectAsState()
  val remainingTime by viewModel.remainingTime.collectAsState()
  val loopA by viewModel.abLoopA.collectAsState()
  val loopB by viewModel.abLoopB.collectAsState()
  val isABExpanded by viewModel.isABLoopExpanded.collectAsState()
  val playbackSpeed by MPVLib.propFloat["speed"].collectAsState(1f)
  val isSpeedNonOne by remember(playbackSpeed) {
    derivedStateOf { abs((playbackSpeed ?: 1f) - 1f) > 0.001f }
  }
  val customSkipDuration by playerPreferences.customSkipDuration.collectAsState()
  val playlist by viewModel.playlistManager.playlist.collectAsState(emptyList())
  val hasPlaylistSupport = playlist.size > 1

  val visibleOnDock = remember(audioBottomControlsPref) {
    appearancePreferences.parseButtons(audioBottomControlsPref, mutableSetOf())
      .filter { it in audioPlayerButtons }
  }
  val audioCandidateButtons = remember {
    listOf(
      PlayerButton.PLAYBACK_SPEED,
      PlayerButton.AB_LOOP,
      PlayerButton.EQUALIZER,
      PlayerButton.SLEEP_TIMER,
      PlayerButton.SHUFFLE,
      PlayerButton.REPEAT_MODE,
      PlayerButton.CUSTOM_SKIP,
      PlayerButton.CUSTOM_SKIP_BACK,
      PlayerButton.ADD_TO_PLAYLIST,
    )
  }
  val audioOverflowButtons = remember(visibleOnDock, hasPlaylistSupport) {
    audioCandidateButtons.filter { button ->
      if (button in visibleOnDock) return@filter false
      if (button == PlayerButton.SHUFFLE && !hasPlaylistSupport) return@filter false
      true
    }
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = MaterialTheme.spacing.medium)
      .verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    // Standby Mode Hero Banner
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)),
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(20.dp))
        .clickable {
          onDismissRequest()
          viewModel.isAudioStandbyMode.value = true
        },
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
          modifier = Modifier.size(44.dp)
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.Bedtime,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(22.dp)
            )
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = "Standby Mode",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
            ) {
              Text(
                text = "OLED",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
              )
            }
          }
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "OLED black screen with cover art & seekbar",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier.size(20.dp)
        )
      }
    }

    // Quick Actions section
    if (audioOverflowButtons.isNotEmpty()) {
      Text(
        text = "Quick Actions",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp, start = 2.dp)
      )

      val chunkedButtons = audioOverflowButtons.chunked(2)
      chunkedButtons.forEach { rowButtons ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          rowButtons.forEach { button ->
            Box(modifier = Modifier.weight(1f)) {
              when (button) {
                PlayerButton.PLAYBACK_SPEED -> {
                  AudioActionCard(
                    icon = Icons.Filled.Speed,
                    title = "Speed",
                    subtitle = String.format(Locale.getDefault(), "%.2fx", playbackSpeed ?: 1f),
                    active = isSpeedNonOne,
                    onClick = { onShowSheet(Sheets.PlaybackSpeed) }
                  )
                }
                PlayerButton.AB_LOOP -> {
                  val active = loopA != null || loopB != null || isABExpanded
                  val sub = when {
                    loopA != null && loopB != null -> "Looping"
                    loopA != null -> "Point A set"
                    else -> "Off"
                  }
                  AudioActionCard(
                    iconText = stringResource(R.string.ab_loop_short),
                    title = stringResource(R.string.btn_label_ab_loop),
                    subtitle = sub,
                    active = active,
                    onClick = {
                      viewModel.toggleABLoopExpanded()
                      onDismissRequest()
                    }
                  )
                }
                PlayerButton.EQUALIZER -> {
                  AudioActionCard(
                    icon = Icons.Filled.Tune,
                    title = stringResource(R.string.btn_label_equalizer),
                    subtitle = if (equalizerState.isEnabled) "Enabled" else "Off",
                    active = equalizerState.isEnabled,
                    onClick = { onShowSheet(Sheets.Equalizer) }
                  )
                }
                PlayerButton.SLEEP_TIMER -> {
                  AudioActionCard(
                    icon = Icons.Outlined.Timer,
                    title = stringResource(R.string.sleep_timer),
                    subtitle = if (remainingTime > 0) DateUtils.formatElapsedTime(remainingTime.toLong()) else "Off",
                    active = remainingTime > 0,
                    onClick = { onShowSheet(Sheets.SleepTimer) }
                  )
                }
                PlayerButton.SHUFFLE -> {
                  AudioActionCard(
                    icon = if (shuffleEnabled) Icons.Filled.ShuffleOn else Icons.Filled.Shuffle,
                    title = stringResource(R.string.btn_label_shuffle),
                    subtitle = if (shuffleEnabled) "On" else "Off",
                    active = shuffleEnabled,
                    onClick = { viewModel.toggleShuffle() }
                  )
                }
                PlayerButton.REPEAT_MODE -> {
                  val (icon, label) = when (repeatMode) {
                    xyz.mpv.rex.ui.player.RepeatMode.OFF -> Icons.Filled.Repeat to "Off"
                    xyz.mpv.rex.ui.player.RepeatMode.ONE -> Icons.Filled.RepeatOne to "One"
                    xyz.mpv.rex.ui.player.RepeatMode.ALL -> Icons.Filled.RepeatOn to "All"
                  }
                  AudioActionCard(
                    icon = icon,
                    title = stringResource(R.string.btn_label_repeat_mode),
                    subtitle = label,
                    active = repeatMode != xyz.mpv.rex.ui.player.RepeatMode.OFF,
                    onClick = { viewModel.cycleRepeatMode() }
                  )
                }
                PlayerButton.CUSTOM_SKIP -> {
                  AudioActionCard(
                    icon = Icons.Filled.FastForward,
                    title = "Skip Forward",
                    subtitle = "+${customSkipDuration}s",
                    active = false,
                    onClick = { viewModel.seekBy(customSkipDuration) },
                    onLongClick = { onShowSheet(Sheets.CustomSkipDuration) },
                  )
                }
                PlayerButton.CUSTOM_SKIP_BACK -> {
                  AudioActionCard(
                    icon = Icons.Filled.FastRewind,
                    title = "Skip Back",
                    subtitle = "-${customSkipDuration}s",
                    active = false,
                    onClick = { viewModel.seekBy(-customSkipDuration) },
                    onLongClick = { onShowSheet(Sheets.CustomSkipDuration) },
                  )
                }
                PlayerButton.ADD_TO_PLAYLIST -> {
                  AudioActionCard(
                    icon = Icons.AutoMirrored.Outlined.PlaylistAdd,
                    title = stringResource(R.string.add_to_playlist),
                    subtitle = "Save to playlist",
                    active = false,
                    onClick = {
                      onDismissRequest()
                      viewModel.showAddToPlaylistDialog.value = true
                    }
                  )
                }
                else -> {}
              }
            }
          }
          if (rowButtons.size == 1) {
            Spacer(modifier = Modifier.weight(1f))
          }
        }
      }
    }

    // Volume Slider Card (replaces Quick Settings which already live in Settings tab)
    AudioVolumeCard(
      viewModel = viewModel,
      playerPreferences = playerPreferences,
    )
  }
}

@Composable
private fun AudioVolumeCard(
  viewModel: PlayerViewModel,
  playerPreferences: PlayerPreferences,
) {
  val audioPreferences = koinInject<AudioPreferences>()
  val currentVolume by viewModel.currentVolume.collectAsState()
  val mpvVolume by MPVLib.propInt["volume"].collectAsState()
  val isMuted by MPVLib.propBoolean["mute"].collectAsState()
  val boostCap by audioPreferences.volumeBoostCap.collectAsState()
  val displayVolumeAsPercentage by playerPreferences.displayVolumeAsPercentage.collectAsState()

  val maxVol = viewModel.maxVolume.coerceAtLeast(1)
  val currentBoost = ((mpvVolume ?: 100) - 100).coerceAtLeast(0)
  val showBoost = boostCap > 0 || currentBoost > 0
  val effBoostCap = maxOf(boostCap, currentBoost)
  val maxSliderValue = 100f + if (showBoost) effBoostCap.toFloat() else 0f

  val isMpvMuted = isMuted == true || (mpvVolume ?: 100) <= 0
  val normalPct = (currentVolume.toFloat() / maxVol.toFloat()) * 100f
  val syncedSliderPos = if (isMpvMuted) {
    0f
  } else {
    (normalPct + if (currentVolume >= maxVol && showBoost) currentBoost.toFloat() else 0f)
      .coerceIn(0f, maxSliderValue)
  }

  var isDragging by remember { mutableStateOf(false) }
  var dragValue by remember { mutableFloatStateOf(syncedSliderPos) }
  val sliderValue = if (isDragging) dragValue else syncedSliderPos

  val displayPct = sliderValue.roundToInt().coerceIn(0, maxSliderValue.roundToInt())
  val effectiveIsMuted = if (isDragging) displayPct <= 0 else (isMpvMuted || currentVolume <= 0)
  val isBoosted = if (isDragging) sliderValue > 100.5f else (currentVolume >= maxVol && currentBoost > 0 && !isMpvMuted)

  val valueText = when {
    effectiveIsMuted -> if (isMpvMuted && !isDragging) "Muted" else if (displayVolumeAsPercentage) "0%" else "0 / $maxVol"
    isBoosted -> {
      val boostAmt = if (isDragging) (sliderValue - 100f).roundToInt().coerceIn(1, effBoostCap) else currentBoost
      if (displayVolumeAsPercentage) "${100 + boostAmt}%" else "$maxVol (+$boostAmt%)"
    }
    else -> {
      val volSteps = if (isDragging) ((sliderValue / 100f) * maxVol).roundToInt().coerceIn(0, maxVol) else currentVolume
      if (displayVolumeAsPercentage) "${displayPct.coerceIn(0, 100)}%" else "$volSteps / $maxVol"
    }
  }

  val volumeIcon = when {
    effectiveIsMuted -> Icons.AutoMirrored.Filled.VolumeOff
    displayPct <= 30 -> Icons.AutoMirrored.Filled.VolumeMute
    displayPct <= 60 -> Icons.AutoMirrored.Filled.VolumeDown
    else -> Icons.AutoMirrored.Filled.VolumeUp
  }

  Text(
    text = stringResource(R.string.btn_label_volume),
    style = MaterialTheme.typography.labelLarge,
    fontWeight = FontWeight.SemiBold,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.padding(top = 4.dp, start = 2.dp)
  )

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
    modifier = Modifier.fillMaxWidth().padding(bottom = MaterialTheme.spacing.small)
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Surface(
          shape = CircleShape,
          color = if (effectiveIsMuted) MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)
                  else MaterialTheme.colorScheme.surfaceContainerHigh,
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable {
              if (currentVolume <= 0) {
                viewModel.changeVolumeTo((viewModel.maxVolume * 0.25f).toInt().coerceAtLeast(1))
              } else if ((mpvVolume ?: 100) <= 0) {
                viewModel.changeMPVVolumeTo(100)
              } else {
                viewModel.toggleMute()
              }
            }
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = volumeIcon,
              contentDescription = stringResource(R.string.btn_label_volume),
              tint = if (effectiveIsMuted) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp)
            )
          }
        }
        Text(
          text = stringResource(R.string.btn_label_volume),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f)
        )
        Text(
          text = valueText,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = if (isBoosted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
        )
      }

      Slider(
        value = sliderValue,
        onValueChange = { newValue ->
          isDragging = true
          dragValue = newValue
          if (newValue <= 100f) {
            val targetVol = ((newValue / 100f) * maxVol).roundToInt().coerceIn(0, maxVol)
            viewModel.changeVolumeTo(targetVol)
            if (newValue > 0f && (mpvVolume ?: 100) <= 0) {
              viewModel.changeMPVVolumeTo(100)
            } else if ((mpvVolume ?: 100) > 100) {
              viewModel.changeMPVVolumeTo(100)
            }
          } else {
            viewModel.changeVolumeTo(maxVol)
            val targetBoost = (newValue - 100f).roundToInt().coerceIn(0, effBoostCap)
            viewModel.changeMPVVolumeTo(100 + targetBoost)
          }
        },
        onValueChangeFinished = {
          isDragging = false
        },
        valueRange = 0f..maxSliderValue,
        modifier = Modifier.fillMaxWidth()
      )

      if (showBoost) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = "0%",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Text(
            text = "Boost up to ${100 + effBoostCap}%",
            style = MaterialTheme.typography.labelSmall,
            color = if (isBoosted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AudioActionCard(
  title: String,
  subtitle: String,
  active: Boolean = false,
  onClick: () -> Unit,
  onLongClick: (() -> Unit)? = null,
  icon: ImageVector? = null,
  iconText: String? = null,
) {
  val surfaceColor = if (active) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
                     else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
  val contentColor = if (active) MaterialTheme.colorScheme.onSecondaryContainer
                     else MaterialTheme.colorScheme.onSurface
  val iconBgColor  = if (active) MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)
                     else MaterialTheme.colorScheme.surfaceContainerHigh
  val iconTint     = if (active) MaterialTheme.colorScheme.onSecondaryContainer
                     else MaterialTheme.colorScheme.primary
  val borderColor = BorderStroke(
    1.dp,
    if (active) MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
  )

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = surfaceColor,
    contentColor = contentColor,
    border = borderColor,
    modifier = Modifier
      .fillMaxWidth()
      .height(64.dp)
      .clip(RoundedCornerShape(16.dp))
      .combinedClickable(
        onClick = onClick,
        onLongClick = onLongClick,
      )
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
      Surface(
        shape = CircleShape,
        color = iconBgColor,
        modifier = Modifier.size(38.dp)
      ) {
        Box(contentAlignment = Alignment.Center) {
          if (iconText != null) {
            Text(
              text = iconText,
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = iconTint,
            )
          } else if (icon != null) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint = iconTint,
              modifier = Modifier.size(20.dp)
            )
          }
        }
      }
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.Center
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = if (active) contentColor.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }
}

@Composable
fun AudioSettingsTab() {
  val playerPreferences = koinInject<PlayerPreferences>()

  val keepScreenOnWhenPaused by playerPreferences.keepScreenOnWhenPaused.collectAsState()
  val savePositionOnQuit by playerPreferences.savePositionOnQuit.collectAsState()
  val askResumePlayback by playerPreferences.askResumePlayback.collectAsState()
  val resumeOverlayDuration by playerPreferences.resumeOverlayDuration.collectAsState()
  val autoPiPOnNavigation by playerPreferences.autoPiPOnNavigation.collectAsState()

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = MaterialTheme.spacing.medium)
      .verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
  ) {
    Text(
      text = stringResource(R.string.player_sheets_tab_settings),
      style = MaterialTheme.typography.titleLarge,
      modifier = Modifier.padding(bottom = MaterialTheme.spacing.small)
    )

    // Player Orientation Preference Item
    OrientationPreferenceItem()

    InteractionSwitch(
      label = stringResource(R.string.pref_player_keep_screen_on_when_paused_title),
      description = stringResource(R.string.pref_player_keep_screen_on_when_paused_summary),
      checked = keepScreenOnWhenPaused,
      onCheckedChange = { playerPreferences.keepScreenOnWhenPaused.set(it) }
    )

    InteractionSwitch(
      label = stringResource(R.string.pref_player_save_position_on_quit),
      description = stringResource(R.string.pref_player_save_position_on_quit_summary),
      checked = savePositionOnQuit,
      onCheckedChange = { playerPreferences.savePositionOnQuit.set(it) }
    )

    InteractionSwitch(
      label = stringResource(R.string.pref_player_ask_resume_title),
      description = stringResource(R.string.pref_player_ask_resume_summary),
      checked = askResumePlayback,
      enabled = savePositionOnQuit,
      onCheckedChange = { playerPreferences.askResumePlayback.set(it) }
    )

    val durationEnabled = savePositionOnQuit && askResumePlayback
    Surface(
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      modifier = Modifier
        .fillMaxWidth()
        .alpha(if (durationEnabled) 1f else 0.5f),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.pref_player_resume_overlay_duration_title),
            style = MaterialTheme.typography.bodyLarge,
          )
          Text(
            text = stringResource(R.string.pref_player_resume_overlay_duration_value, resumeOverlayDuration),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
        }
        androidx.compose.material3.Slider(
          value = resumeOverlayDuration.toFloat(),
          onValueChange = { playerPreferences.resumeOverlayDuration.set(it.toInt()) },
          valueRange = 1f..10f,
          steps = 8,
          enabled = durationEnabled,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }

    InteractionSwitch(
      label = stringResource(R.string.pref_auto_pip_title),
      description = stringResource(R.string.pref_auto_pip_summary),
      checked = autoPiPOnNavigation,
      onCheckedChange = { playerPreferences.autoPiPOnNavigation.set(it) }
    )
  }
}

@Composable
fun AestheticsTab() {
  val appearancePreferences = koinInject<AppearancePreferences>()
  val playerPreferences = koinInject<PlayerPreferences>()

  val whiteSeekBar by playerPreferences.whiteSeekBar.collectAsState()
  val enableBounceAnimation by appearancePreferences.enableBounceAnimation.collectAsState()
  val hideBackground by appearancePreferences.hidePlayerButtonsBackground.collectAsState()
  val enableGlass by appearancePreferences.enableGlassPlayerControls.collectAsState()
  val enableGlassSeekbar by appearancePreferences.enableGlassSeekbarBackground.collectAsState()
  val matchPlayerControlsToTheme by appearancePreferences.matchPlayerControlsToTheme.collectAsState()
  val playerAlwaysDarkMode by appearancePreferences.playerAlwaysDarkMode.collectAsState()

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = MaterialTheme.spacing.medium)
      .verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
  ) {
    Text(
      text = stringResource(R.string.player_sheets_tab_aesthetics),
      style = MaterialTheme.typography.titleLarge,
      modifier = Modifier.padding(bottom = MaterialTheme.spacing.small)
    )

    InteractionSwitch(
      label = stringResource(R.string.pref_appearance_hide_player_buttons_background_title),
      description = stringResource(R.string.pref_appearance_hide_player_buttons_background_summary),
      checked = hideBackground,
      onCheckedChange = { appearancePreferences.hidePlayerButtonsBackground.set(it) }
    )

    InteractionSwitch(
      label = stringResource(R.string.pref_appearance_enable_glass_player_controls_title),
      description = stringResource(R.string.pref_appearance_enable_glass_player_controls_summary),
      checked = enableGlass,
      onCheckedChange = { appearancePreferences.enableGlassPlayerControls.set(it) }
    )

    InteractionSwitch(
      label = stringResource(R.string.pref_appearance_enable_glass_seekbar_title),
      description = stringResource(R.string.pref_appearance_enable_glass_seekbar_summary),
      checked = enableGlassSeekbar,
      onCheckedChange = { appearancePreferences.enableGlassSeekbarBackground.set(it) },
      enabled = enableGlass
    )

    InteractionSwitch(
      label = stringResource(R.string.pref_player_white_seekbar_title),
      description = stringResource(R.string.pref_player_white_seekbar_summary),
      checked = whiteSeekBar,
      onCheckedChange = { playerPreferences.whiteSeekBar.set(it) }
    )

    InteractionSwitch(
      label = stringResource(R.string.pref_appearance_enable_bounce_animation_title),
      description = stringResource(R.string.pref_appearance_enable_bounce_animation_summary),
      checked = enableBounceAnimation,
      onCheckedChange = { appearancePreferences.enableBounceAnimation.set(it) }
    )

    InteractionSwitch(
      label = stringResource(R.string.pref_appearance_match_player_controls_to_theme_title),
      description = stringResource(R.string.pref_appearance_match_player_controls_to_theme_summary),
      checked = matchPlayerControlsToTheme,
      onCheckedChange = { appearancePreferences.matchPlayerControlsToTheme.set(it) }
    )

    InteractionSwitch(
      label = stringResource(R.string.pref_appearance_player_always_dark_mode_title),
      description = stringResource(R.string.pref_appearance_player_always_dark_mode_summary),
      checked = playerAlwaysDarkMode,
      onCheckedChange = { appearancePreferences.playerAlwaysDarkMode.set(it) }
    )
  }
}

@Composable
fun GesturesTab(isAudioMedia: Boolean = false) {
  val playerPreferences = koinInject<PlayerPreferences>()
  val gesturePreferences = koinInject<GesturePreferences>()

  val brightnessGesture by playerPreferences.brightnessGesture.collectAsState()
  val volumeGesture by playerPreferences.volumeGesture.collectAsState()
  val pinchToZoomGesture by playerPreferences.pinchToZoomGesture.collectAsState()
  val horizontalSwipeToSeek by playerPreferences.horizontalSwipeToSeek.collectAsState()
  val preventSeekbarTap by gesturePreferences.preventSeekbarTap.collectAsState()
  val useSingleTapForCenter by gesturePreferences.useSingleTapForCenter.collectAsState()
  val useSingleTapForLeftRight by gesturePreferences.useSingleTapForLeftRight.collectAsState()
  val reverseDoubleTap by gesturePreferences.reverseDoubleTap.collectAsState()
  val swipeToSubtitleSeek by playerPreferences.swipeToSubtitleSeek.collectAsState()
  val moveSubtitleByDragging by playerPreferences.moveSubtitleByDragging.collectAsState()
  val panAndZoomEnabled by playerPreferences.panAndZoomEnabled.collectAsState()

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = MaterialTheme.spacing.medium)
      .verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
  ) {
    Text(
      text = stringResource(if (isAudioMedia) R.string.pref_player_orientation else R.string.player_sheets_tab_gestures),
      style = MaterialTheme.typography.titleLarge,
      modifier = Modifier.padding(bottom = MaterialTheme.spacing.small)
    )

    // Player Orientation Preference Item
    OrientationPreferenceItem()

    if (!isAudioMedia) {
      InteractionSwitch(
        label = stringResource(R.string.pref_player_gestures_brightness),
        description = stringResource(R.string.pref_player_gestures_brightness),
        checked = brightnessGesture,
        onCheckedChange = { playerPreferences.brightnessGesture.set(it) }
      )

      if (brightnessGesture) {
        val enableExtraDim by playerPreferences.enableExtraDim.collectAsState()
        InteractionSwitch(
          label = stringResource(R.string.pref_player_gestures_extra_dim),
          description = stringResource(R.string.pref_player_gestures_extra_dim_summary),
          checked = enableExtraDim,
          onCheckedChange = { playerPreferences.enableExtraDim.set(it) }
        )
      }

      InteractionSwitch(
        label = stringResource(R.string.pref_player_gestures_volume),
        description = stringResource(R.string.pref_player_gestures_volume),
        checked = volumeGesture,
        onCheckedChange = { playerPreferences.volumeGesture.set(it) }
      )

      InteractionSwitch(
        label = stringResource(R.string.pref_player_gestures_pinch_to_zoom),
        description = stringResource(R.string.pref_player_gestures_pinch_to_zoom),
        checked = pinchToZoomGesture,
        onCheckedChange = { playerPreferences.pinchToZoomGesture.set(it) }
      )

      InteractionSwitch(
        label = stringResource(R.string.pref_player_gestures_horizontal_swipe_to_seek),
        description = stringResource(R.string.pref_player_gestures_horizontal_swipe_to_seek),
        checked = horizontalSwipeToSeek,
        onCheckedChange = { playerPreferences.horizontalSwipeToSeek.set(it) }
      )

      InteractionSwitch(
        label = stringResource(R.string.pref_gesture_reverse_double_tap_title),
        description = stringResource(R.string.pref_gesture_reverse_double_tap_summary),
        checked = reverseDoubleTap,
        onCheckedChange = { gesturePreferences.reverseDoubleTap.set(it) }
      )

      InteractionSwitch(
        label = stringResource(R.string.pref_gesture_prevent_seekbar_tap_title),
        description = stringResource(R.string.pref_gesture_prevent_seekbar_tap_summary),
        checked = preventSeekbarTap,
        onCheckedChange = { gesturePreferences.preventSeekbarTap.set(it) }
      )

      InteractionSwitch(
        label = stringResource(R.string.pref_gesture_use_single_tap_for_center_title),
        description = stringResource(R.string.pref_gesture_use_single_tap_for_center_summary),
        checked = useSingleTapForCenter,
        onCheckedChange = { gesturePreferences.useSingleTapForCenter.set(it) }
      )

      InteractionSwitch(
        label = stringResource(R.string.pref_gesture_use_single_tap_for_left_right_title),
        description = stringResource(R.string.pref_gesture_use_single_tap_for_left_right_summary),
        checked = useSingleTapForLeftRight,
        onCheckedChange = { gesturePreferences.useSingleTapForLeftRight.set(it) }
      )

      InteractionSwitch(
        label = stringResource(R.string.pref_player_gestures_swipe_to_subtitle_seek_title),
        description = stringResource(R.string.pref_player_gestures_swipe_to_subtitle_seek_summary),
        checked = swipeToSubtitleSeek,
        onCheckedChange = { playerPreferences.swipeToSubtitleSeek.set(it) }
      )

      InteractionSwitch(
        label = stringResource(R.string.pref_player_gestures_move_subtitle_by_dragging_title),
        description = stringResource(R.string.pref_player_gestures_move_subtitle_by_dragging_summary),
        checked = moveSubtitleByDragging,
        onCheckedChange = { playerPreferences.moveSubtitleByDragging.set(it) }
      )

      InteractionSwitch(
        label = stringResource(R.string.pref_player_gestures_pan_and_zoom),
        description = stringResource(R.string.pref_player_gestures_pan_and_zoom_summary),
        checked = panAndZoomEnabled,
        onCheckedChange = { playerPreferences.panAndZoomEnabled.set(it) }
      )
    }
  }
}

@Composable
fun InteractionTab(isAudioMedia: Boolean = false) {
  val playerPreferences = koinInject<PlayerPreferences>()

  val playlistMode by playerPreferences.playlistMode.collectAsState()
  val autoplayNextVideo by playerPreferences.autoplayNextVideo.collectAsState()
  val showSeekBarWhenSeeking by playerPreferences.showSeekBarWhenSeeking.collectAsState()
  val showDoubleTapOvals by playerPreferences.showDoubleTapOvals.collectAsState()
  val showCircularDoubleTapSeek by playerPreferences.showCircularDoubleTapSeek.collectAsState()
  val showSeekTimeWhileSeeking by playerPreferences.showSeekTimeWhileSeeking.collectAsState()
  val usePreciseSeeking by playerPreferences.usePreciseSeeking.collectAsState()
  val hideOsdText by playerPreferences.hideOsdText.collectAsState()
  val keepScreenOnWhenPaused by playerPreferences.keepScreenOnWhenPaused.collectAsState()
  val savePositionOnQuit by playerPreferences.savePositionOnQuit.collectAsState()
  val askResumePlayback by playerPreferences.askResumePlayback.collectAsState()
  val resumeOverlayDuration by playerPreferences.resumeOverlayDuration.collectAsState()
  val autoPiPOnNavigation by playerPreferences.autoPiPOnNavigation.collectAsState()

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = MaterialTheme.spacing.medium)
      .verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
  ) {
    Text(
      text = stringResource(R.string.pref_player_interaction_header),
      style = MaterialTheme.typography.titleLarge,
      modifier = Modifier.padding(bottom = MaterialTheme.spacing.small)
    )

    if (isAudioMedia) {
      InteractionSwitch(
        label = stringResource(R.string.pref_player_save_position_on_quit),
        description = stringResource(R.string.pref_player_save_position_on_quit_summary),
        checked = savePositionOnQuit,
        onCheckedChange = { playerPreferences.savePositionOnQuit.set(it) }
      )

      InteractionSwitch(
        label = stringResource(R.string.pref_player_ask_resume_title),
        description = stringResource(R.string.pref_player_ask_resume_summary),
        checked = askResumePlayback,
        enabled = savePositionOnQuit,
        onCheckedChange = { playerPreferences.askResumePlayback.set(it) }
      )

      val durationEnabled = savePositionOnQuit && askResumePlayback
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
          .fillMaxWidth()
          .alpha(if (durationEnabled) 1f else 0.5f),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.pref_player_resume_overlay_duration_title),
              style = MaterialTheme.typography.bodyLarge,
            )
            Text(
              text = stringResource(R.string.pref_player_resume_overlay_duration_value, resumeOverlayDuration),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
          }
          androidx.compose.material3.Slider(
            value = resumeOverlayDuration.toFloat(),
            onValueChange = { playerPreferences.resumeOverlayDuration.set(it.toInt()) },
            valueRange = 1f..10f,
            steps = 8,
            enabled = durationEnabled,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    } else {
      InteractionSwitch(
        label = stringResource(R.string.pref_autoplay_title),
        description = stringResource(R.string.pref_autoplay_summary),
        checked = playlistMode,
        onCheckedChange = { playerPreferences.playlistMode.set(it) }
      )

      InteractionSwitch(
        label = stringResource(R.string.pref_player_autoplay_next_video),
        description = stringResource(if (autoplayNextVideo) R.string.pref_player_autoplay_next_video_summary_on else R.string.pref_player_autoplay_next_video_summary_off),
        checked = autoplayNextVideo,
        onCheckedChange = { playerPreferences.autoplayNextVideo.set(it) }
      )

      InteractionSwitch(
        label = stringResource(R.string.pref_player_show_seekbar_when_seeking_title),
        description = stringResource(R.string.pref_player_show_seekbar_when_seeking_summary),
        checked = showSeekBarWhenSeeking,
        onCheckedChange = { playerPreferences.showSeekBarWhenSeeking.set(it) }
      )

      InteractionSwitch(
        label = stringResource(R.string.show_splash_ovals_on_double_tap_to_seek),
        description = stringResource(R.string.show_splash_ovals_on_double_tap_to_seek),
        checked = showDoubleTapOvals,
        onCheckedChange = { playerPreferences.showDoubleTapOvals.set(it) }
      )

      InteractionSwitch(
        label = stringResource(R.string.pref_player_show_circular_double_tap_seek_title),
        description = stringResource(R.string.pref_player_show_circular_double_tap_seek_summary),
        checked = showCircularDoubleTapSeek,
        onCheckedChange = { playerPreferences.showCircularDoubleTapSeek.set(it) }
      )

      InteractionSwitch(
        label = stringResource(R.string.show_time_on_double_tap_to_seek),
        description = stringResource(R.string.show_time_on_double_tap_to_seek),
        checked = showSeekTimeWhileSeeking,
        onCheckedChange = { playerPreferences.showSeekTimeWhileSeeking.set(it) }
      )

      InteractionSwitch(
        label = stringResource(R.string.pref_player_use_precise_seeking),
        description = stringResource(R.string.pref_player_use_precise_seeking),
        checked = usePreciseSeeking,
        onCheckedChange = { playerPreferences.usePreciseSeeking.set(it) }
      )

      InteractionSwitch(
        label = stringResource(R.string.pref_player_hide_osd_text_title),
        description = stringResource(R.string.pref_player_hide_osd_text_summary),
        checked = hideOsdText,
        onCheckedChange = { playerPreferences.hideOsdText.set(it) }
      )

      InteractionSwitch(
        label = stringResource(R.string.pref_player_keep_screen_on_when_paused_title),
        description = stringResource(R.string.pref_player_keep_screen_on_when_paused_summary),
        checked = keepScreenOnWhenPaused,
        onCheckedChange = { playerPreferences.keepScreenOnWhenPaused.set(it) }
      )

      InteractionSwitch(
        label = stringResource(R.string.pref_player_save_position_on_quit),
        description = stringResource(R.string.pref_player_save_position_on_quit_summary),
        checked = savePositionOnQuit,
        onCheckedChange = { playerPreferences.savePositionOnQuit.set(it) }
      )

      InteractionSwitch(
        label = stringResource(R.string.pref_player_ask_resume_title),
        description = stringResource(R.string.pref_player_ask_resume_summary),
        checked = askResumePlayback,
        enabled = savePositionOnQuit,
        onCheckedChange = { playerPreferences.askResumePlayback.set(it) }
      )

      // Duration slider – only active when both parent toggles are on
      val durationEnabled = savePositionOnQuit && askResumePlayback
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
          .fillMaxWidth()
          .alpha(if (durationEnabled) 1f else 0.5f),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.pref_player_resume_overlay_duration_title),
              style = MaterialTheme.typography.bodyLarge,
            )
            Text(
              text = stringResource(R.string.pref_player_resume_overlay_duration_value, resumeOverlayDuration),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
          }
          androidx.compose.material3.Slider(
            value = resumeOverlayDuration.toFloat(),
            onValueChange = { playerPreferences.resumeOverlayDuration.set(it.toInt()) },
            valueRange = 1f..10f,
            steps = 8, // 1,2,3,4,5,6,7,8,9,10 → 8 steps between
            enabled = durationEnabled,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }

      InteractionSwitch(
        label = stringResource(R.string.pref_auto_pip_title),
        description = stringResource(R.string.pref_auto_pip_summary),
        checked = autoPiPOnNavigation,
        onCheckedChange = { playerPreferences.autoPiPOnNavigation.set(it) }
      )
    }
  }
}

@Composable
private fun InteractionSwitch(
  label: String,
  description: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  enabled: Boolean = true,
) {
  val alpha = if (enabled) 1.0f else 0.5f
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = Modifier.fillMaxWidth().alpha(alpha)
  ) {
    SwitchPreference(
      value = checked,
      onValueChange = onCheckedChange,
      enabled = enabled,
      title = { Text(label, style = MaterialTheme.typography.bodyLarge) },
      summary = { 
        Text(
          text = description, 
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.outline
        ) 
      }
    )
  }
}

@Composable
private fun OrientationPreferenceItem() {
  val playerPreferences = koinInject<PlayerPreferences>()
  val orientation by playerPreferences.orientation.collectAsState()
  var showDialog by remember { mutableStateOf(false) }

  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = Modifier.fillMaxWidth()
  ) {
    ListItem(
      modifier = Modifier
        .fillMaxWidth()
        .clickable { showDialog = true },
      headlineContent = {
        Text(
          text = stringResource(R.string.pref_player_orientation),
          style = MaterialTheme.typography.bodyLarge
        )
      },
      supportingContent = {
        Text(
          text = stringResource(orientation.titleRes),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.outline
        )
      },
      trailingContent = {
        Icon(
          imageVector = Icons.Default.ScreenRotation,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    )
  }

  if (showDialog) {
    AlertDialog(
      onDismissRequest = { showDialog = false },
      title = { Text(stringResource(R.string.pref_player_orientation)) },
      text = {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
        ) {
          PlayerOrientation.entries.forEach { mode ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  playerPreferences.orientation.set(mode)
                  showDialog = false
                }
                .padding(vertical = 12.dp, horizontal = 8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              RadioButton(
                selected = orientation == mode,
                onClick = null
              )
              Spacer(modifier = Modifier.width(12.dp))
              Text(
                text = stringResource(mode.titleRes),
                style = MaterialTheme.typography.bodyLarge
              )
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showDialog = false }) {
          Text(stringResource(R.string.generic_cancel))
        }
      }
    )
  }
}
