package xyz.mpv.rex.ui.lockedfolder

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject
import xyz.mpv.rex.database.entities.LockedMediaEntity
import xyz.mpv.rex.database.entities.LockedRecentlyPlayedEntity
import xyz.mpv.rex.database.repository.LockedFolderRepository
import xyz.mpv.rex.preferences.UiPreferences
import xyz.mpv.rex.preferences.UiSettings
import xyz.mpv.rex.presentation.Screen
import xyz.mpv.rex.ui.browser.cards.VideoCard
import xyz.mpv.rex.ui.preferences.LockedFolderPreferencesScreen
import xyz.mpv.rex.ui.utils.LocalBackStack
import xyz.mpv.rex.utils.media.MediaFormatter
import xyz.mpv.rex.utils.media.MediaUtils
import java.io.File
import java.text.DateFormat
import java.util.Date

@Serializable
object LockedFolderScreen : Screen {

  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val backstack = LocalBackStack.current
    val repository = koinInject<LockedFolderRepository>()
    val uiPreferences = koinInject<UiPreferences>()
    val scope = rememberCoroutineScope()

    val videos by repository.observeVideos().collectAsState(initial = emptyList())
    val audioList by repository.observeAudio().collectAsState(initial = emptyList())
    val recentlyPlayed by repository.observeRecentlyPlayed().collectAsState(initial = emptyList())
    val uiSettings by remember { uiPreferences.observeUiSettings() }.collectAsState(initial = UiSettings())

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var isImporting by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val isSelectionMode = selectedIds.isNotEmpty()

    LaunchedEffect(Unit) {
      repository.reconcileVault()
    }

    BackHandler(enabled = isSelectionMode) {
      selectedIds = emptySet()
    }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
      if (uris.isEmpty()) return@rememberLauncherForActivityResult
      isImporting = true
      scope.launch {
        var imported = 0
        for (uri in uris) {
          if (repository.importUriToVault(uri)) {
            imported++
          }
        }
        isImporting = false
        Toast.makeText(
          context,
          if (imported > 0) "Added $imported file(s) to Locked Folder" else "Failed to add selected files",
          Toast.LENGTH_SHORT,
        ).show()
      }
    }

    val currentTabEntities = when (selectedTab) {
      0 -> videos
      1 -> audioList
      else -> emptyList()
    }
    val selectedEntities = currentTabEntities.filter { it.id in selectedIds }

    fun toggleSelection(id: Long) {
      selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }

    Scaffold(
      topBar = {
        if (isSelectionMode) {
          TopAppBar(
            title = { Text("${selectedIds.size} selected") },
            navigationIcon = {
              IconButton(onClick = { selectedIds = emptySet() }) {
                Icon(Icons.Filled.Close, contentDescription = "Cancel selection")
              }
            },
            actions = {
              IconButton(
                onClick = {
                  val itemsToRestore = selectedEntities
                  selectedIds = emptySet()
                  scope.launch {
                    val count = repository.restoreItems(itemsToRestore)
                    Toast.makeText(context, "Restored $count item(s)", Toast.LENGTH_SHORT).show()
                  }
                },
              ) {
                Icon(Icons.Filled.LockOpen, contentDescription = "Restore from Locked Folder")
              }
              IconButton(onClick = { showDeleteConfirm = true }) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete permanently")
              }
            },
          )
        } else {
          TopAppBar(
            title = {
              Text(
                text = "Locked Folder",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
              )
            },
            navigationIcon = {
              IconButton(onClick = { backstack.removeLastOrNull() }) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
              }
            },
            actions = {
              IconButton(
                onClick = { mediaPickerLauncher.launch(arrayOf("video/*", "audio/*")) },
              ) {
                Icon(Icons.Filled.Add, contentDescription = "Add media")
              }
              IconButton(
                onClick = { backstack.removeLastOrNull() },
              ) {
                Icon(Icons.Filled.Lock, contentDescription = "Lock now")
              }
              IconButton(
                onClick = { backstack.add(LockedFolderPreferencesScreen) },
              ) {
                Icon(Icons.Filled.Settings, contentDescription = "Locked folder settings")
              }
            },
          )
        }
      },
      floatingActionButton = {
        if (!isSelectionMode && selectedTab != 2) {
          FloatingActionButton(
            onClick = {
              val mimeFilter = if (selectedTab == 1) arrayOf("audio/*") else arrayOf("video/*", "audio/*")
              mediaPickerLauncher.launch(mimeFilter)
            },
          ) {
            Icon(Icons.Filled.Add, contentDescription = "Add to Locked Folder")
          }
        }
      },
    ) { padding ->
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(padding),
      ) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
          Tab(
            selected = selectedTab == 0,
            onClick = {
              selectedTab = 0
              selectedIds = emptySet()
            },
            text = { Text("Videos (${videos.size})") },
            icon = { Icon(Icons.Filled.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp)) },
          )
          Tab(
            selected = selectedTab == 1,
            onClick = {
              selectedTab = 1
              selectedIds = emptySet()
            },
            text = { Text("Audio (${audioList.size})") },
            icon = { Icon(Icons.Filled.LibraryMusic, contentDescription = null, modifier = Modifier.size(18.dp)) },
          )
          Tab(
            selected = selectedTab == 2,
            onClick = {
              selectedTab = 2
              selectedIds = emptySet()
            },
            text = { Text("Recent") },
            icon = { Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(18.dp)) },
          )
        }

        if (isImporting) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            contentAlignment = Alignment.Center,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
              Spacer(modifier = Modifier.width(12.dp))
              Text("Adding files to Locked Folder...", style = MaterialTheme.typography.bodyMedium)
            }
          }
        }

        when (selectedTab) {
          0 -> {
            LockedMediaList(
              items = videos,
              repository = repository,
              uiSettings = uiSettings,
              selectedIds = selectedIds,
              emptyTitle = "No Locked Videos",
              emptySubtitle = "Tap + to import videos or select videos from your library and choose \"Move to Locked Folder\".",
              onItemClick = { item ->
                if (isSelectionMode) {
                  toggleSelection(item.id)
                } else {
                  val video = with(repository) { item.toVideo() }
                  MediaUtils.playFile(video, context, "locked_folder")
                }
              },
              onItemLongClick = { item -> toggleSelection(item.id) },
            )
          }

          1 -> {
            LockedMediaList(
              items = audioList,
              repository = repository,
              uiSettings = uiSettings,
              selectedIds = selectedIds,
              emptyTitle = "No Locked Audio",
              emptySubtitle = "Tap + to import audio files or select tracks from your music library and choose \"Move to Locked Folder\".",
              onItemClick = { item ->
                if (isSelectionMode) {
                  toggleSelection(item.id)
                } else {
                  val audio = with(repository) { item.toVideo() }
                  MediaUtils.playFile(audio, context, "locked_folder")
                }
              },
              onItemLongClick = { item -> toggleSelection(item.id) },
            )
          }

          2 -> {
            LockedRecentlyPlayedList(
              entries = recentlyPlayed,
              allMedia = videos + audioList,
              repository = repository,
              onClearHistory = {
                scope.launch { repository.clearRecentlyPlayed() }
              },
              onEntryClick = { entry ->
                val matchingMedia = (videos + audioList).firstOrNull { it.vaultPath == entry.vaultPath }
                if (matchingMedia != null) {
                  val video = with(repository) { matchingMedia.toVideo() }
                  MediaUtils.playFile(video, context, "locked_folder")
                } else if (File(entry.vaultPath).exists()) {
                  MediaUtils.playFile(entry.vaultPath, context, "locked_folder")
                } else {
                  Toast.makeText(context, "File no longer exists in vault", Toast.LENGTH_SHORT).show()
                }
              },
            )
          }
        }
      }

      if (showDeleteConfirm) {
        AlertDialog(
          onDismissRequest = { showDeleteConfirm = false },
          title = { Text("Delete Permanently?") },
          text = {
            Text(
              "Permanently delete ${selectedEntities.size} selected file(s) from your device? This action cannot be undone.",
            )
          },
          confirmButton = {
            Button(
              colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
              onClick = {
                val toDelete = selectedEntities
                showDeleteConfirm = false
                selectedIds = emptySet()
                scope.launch {
                  val count = repository.deletePermanently(toDelete)
                  Toast.makeText(context, "Deleted $count item(s)", Toast.LENGTH_SHORT).show()
                }
              },
            ) {
              Text("Delete")
            }
          },
          dismissButton = {
            TextButton(onClick = { showDeleteConfirm = false }) {
              Text("Cancel")
            }
          },
        )
      }
    }
  }
}

@Composable
private fun LockedMediaList(
  items: List<LockedMediaEntity>,
  repository: LockedFolderRepository,
  uiSettings: UiSettings,
  selectedIds: Set<Long>,
  emptyTitle: String,
  emptySubtitle: String,
  onItemClick: (LockedMediaEntity) -> Unit,
  onItemLongClick: (LockedMediaEntity) -> Unit,
) {
  if (items.isEmpty()) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(32.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
          imageVector = Icons.Filled.Lock,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.outline,
          modifier = Modifier.size(56.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = emptyTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = emptySubtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    }
    return
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(vertical = 8.dp, horizontal = 8.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    items(items, key = { it.id }) { item ->
      val video = remember(item) { with(repository) { item.toVideo() } }
      VideoCard(
        video = video,
        onClick = { onItemClick(item) },
        onLongClick = { onItemLongClick(item) },
        isSelected = item.id in selectedIds,
        uiSettings = uiSettings,
      )
    }
  }
}

@Composable
private fun LockedRecentlyPlayedList(
  entries: List<LockedRecentlyPlayedEntity>,
  allMedia: List<LockedMediaEntity>,
  repository: LockedFolderRepository,
  onClearHistory: () -> Unit,
  onEntryClick: (LockedRecentlyPlayedEntity) -> Unit,
) {
  if (entries.isEmpty()) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(32.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
          imageVector = Icons.Filled.History,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.outline,
          modifier = Modifier.size(56.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = "No Recently Played Media",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Videos and audio played inside the Locked Folder appear here privately and never show in public history.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    }
    return
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(12.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        TextButton(onClick = onClearHistory) {
          Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Clear Private History")
        }
      }
    }

    items(entries, key = { it.id }) { entry ->
      val dateText = remember(entry.timestamp) {
        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(entry.timestamp))
      }
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
          .fillMaxWidth()
          .clickable { onEntryClick(entry) },
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = if (entry.isAudio) Icons.Filled.MusicNote else Icons.Filled.VideoFile,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(32.dp),
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = entry.displayName,
              style = MaterialTheme.typography.bodyLarge,
              fontWeight = FontWeight.Medium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            val durationText = if (entry.duration > 0) " • ${MediaFormatter.formatDuration(entry.duration)}" else ""
            Text(
              text = "$dateText$durationText",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = "Play",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }
  }
}
