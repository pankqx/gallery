package com.pankqx.gallery.ui.screens

import android.content.ActivityNotFoundException
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.SdCard
import androidx.compose.material.icons.outlined.Screenshot
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pankqx.gallery.data.FileCategory
import com.pankqx.gallery.data.FileEntry
import com.pankqx.gallery.data.FileRepository
import com.pankqx.gallery.data.FileRepository.toMediaItem
import com.pankqx.gallery.data.FileType
import com.pankqx.gallery.data.FilesLocation
import com.pankqx.gallery.data.MediaItem
import com.pankqx.gallery.data.SortMode
import com.pankqx.gallery.data.StorageRoot
import com.pankqx.gallery.ui.MainViewModel
import com.pankqx.gallery.ui.components.EmptyState
import com.pankqx.gallery.ui.components.ScreenHeader
import com.pankqx.gallery.ui.components.SectionTitle
import com.pankqx.gallery.util.Fmt
import com.pankqx.gallery.util.Intents
import com.pankqx.gallery.util.Permissions
import java.io.File

// ---------- entry ----------

@Composable
fun FilesScreen(vm: MainViewModel, onOpenViewer: (List<MediaItem>, Int) -> Unit) {
    if (!vm.hasAllFiles) {
        FilesPermission(vm)
        return
    }
    val location = vm.filesLocation
    BackHandler(enabled = location != FilesLocation.Home) { vm.filesBack() }

    AnimatedContent(
        targetState = location,
        contentKey = { locationKey(it) },
        transitionSpec = {
            val forward = depth(targetState) >= depth(initialState)
            val d = if (forward) 1 else -1
            (slideInHorizontally(tween(260)) { w -> d * w / 5 } + fadeIn(tween(260))) togetherWith
                (slideOutHorizontally(tween(220)) { w -> -d * w / 6 } + fadeOut(tween(180)))
        },
        label = "files",
    ) { loc ->
        when (loc) {
            FilesLocation.Home -> FilesHome(vm)
            is FilesLocation.Folder -> FolderView(vm, loc, onOpenViewer)
            is FilesLocation.Category -> CategoryView(vm, loc.category, onOpenViewer)
        }
    }
}

private fun locationKey(l: FilesLocation): String = when (l) {
    FilesLocation.Home -> "home"
    is FilesLocation.Folder -> "dir:" + l.dir.absolutePath
    is FilesLocation.Category -> "cat:" + l.category.name
}

private fun depth(l: FilesLocation): Int = when (l) {
    FilesLocation.Home -> 0
    is FilesLocation.Category -> 1
    is FilesLocation.Folder -> 1 + l.dir.absolutePath.removePrefix(l.root.dir.absolutePath)
        .split('/').count { it.isNotEmpty() }
}

// ---------- permission ----------

@Composable
private fun FilesPermission(vm: MainViewModel) {
    val ctx = LocalContext.current
    val settings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { vm.onResume() }
    val legacy = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { vm.onResume() }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(title = "Files")
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            EmptyState(
                Icons.Outlined.FolderOpen,
                "See all your files",
                "Allow \"All files access\" so Gallery can list every folder and file in your storage.",
                Modifier.height(300.dp),
            )
            Button(onClick = {
                if (Permissions.needsSettingsForAllFiles) {
                    try {
                        settings.launch(Permissions.allFilesSettingsIntent(ctx))
                    } catch (e: ActivityNotFoundException) {
                        settings.launch(Permissions.allFilesFallbackIntent())
                    }
                } else legacy.launch(Permissions.legacyStoragePermissions())
            }) { Text("Allow access") }
        }
    }
}

// ---------- home ----------

private data class Quick(val label: String, val icon: ImageVector, val dir: File)

@Composable
private fun FilesHome(vm: MainViewModel) {
    val quick = remember {
        FileRepository.quickAccess().map { (label, dir) ->
            val icon = when (label) {
                "Camera" -> Icons.Outlined.PhotoCamera
                "Screenshots" -> Icons.Outlined.Screenshot
                "Downloads" -> Icons.Outlined.Download
                "Documents" -> Icons.Outlined.Description
                "Pictures" -> Icons.Outlined.Image
                "Music" -> Icons.Outlined.LibraryMusic
                "Movies" -> Icons.Outlined.Movie
                "WhatsApp" -> Icons.Outlined.Forum
                else -> Icons.Outlined.Folder
            }
            Quick(label, icon, dir)
        }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { ScreenHeader(title = "Files", subtitle = "Browse your storage") }
        items(vm.storageRoots, key = { it.dir.absolutePath }) { root ->
            StorageCard(root) { vm.openRoot(root) }
        }
        item { SectionTitle("Categories") }
        item {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FileCategory.entries.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { cat ->
                            CategoryTile(cat, Modifier.weight(1f)) { vm.openCategory(cat) }
                        }
                    }
                }
            }
        }
        if (quick.isNotEmpty()) {
            item { SectionTitle("Quick access") }
            items(quick, key = { it.dir.absolutePath }) { q ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { vm.openFolder(q.dir) }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconBadge(q.icon, MaterialTheme.colorScheme.primary)
                    Text(
                        q.label,
                        modifier = Modifier.padding(start = 14.dp).weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun StorageCard(root: StorageRoot, onClick: () -> Unit) {
    val ctx = LocalContext.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(
                    if (root.removable) Icons.Outlined.SdCard else Icons.Outlined.PhoneAndroid,
                    MaterialTheme.colorScheme.primary,
                )
                Column(Modifier.padding(start = 14.dp).weight(1f)) {
                    Text(root.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${Fmt.size(ctx, root.used)} used of ${Fmt.size(ctx, root.total)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(14.dp))
            LinearProgressIndicator(
                progress = { root.fraction },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                strokeCap = StrokeCap.Round,
                drawStopIndicator = {},
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "${Fmt.size(ctx, root.free)} free",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun categoryIcon(c: FileCategory): ImageVector = when (c) {
    FileCategory.IMAGES -> Icons.Outlined.Image
    FileCategory.VIDEOS -> Icons.Outlined.Movie
    FileCategory.AUDIO -> Icons.Outlined.MusicNote
    FileCategory.DOCUMENTS -> Icons.Outlined.Description
    FileCategory.ARCHIVES -> Icons.Outlined.FolderZip
    FileCategory.APKS -> Icons.Outlined.Android
}

private fun categoryColor(c: FileCategory): Color = when (c) {
    FileCategory.IMAGES -> Color(0xFF4C8DF6)
    FileCategory.VIDEOS -> Color(0xFFE5577A)
    FileCategory.AUDIO -> Color(0xFFF59E0B)
    FileCategory.DOCUMENTS -> Color(0xFF22A06B)
    FileCategory.ARCHIVES -> Color(0xFF8B5CF6)
    FileCategory.APKS -> Color(0xFF14B8A6)
}

@Composable
private fun CategoryTile(c: FileCategory, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier,
    ) {
        Column(
            Modifier.padding(vertical = 16.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IconBadge(categoryIcon(c), categoryColor(c))
            Spacer(Modifier.height(8.dp))
            Text(c.label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun IconBadge(icon: ImageVector, tint: Color) {
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(tint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
    }
}

// ---------- folder ----------

@Composable
private fun FolderView(
    vm: MainViewModel,
    loc: FilesLocation.Folder,
    onOpenViewer: (List<MediaItem>, Int) -> Unit,
) {
    val entries by produceState<List<FileEntry>?>(null, loc.dir, vm.filesRefresh, vm.showHidden, vm.sortMode) {
        value = vm.listFolder(loc.dir)
    }
    val isRoot = loc.dir.absolutePath == loc.root.dir.absolutePath
    var menu by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = if (isRoot) loc.root.name else loc.dir.name,
            subtitle = entries?.let { list ->
                val folders = list.count { it.isDirectory }
                "${Fmt.count(folders, "folder")} · ${Fmt.count(list.size - folders, "file")}"
            },
            navigationIcon = {
                IconButton(onClick = vm::filesBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "Options") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        SortMode.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = { Text(mode.label) },
                                onClick = { vm.sortMode = mode; menu = false },
                                trailingIcon = {
                                    if (vm.sortMode == mode) Icon(Icons.Filled.Check, null)
                                },
                            )
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Show hidden files") },
                            onClick = { vm.showHidden = !vm.showHidden; menu = false },
                            trailingIcon = { if (vm.showHidden) Icon(Icons.Filled.Check, null) },
                        )
                    }
                }
            },
        )
        Breadcrumbs(loc) { vm.openFolder(it) }

        val list = entries
        when {
            list == null -> Loading()
            list.isEmpty() -> EmptyState(
                Icons.Outlined.FolderOff,
                "Nothing here",
                "This folder is empty, or Android keeps it private.",
            )
            else -> FileList(vm, list, onOpenViewer)
        }
    }
}

@Composable
private fun Breadcrumbs(loc: FilesLocation.Folder, onClick: (File) -> Unit) {
    val crumbs = remember(loc.dir) {
        val out = mutableListOf(loc.root.name to loc.root.dir)
        var current = loc.root.dir
        loc.dir.absolutePath.removePrefix(loc.root.dir.absolutePath).split('/')
            .filter { it.isNotEmpty() }
            .forEach { seg -> current = File(current, seg); out += seg to current }
        out
    }
    val state = rememberLazyListState()
    LaunchedEffect(crumbs.size) { state.animateScrollToItem((crumbs.size - 1).coerceAtLeast(0)) }
    LazyRow(
        state = state,
        contentPadding = PaddingValues(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
    ) {
        itemsIndexed(crumbs, key = { _, c -> c.second.absolutePath }) { i, (name, dir) ->
            val last = i == crumbs.lastIndex
            Text(
                name,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !last) { onClick(dir) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelLarge,
                color = if (last) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (last) FontWeight.SemiBold else FontWeight.Normal,
            )
            if (!last) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight, null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// ---------- category ----------

@Composable
private fun CategoryView(
    vm: MainViewModel,
    category: FileCategory,
    onOpenViewer: (List<MediaItem>, Int) -> Unit,
) {
    val ctx = LocalContext.current
    val entries by produceState<List<FileEntry>?>(null, category, vm.filesRefresh) {
        value = vm.listCategory(category)
    }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = category.label,
            subtitle = entries?.let { list ->
                "${Fmt.count(list.size, "file")} · ${Fmt.size(ctx, list.sumOf { it.size })}"
            },
            navigationIcon = {
                IconButton(onClick = vm::filesBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
        )
        val list = entries
        when {
            list == null -> Loading()
            list.isEmpty() -> EmptyState(categoryIcon(category), "No ${category.label.lowercase()}", "Nothing of this kind on your phone yet.")
            else -> FileList(vm, list, onOpenViewer, showLocation = true)
        }
    }
}

// ---------- shared list ----------

@Composable
private fun Loading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.size(36.dp), strokeWidth = 3.dp)
    }
}

@Composable
private fun FileList(
    vm: MainViewModel,
    list: List<FileEntry>,
    onOpenViewer: (List<MediaItem>, Int) -> Unit,
    showLocation: Boolean = false,
) {
    val ctx = LocalContext.current
    var details by remember { mutableStateOf<FileEntry?>(null) }
    var toDelete by remember { mutableStateOf<FileEntry?>(null) }

    fun open(entry: FileEntry) {
        when (entry.type) {
            FileType.FOLDER -> vm.openFolder(entry.file)
            FileType.IMAGE -> {
                val images = list.filter { it.type == FileType.IMAGE }
                onOpenViewer(images.map { it.toMediaItem() }, images.indexOf(entry).coerceAtLeast(0))
            }
            else -> Intents.openWith(ctx, Uri.fromFile(entry.file), FileRepository.mimeOf(entry.name))
        }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        items(list, key = { it.path }) { entry ->
            FileRow(
                entry = entry,
                showLocation = showLocation,
                modifier = Modifier.animateItem(),
                onClick = { open(entry) },
                onDetails = { details = entry },
                onShare = { Intents.share(ctx, Uri.fromFile(entry.file), FileRepository.mimeOf(entry.name)) },
                onOpenWith = { Intents.openWith(ctx, Uri.fromFile(entry.file), FileRepository.mimeOf(entry.name)) },
                onDelete = { toDelete = entry },
            )
        }
    }

    details?.let { e ->
        AlertDialog(
            onDismissRequest = { details = null },
            confirmButton = { TextButton(onClick = { details = null }) { Text("Close") } },
            icon = { Icon(Icons.Outlined.Info, null) },
            title = { Text(e.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DetailLine("Type", if (e.isDirectory) "Folder" else e.type.name.lowercase().replaceFirstChar { it.uppercase() })
                    if (e.isDirectory) DetailLine("Contains", Fmt.count(e.childCount, "item"))
                    else DetailLine("Size", Fmt.size(ctx, e.size))
                    DetailLine("Modified", Fmt.dateTime(e.lastModified))
                    DetailLine("Location", e.file.parent ?: "")
                }
            },
        )
    }

    toDelete?.let { e ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            icon = { Icon(Icons.Outlined.Delete, null) },
            title = { Text("Delete this file?") },
            text = { Text("\"${e.name}\" will be permanently deleted from your phone.") },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancel") } },
            confirmButton = {
                TextButton(onClick = {
                    toDelete = null
                    vm.deleteFile(e) { ok ->
                        Toast.makeText(ctx, if (ok) "Deleted" else "Couldn't delete", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
        )
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun typeIcon(t: FileType): ImageVector = when (t) {
    FileType.FOLDER -> Icons.Outlined.Folder
    FileType.IMAGE -> Icons.Outlined.Image
    FileType.VIDEO -> Icons.Outlined.Movie
    FileType.AUDIO -> Icons.Outlined.MusicNote
    FileType.DOCUMENT -> Icons.Outlined.Description
    FileType.ARCHIVE -> Icons.Outlined.FolderZip
    FileType.APK -> Icons.Outlined.Android
    FileType.OTHER -> Icons.Outlined.InsertDriveFile
}

private fun typeColor(t: FileType): Color = when (t) {
    FileType.FOLDER -> Color(0xFF5B8DEF)
    FileType.IMAGE -> Color(0xFF4C8DF6)
    FileType.VIDEO -> Color(0xFFE5577A)
    FileType.AUDIO -> Color(0xFFF59E0B)
    FileType.DOCUMENT -> Color(0xFF22A06B)
    FileType.ARCHIVE -> Color(0xFF8B5CF6)
    FileType.APK -> Color(0xFF14B8A6)
    FileType.OTHER -> Color(0xFF8A8F98)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileRow(
    entry: FileEntry,
    showLocation: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
    onDetails: () -> Unit,
    onShare: () -> Unit,
    onOpenWith: () -> Unit,
    onDelete: () -> Unit,
) {
    val ctx = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    Box(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = { menu = true })
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (entry.type == FileType.IMAGE || entry.type == FileType.VIDEO) {
                val req = remember(entry.path) {
                    ImageRequest.Builder(ctx).data(entry.file).size(160).crossfade(150).build()
                }
                Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                ) {
                    AsyncImage(model = req, contentDescription = entry.name, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
            } else {
                IconBadge(typeIcon(entry.type), typeColor(entry.type))
            }
            Column(Modifier.padding(start = 14.dp).weight(1f)) {
                Text(
                    entry.name,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val sub = when {
                    entry.isDirectory -> "${Fmt.count(entry.childCount, "item")} · ${Fmt.date(entry.lastModified)}"
                    showLocation -> "${Fmt.size(ctx, entry.size)} · ${entry.file.parentFile?.name ?: ""}"
                    else -> "${Fmt.size(ctx, entry.size)} · ${Fmt.date(entry.lastModified)}"
                }
                Text(
                    sub,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (entry.isDirectory) {
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            if (!entry.isDirectory) {
                DropdownMenuItem(
                    text = { Text("Open with") },
                    leadingIcon = { Icon(Icons.Outlined.OpenInNew, null) },
                    onClick = { menu = false; onOpenWith() },
                )
                DropdownMenuItem(
                    text = { Text("Share") },
                    leadingIcon = { Icon(Icons.Outlined.Share, null) },
                    onClick = { menu = false; onShare() },
                )
            }
            DropdownMenuItem(
                text = { Text("Details") },
                leadingIcon = { Icon(Icons.Outlined.Info, null) },
                onClick = { menu = false; onDetails() },
            )
            if (!entry.isDirectory) {
                DropdownMenuItem(
                    text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                    leadingIcon = { Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.error) },
                    onClick = { menu = false; onDelete() },
                )
            }
        }
    }
}
