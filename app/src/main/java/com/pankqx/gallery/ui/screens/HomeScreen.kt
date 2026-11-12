package com.pankqx.gallery.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pankqx.gallery.data.Album
import com.pankqx.gallery.data.FilesLocation
import com.pankqx.gallery.data.MediaItem
import com.pankqx.gallery.data.PhotoSection
import com.pankqx.gallery.ui.MainViewModel
import com.pankqx.gallery.ui.components.EmptyState
import com.pankqx.gallery.ui.components.PhotoThumb
import com.pankqx.gallery.ui.components.ScreenHeader
import com.pankqx.gallery.ui.components.thumbKey
import com.pankqx.gallery.util.Fmt

private data class Tab(val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

private val tabs = listOf(
    Tab("Photos", Icons.Outlined.PhotoLibrary, Icons.Filled.PhotoLibrary),
    Tab("Albums", Icons.Outlined.Collections, Icons.Filled.Collections),
    Tab("Files", Icons.Outlined.Folder, Icons.Filled.Folder),
)

@Composable
fun HomeScreen(
    vm: MainViewModel,
    onOpenViewer: (List<MediaItem>, Int) -> Unit,
    onOpenAlbum: (Long) -> Unit,
) {
    val photosGrid = rememberLazyGridState()
    val albumsGrid = rememberLazyGridState()

    BackHandler(enabled = vm.tab != 0 && vm.filesLocation == FilesLocation.Home) { vm.tab = 0 }

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { i, t ->
                    val selected = vm.tab == i
                    NavigationBarItem(
                        selected = selected,
                        onClick = { vm.tab = i },
                        icon = { Icon(if (selected) t.selectedIcon else t.icon, contentDescription = t.label) },
                        label = { Text(t.label) },
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding())) {
            AnimatedContent(
                targetState = vm.tab,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (fadeIn(tween(240)) + slideInHorizontally(tween(240)) { w -> dir * w / 10 }) togetherWith
                        fadeOut(tween(150))
                },
                label = "tabs",
            ) { tab ->
                when (tab) {
                    0 -> PhotosTab(vm, photosGrid, onOpenViewer)
                    1 -> AlbumsTab(vm, albumsGrid, onOpenAlbum)
                    else -> FilesScreen(vm, onOpenViewer)
                }
            }
        }
    }
}

@Composable
private fun PhotosTab(
    vm: MainViewModel,
    gridState: LazyGridState,
    onOpenViewer: (List<MediaItem>, Int) -> Unit,
) {
    val all = vm.photos
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Photos",
            subtitle = Fmt.count(all.size, "photo"),
            actions = {
                IconButton(onClick = vm::cycleColumns) {
                    Icon(Icons.Outlined.GridView, contentDescription = "Change grid size")
                }
            },
        )
        if (all.isEmpty()) {
            EmptyState(Icons.Outlined.PhotoLibrary, "No photos yet", "Photos you take or download will show up here.")
        } else {
            SectionedGrid(vm.sections, all, vm.gridColumns, gridState, onOpenViewer)
        }
    }
}

@Composable
private fun SectionedGrid(
    sections: List<PhotoSection>,
    all: List<MediaItem>,
    columns: Int,
    gridState: LazyGridState,
    onOpenViewer: (List<MediaItem>, Int) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        state = gridState,
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        contentPadding = PaddingValues(bottom = 12.dp),
    ) {
        var offset = 0
        sections.forEach { section ->
            val start = offset
            item(key = "h_${section.key}", span = { GridItemSpan(maxLineSpan) }, contentType = "header") {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 8.dp),
                ) {
                    Text(
                        section.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "${section.items.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            itemsIndexed(
                section.items,
                key = { _, m -> m.id },
                contentType = { _, _ -> "photo" },
            ) { i, m ->
                PhotoThumb(m, Modifier.animateItem()) { onOpenViewer(all, start + i) }
            }
            offset += section.items.size
        }
    }
}

@Composable
private fun AlbumsTab(vm: MainViewModel, gridState: LazyGridState, onOpenAlbum: (Long) -> Unit) {
    val albums = vm.albums
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(title = "Albums", subtitle = Fmt.count(albums.size, "album"))
        if (albums.isEmpty()) {
            EmptyState(Icons.Outlined.Collections, "No albums", "Folders that contain photos appear here as albums.")
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                state = gridState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                items(albums, key = { it.id }) { album ->
                    AlbumCard(album, Modifier.animateItem()) { onOpenAlbum(album.id) }
                }
            }
        }
    }
}

@Composable
private fun AlbumCard(album: Album, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val ctx = LocalContext.current
    val request = remember(album.cover.uri) {
        ImageRequest.Builder(ctx)
            .data(album.cover.uri)
            .memoryCacheKey(thumbKey(album.cover))
            .size(480)
            .crossfade(180)
            .build()
    }
    Column(modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick)) {
        AsyncImage(
            model = request,
            contentDescription = album.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(20.dp)),
        )
        Text(
            album.name,
            modifier = Modifier.padding(start = 4.dp, top = 8.dp),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            Fmt.count(album.items.size, "photo"),
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun AlbumDetailScreen(
    vm: MainViewModel,
    albumId: Long,
    onBack: () -> Unit,
    onOpenViewer: (List<MediaItem>, Int) -> Unit,
) {
    val album = vm.albums.firstOrNull { it.id == albumId }
    val grid = rememberLazyGridState()
    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        ScreenHeader(
            title = album?.name ?: "Album",
            subtitle = album?.let { Fmt.count(it.items.size, "photo") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(onClick = vm::cycleColumns) {
                    Icon(Icons.Outlined.GridView, contentDescription = "Change grid size")
                }
            },
        )
        if (album == null || album.items.isEmpty()) {
            EmptyState(Icons.Outlined.Collections, "Album is empty", "There are no photos here anymore.")
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(vm.gridColumns),
                state = grid,
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                itemsIndexed(album.items, key = { _, m -> m.id }) { i, m ->
                    PhotoThumb(m, Modifier.animateItem()) { onOpenViewer(album.items, i) }
                }
            }
        }
    }
}
