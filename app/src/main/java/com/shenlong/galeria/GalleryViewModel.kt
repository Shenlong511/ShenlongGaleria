package com.shenlong.galeria

import android.app.Application
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shenlong.galeria.data.Album
import com.shenlong.galeria.data.MediaFile
import com.shenlong.galeria.data.MediaRepository
import com.shenlong.galeria.data.Prefs
import com.shenlong.galeria.data.SOURCE_ALL
import com.shenlong.galeria.data.SOURCE_FAVORITES
import com.shenlong.galeria.data.SOURCE_TRASH
import com.shenlong.galeria.data.SortField
import com.shenlong.galeria.data.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class GalleryViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = MediaRepository(app)
    private val prefs = Prefs(app)

    // ---- Estado observable por Compose --------------------------------------------------------
    var allMedia by mutableStateOf<List<MediaFile>>(emptyList())
        private set
    var trashed by mutableStateOf<List<MediaFile>>(emptyList())
        private set
    var loading by mutableStateOf(true)
        private set

    /** La papelera del sistema existe desde Android 11 (API 30). */
    val trashSupported: Boolean = Build.VERSION.SDK_INT >= 30

    var favorites by mutableStateOf(prefs.favorites)
        private set
    var hiddenAlbums by mutableStateOf(prefs.hiddenAlbums)
        private set

    var themeMode by mutableStateOf(prefs.themeMode)
        private set
    var columns by mutableIntStateOf(prefs.columns)
        private set
    var albumColumns by mutableIntStateOf(prefs.albumColumns)
        private set
    var sortField by mutableStateOf(prefs.sortField)
        private set
    var sortDescending by mutableStateOf(prefs.sortDescending)
        private set
    var showVideos by mutableStateOf(prefs.showVideos)
        private set

    // ---- Listas derivadas (se recalculan solo cuando cambia algo) -----------------------------
    private val sortedAll: List<MediaFile> by derivedStateOf {
        val base = allMedia.filter { showVideos || !it.isVideo }
        val sorted = when (sortField) {
            SortField.DATE -> base.sortedBy { it.date }
            SortField.NAME -> base.sortedBy { it.name.lowercase() }
            SortField.SIZE -> base.sortedBy { it.size }
        }
        if (sortDescending) sorted.asReversed() else sorted
    }

    /** Todos los medios visibles (sin los álbumes ocultos), ya ordenados. */
    val media: List<MediaFile> by derivedStateOf {
        sortedAll.filter { it.bucketId.toString() !in hiddenAlbums }
    }

    val favoriteMedia: List<MediaFile> by derivedStateOf {
        media.filter { it.key in favorites }
    }

    val albums: List<Album> by derivedStateOf { buildAlbums(media) }

    val hiddenAlbumList: List<Album> by derivedStateOf {
        buildAlbums(sortedAll.filter { it.bucketId.toString() in hiddenAlbums })
    }

    // ---- Carga y observación de MediaStore -----------------------------------------------------
    private var loadJob: Job? = null

    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            refresh(debounceMs = 400)
        }
    }

    init {
        val resolver = app.contentResolver
        resolver.registerContentObserver(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true, observer)
        resolver.registerContentObserver(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true, observer)
        refresh()
    }

    override fun onCleared() {
        getApplication<Application>().contentResolver.unregisterContentObserver(observer)
    }

    fun refresh(debounceMs: Long = 0) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (debounceMs > 0) delay(debounceMs)
            allMedia = repo.loadAll()
            trashed = repo.loadTrashed()
            loading = false
        }
    }

    fun externalFile(uri: Uri): MediaFile = repo.fromExternalUri(uri)

    // ---- Consultas -----------------------------------------------------------------------------
    fun itemsFor(source: String): List<MediaFile> = when (source) {
        SOURCE_ALL -> media
        SOURCE_FAVORITES -> favoriteMedia
        SOURCE_TRASH -> trashed
        else -> media.filter { it.bucketId.toString() == source }
    }

    fun albumName(source: String): String =
        allMedia.firstOrNull { it.bucketId.toString() == source }?.bucketName.orEmpty()

    private fun buildAlbums(list: List<MediaFile>): List<Album> =
        list.groupBy { it.bucketId }
            .map { (id, items) ->
                val cover = items.maxByOrNull { it.date } ?: items.first()
                Album(id = id, name = items.first().bucketName, count = items.size, cover = cover)
            }
            .sortedByDescending { it.cover.date }

    // ---- Acciones ------------------------------------------------------------------------------
    fun toggleFavorites(files: Collection<MediaFile>) {
        val keys = files.map { it.key }
        val allAreFav = keys.isNotEmpty() && keys.all { it in favorites }
        val updated = if (allAreFav) favorites - keys.toSet() else favorites + keys
        favorites = updated
        prefs.favorites = updated
    }

    fun hideAlbum(id: Long) {
        val updated = hiddenAlbums + id.toString()
        hiddenAlbums = updated
        prefs.hiddenAlbums = updated
    }

    fun unhideAlbum(id: Long) {
        val updated = hiddenAlbums - id.toString()
        hiddenAlbums = updated
        prefs.hiddenAlbums = updated
    }

    fun updateThemeMode(v: ThemeMode) { themeMode = v; prefs.themeMode = v }
    fun updateColumns(v: Int) { columns = v; prefs.columns = v }
    fun updateAlbumColumns(v: Int) { albumColumns = v; prefs.albumColumns = v }
    fun updateSortField(v: SortField) { sortField = v; prefs.sortField = v }
    fun updateSortDescending(v: Boolean) { sortDescending = v; prefs.sortDescending = v }
    fun updateShowVideos(v: Boolean) { showVideos = v; prefs.showVideos = v }
}
