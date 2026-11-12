package com.pankqx.gallery.ui

import android.app.Application
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pankqx.gallery.data.Album
import com.pankqx.gallery.data.FileCategory
import com.pankqx.gallery.data.FileEntry
import com.pankqx.gallery.data.FileRepository
import com.pankqx.gallery.data.FilesLocation
import com.pankqx.gallery.data.MediaItem
import com.pankqx.gallery.data.MediaRepository
import com.pankqx.gallery.data.PhotoSection
import com.pankqx.gallery.data.SortMode
import com.pankqx.gallery.data.StorageRoot
import com.pankqx.gallery.util.Permissions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class Phase { Loading, NeedsPermission, Ready }

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = MediaRepository(app)
    private val ctx get() = getApplication<Application>()

    // --- app state ---
    var phase by mutableStateOf(Phase.Loading); private set
    var hasMedia by mutableStateOf(false); private set
    var hasAllFiles by mutableStateOf(false); private set
    var foundCount by mutableIntStateOf(-1); private set

    // --- photos ---
    var photos by mutableStateOf<List<MediaItem>>(emptyList()); private set
    var sections by mutableStateOf<List<PhotoSection>>(emptyList()); private set
    var albums by mutableStateOf<List<Album>>(emptyList()); private set
    var gridColumns by mutableIntStateOf(4); private set
    var tab by mutableIntStateOf(0)

    // --- viewer ---
    val viewerItems = mutableStateListOf<MediaItem>()
    var viewerStart by mutableIntStateOf(0); private set

    // --- files ---
    var filesLocation by mutableStateOf<FilesLocation>(FilesLocation.Home); private set
    var storageRoots by mutableStateOf<List<StorageRoot>>(emptyList()); private set
    var showHidden by mutableStateOf(false)
    var sortMode by mutableStateOf(SortMode.NAME)
    var filesRefresh by mutableIntStateOf(0); private set

    private var started = false
    private var observerRegistered = false
    private var reloadJob: Job? = null

    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = scheduleReload()
    }

    fun onResume() {
        hasMedia = Permissions.hasMedia(ctx)
        hasAllFiles = Permissions.hasAllFiles(ctx)
        if (!started) {
            started = true
            viewModelScope.launch {
                if (hasMedia) loadAll(minDuration = 1300) else {
                    delay(700)
                    phase = Phase.NeedsPermission
                }
            }
        } else if (phase == Phase.Ready) {
            scheduleReload()
        }
        if (hasAllFiles) {
            storageRoots = FileRepository.storageRoots(ctx)
            filesRefresh++
        }
    }

    fun continueFromPermissions() {
        if (!hasMedia) return
        phase = Phase.Loading
        viewModelScope.launch { loadAll(minDuration = 1000) }
    }

    private suspend fun loadAll(minDuration: Long) {
        val start = SystemClock.elapsedRealtime()
        reloadMedia()
        foundCount = photos.size
        val elapsed = SystemClock.elapsedRealtime() - start
        if (elapsed < minDuration) delay(minDuration - elapsed)
        phase = Phase.Ready
        if (!observerRegistered) {
            observerRegistered = true
            ctx.contentResolver.registerContentObserver(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true, observer
            )
        }
    }

    private suspend fun reloadMedia() {
        val items = repo.loadPhotos()
        val (s, a) = withContext(Dispatchers.Default) {
            repo.buildSections(items) to repo.buildAlbums(items)
        }
        photos = items
        sections = s
        albums = a
    }

    private fun scheduleReload() {
        reloadJob?.cancel()
        reloadJob = viewModelScope.launch {
            delay(600)
            reloadMedia()
        }
    }

    fun cycleColumns() {
        gridColumns = when (gridColumns) { 3 -> 4; 4 -> 5; else -> 3 }
    }

    // --- viewer ---
    fun openViewer(items: List<MediaItem>, index: Int) {
        viewerItems.clear()
        viewerItems.addAll(items)
        viewerStart = index
    }

    fun deletePhoto(item: MediaItem, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = repo.delete(item)
            if (ok) {
                viewerItems.remove(item)
                reloadMedia()
                filesRefresh++
            }
            onResult(ok)
        }
    }

    // --- files ---
    fun openRoot(root: StorageRoot) {
        filesLocation = FilesLocation.Folder(root.dir, root)
    }

    fun openFolder(dir: File) {
        val root = when (val l = filesLocation) {
            is FilesLocation.Folder -> l.root
            else -> storageRoots.firstOrNull { dir.absolutePath.startsWith(it.dir.absolutePath) }
        } ?: storageRoots.firstOrNull() ?: return
        filesLocation = FilesLocation.Folder(dir, root)
    }

    fun openCategory(category: FileCategory) {
        filesLocation = FilesLocation.Category(category)
    }

    fun filesBack() {
        filesLocation = when (val l = filesLocation) {
            is FilesLocation.Folder ->
                if (l.dir.absolutePath == l.root.dir.absolutePath) FilesLocation.Home
                else FilesLocation.Folder(l.dir.parentFile ?: l.root.dir, l.root)
            is FilesLocation.Category -> FilesLocation.Home
            FilesLocation.Home -> FilesLocation.Home
        }
    }

    suspend fun listFolder(dir: File): List<FileEntry> =
        FileRepository.list(dir, showHidden, sortMode)

    suspend fun listCategory(category: FileCategory): List<FileEntry> =
        FileRepository.queryCategory(ctx, category)

    fun deleteFile(entry: FileEntry, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = FileRepository.deleteFile(ctx, entry)
            if (ok) filesRefresh++
            onResult(ok)
        }
    }

    override fun onCleared() {
        if (observerRegistered) ctx.contentResolver.unregisterContentObserver(observer)
    }
}
