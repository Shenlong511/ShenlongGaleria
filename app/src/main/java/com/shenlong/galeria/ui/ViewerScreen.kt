@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.shenlong.galeria.ui

import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Switch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.shenlong.galeria.GalleryViewModel
import com.shenlong.galeria.R
import com.shenlong.galeria.data.MediaFile
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SLIDESHOW_DELAY_MS = 3000L

/**
 * Visor a pantalla completa: deslizar entre archivos, zoom con pellizco / doble toque,
 * reproductor de video, favoritos, compartir, detalles, presentación y eliminar.
 */
@Composable
fun ViewerScreen(
    vm: GalleryViewModel,
    items: List<MediaFile>,
    startKey: String,
    canModify: Boolean,
    onBack: () -> Unit,
) {
    // Tras eliminar el último elemento no queda nada que mostrar.
    if (items.isEmpty()) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val context = LocalContext.current
    val view = LocalView.current

    val startIndex = remember { items.indexOfFirst { it.key == startKey }.coerceAtLeast(0) }
    val pagerState = rememberPagerState(initialPage = startIndex) { items.size }

    var barsVisible by remember { mutableStateOf(true) }
    var slideshow by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    var zoomed by remember { mutableStateOf(false) }
    var videoOptions by remember { mutableStateOf(false) }
    var wallpaperDialog by remember { mutableStateOf(false) }
    var moreMenu by remember { mutableStateOf(false) }
    // Opciones de video (0 = normal, 4 = pantalla completa/zoom, 3 = rellenar/estirar, 1 = ancho, 2 = alto)
    var resizeMode by rememberSaveable { mutableIntStateOf(0) }
    var speed by rememberSaveable { mutableFloatStateOf(1f) }
    var loop by rememberSaveable { mutableStateOf(false) }
    var muted by rememberSaveable { mutableStateOf(false) }
    var landscape by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val current = items[pagerState.currentPage.coerceIn(0, items.lastIndex)]
    val isFavorite = current.key in vm.favorites

    val delete = rememberDeleteOrTrash(onDone = { vm.refresh() })

    // Barras del sistema: iconos claros sobre fondo negro y modo inmersivo al ocultar la interfaz.
    val controller: WindowInsetsControllerCompat? = remember(view) {
        context.findActivity()?.window?.let { WindowCompat.getInsetsController(it, view) }
    }
    DisposableEffect(controller) {
        val previous = controller?.isAppearanceLightStatusBars ?: false
        controller?.isAppearanceLightStatusBars = false
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        onDispose {
            controller?.isAppearanceLightStatusBars = previous
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }
    LaunchedEffect(barsVisible, controller) {
        if (barsVisible) controller?.show(WindowInsetsCompat.Type.systemBars())
        else controller?.hide(WindowInsetsCompat.Type.systemBars())
    }

    // Girar pantalla (para videos horizontales)
    val activity = remember(context) { context.findActivity() }
    LaunchedEffect(landscape) {
        activity?.requestedOrientation =
            if (landscape) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
    DisposableEffect(Unit) {
        onDispose { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    }

    // Presentación automática (da la vuelta al llegar al final).
    LaunchedEffect(slideshow, pagerState.currentPage) {
        if (slideshow && items.size > 1) {
            delay(SLIDESHOW_DELAY_MS)
            pagerState.animateScrollToPage((pagerState.currentPage + 1) % items.size)
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 1,
            userScrollEnabled = !zoomed,
            key = { index -> items.getOrNull(index)?.key ?: index },
        ) { page ->
            val item = items.getOrNull(page)
            if (item != null) {
                if (item.isVideo) {
                    VideoPage(
                        item = item,
                        isCurrent = page == pagerState.currentPage,
                        resizeMode = resizeMode,
                        speed = speed,
                        loop = loop,
                        muted = muted,
                        onControllerVisibility = { barsVisible = it },
                    )
                } else {
                    ZoomableImage(
                        uri = item.viewUri,
                        onTap = { barsVisible = !barsVisible },
                        onZoomChange = { zoomed = it },
                    )
                }
            }
        }

        // ---- Barra superior ----
        AnimatedVisibility(
            visible = barsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent)))
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = Color.White)
                }
                Text(
                    current.name,
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (current.isVideo) {
                    IconButton(onClick = { videoOptions = true }) {
                        Icon(Icons.Filled.Tune, stringResource(R.string.video_options), tint = Color.White)
                    }
                    IconButton(onClick = { shareMedia(context, listOf(current)) }) {
                        Icon(Icons.Filled.Share, stringResource(R.string.share), tint = Color.White)
                    }
                    Box {
                        IconButton(onClick = { moreMenu = true }) {
                            Icon(Icons.Filled.MoreVert, stringResource(R.string.more_options), tint = Color.White)
                        }
                        DropdownMenu(expanded = moreMenu, onDismissRequest = { moreMenu = false }) {
                            if (canModify) {
                                DropdownMenuItem(
                                    text = {
                                        Text(stringResource(if (isFavorite) R.string.favorite_remove else R.string.favorite_add))
                                    },
                                    onClick = { moreMenu = false; vm.toggleFavorites(listOf(current)) },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.info)) },
                                onClick = { moreMenu = false; showInfo = true },
                            )
                            if (canModify) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.delete)) },
                                    onClick = { moreMenu = false; delete(listOf(current)) },
                                )
                            }
                        }
                    }
                }
                Text(
                    stringResource(R.string.page_counter, pagerState.currentPage + 1, items.size),
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(end = 12.dp),
                )
            }
        }

        // ---- Barra inferior ----
        AnimatedVisibility(
            visible = barsVisible && !current.isVideo,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))))
                    .navigationBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (canModify) {
                    IconButton(onClick = { vm.toggleFavorites(listOf(current)) }) {
                        Icon(
                            if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            stringResource(if (isFavorite) R.string.favorite_remove else R.string.favorite_add),
                            tint = if (isFavorite) Color(0xFFFF4D8D) else Color.White,
                        )
                    }
                }
                IconButton(onClick = { shareMedia(context, listOf(current)) }) {
                    Icon(Icons.Filled.Share, stringResource(R.string.share), tint = Color.White)
                }
                if (items.size > 1) {
                    IconButton(onClick = {
                        slideshow = !slideshow
                        if (slideshow) barsVisible = false
                    }) {
                        Icon(
                            if (slideshow) Icons.Filled.Pause else Icons.Filled.Slideshow,
                            stringResource(if (slideshow) R.string.slideshow_stop else R.string.slideshow),
                            tint = Color.White,
                        )
                    }
                }
                if (!current.isVideo && !current.trashed) {
                    IconButton(onClick = { wallpaperDialog = true }) {
                        Icon(Icons.Filled.Wallpaper, stringResource(R.string.wallpaper), tint = Color.White)
                    }
                }
                IconButton(onClick = { showInfo = true }) {
                    Icon(Icons.Filled.Info, stringResource(R.string.info), tint = Color.White)
                }
                if (canModify) {
                    IconButton(onClick = { delete(listOf(current)) }) {
                        Icon(Icons.Filled.Delete, stringResource(R.string.delete), tint = Color.White)
                    }
                }
            }
        }
    }

    // Tocar la pantalla durante una presentación la detiene (y muestra la interfaz).
    LaunchedEffect(barsVisible) {
        if (barsVisible) slideshow = false
    }

    if (showInfo) {
        DetailsDialog(current, onDismiss = { showInfo = false })
    }

    if (videoOptions) {
        VideoOptionsDialog(
            resizeMode = resizeMode, onResize = { resizeMode = it },
            speed = speed, onSpeed = { speed = it },
            loop = loop, onLoop = { loop = it },
            muted = muted, onMuted = { muted = it },
            landscape = landscape, onLandscape = { landscape = it },
            onDismiss = { videoOptions = false },
        )
    }

    if (wallpaperDialog) {
        WallpaperDialog(
            onPick = { target ->
                wallpaperDialog = false
                scope.launch {
                    val ok = setWallpaper(context, current.uri, target)
                    toast(context, if (ok) R.string.wallpaper_done else R.string.wallpaper_error)
                }
            },
            onSystem = {
                wallpaperDialog = false
                openSystemWallpaperEditor(context, current)
            },
            onDismiss = { wallpaperDialog = false },
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Imagen con zoom
// ---------------------------------------------------------------------------------------------

@Composable
private fun ZoomableImage(uri: Uri, onTap: () -> Unit, onZoomChange: (Boolean) -> Unit) {
    val context = LocalContext.current
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    DisposableEffect(Unit) { onDispose { onZoomChange(false) } }

    fun clamp(o: Offset, s: Float): Offset {
        val maxX = boxSize.width * (s - 1f) / 2f
        val maxY = boxSize.height * (s - 1f) / 2f
        return Offset(o.x.coerceIn(-maxX, maxX), o.y.coerceIn(-maxY, maxY))
    }

    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { boxSize = it }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = {
                        if (scale > 1f) {
                            scale = 1f
                            offset = Offset.Zero
                            onZoomChange(false)
                        } else {
                            scale = 2.5f
                            onZoomChange(true)
                        }
                    },
                )
            }
            .pointerInput(Unit) {
                // Solo "consume" los gestos si hay zoom o dos dedos, para no bloquear el deslizar entre fotos.
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val multiTouch = event.changes.count { it.pressed } > 1
                        if (multiTouch || scale > 1f) {
                            val zoomChange = event.calculateZoom()
                            val pan = event.calculatePan()
                            val newScale = (scale * zoomChange).coerceIn(1f, 6f)
                            scale = newScale
                            offset = if (newScale > 1f) clamp(offset + pan, newScale) else Offset.Zero
                            onZoomChange(newScale > 1f)
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context).data(uri).size(2048).build(),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Video (Media3 / ExoPlayer)
// ---------------------------------------------------------------------------------------------

@Composable
private fun VideoPage(
    item: MediaFile,
    isCurrent: Boolean,
    resizeMode: Int,
    speed: Float,
    loop: Boolean,
    muted: Boolean,
    onControllerVisibility: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        if (isCurrent) {
            val player = remember(item.uri) {
                ExoPlayer.Builder(context).build().apply {
                    setMediaItem(androidx.media3.common.MediaItem.fromUri(item.viewUri))
                    prepare()
                    playWhenReady = false
                }
            }
            DisposableEffect(player) { onDispose { player.release() } }
            LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { player.pause() }

            // Velocidad, repetir y silenciar
            LaunchedEffect(player, speed, loop, muted) {
                player.setPlaybackSpeed(speed)
                player.repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                player.volume = if (muted) 0f else 1f
            }
            LaunchedEffect(player) { onControllerVisibility(true) }

            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        this.player = player
                        useController = true
                        // Las barras de la app se muestran/ocultan junto con los controles del reproductor
                        setControllerVisibilityListener(
                            PlayerView.ControllerVisibilityListener { v -> onControllerVisibility(v == View.VISIBLE) },
                        )
                    }
                },
                update = {
                    it.player = player
                    it.resizeMode = resizeMode
                },
                modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            )
        } else {
            Thumb(item, Modifier.fillMaxSize(), contentScale = ContentScale.Fit, px = 720)
            Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(64.dp))
        }
    }
}

@Composable
private fun VideoOptionsDialog(
    resizeMode: Int, onResize: (Int) -> Unit,
    speed: Float, onSpeed: (Float) -> Unit,
    loop: Boolean, onLoop: (Boolean) -> Unit,
    muted: Boolean, onMuted: (Boolean) -> Unit,
    landscape: Boolean, onLandscape: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    // Modos de PlayerView: 0 = ajustar (normal), 4 = zoom (pantalla completa), 3 = estirar (rellenar)
    val sizes = listOf(
        R.string.rs_normal to 0,
        R.string.rs_fullscreen to 4,
        R.string.rs_fill to 3,
        R.string.rs_fit_width to 1,
        R.string.rs_fit_height to 2,
    )
    val speeds = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.video_options)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OptionLabel(stringResource(R.string.video_size))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    sizes.forEach { (label, mode) ->
                        FilterChip(
                            selected = resizeMode == mode,
                            onClick = { onResize(mode) },
                            label = { Text(stringResource(label)) },
                        )
                    }
                }

                OptionLabel(stringResource(R.string.video_speed))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    speeds.forEach { v ->
                        FilterChip(
                            selected = speed == v,
                            onClick = { onSpeed(v) },
                            label = { Text(if (v == v.toInt().toFloat()) "${v.toInt()}x" else "${v}x") },
                        )
                    }
                }

                Spacer(Modifier.padding(top = 8.dp))
                SwitchOption(stringResource(R.string.video_loop), loop, onLoop)
                SwitchOption(stringResource(R.string.video_mute), muted, onMuted)
                SwitchOption(stringResource(R.string.video_landscape), landscape, onLandscape)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

@Composable
private fun OptionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp, bottom = 6.dp),
    )
}

@Composable
private fun SwitchOption(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, onValueChange = onChange, role = Role.Switch)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

// ---------------------------------------------------------------------------------------------
// Fondo de pantalla
// ---------------------------------------------------------------------------------------------

@Composable
private fun WallpaperDialog(
    onPick: (WallpaperTarget) -> Unit,
    onSystem: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.wallpaper)) },
        text = {
            Column {
                TextButton(onClick = { onPick(WallpaperTarget.HOME) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.wallpaper_home), Modifier.fillMaxWidth())
                }
                TextButton(onClick = { onPick(WallpaperTarget.LOCK) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.wallpaper_lock), Modifier.fillMaxWidth())
                }
                TextButton(onClick = { onPick(WallpaperTarget.BOTH) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.wallpaper_both), Modifier.fillMaxWidth())
                }
                TextButton(onClick = onSystem, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.wallpaper_system), Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

// ---------------------------------------------------------------------------------------------
// Detalles
// ---------------------------------------------------------------------------------------------

@Composable
private fun DetailsDialog(file: MediaFile, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.details)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DetailRow(stringResource(R.string.d_name), file.name)
                file.path?.let { DetailRow(stringResource(R.string.d_path), it) }
                DetailRow(stringResource(R.string.d_type), file.mime)
                if (file.size > 0) DetailRow(stringResource(R.string.d_size), formatSize(context, file.size))
                if (file.width > 0 && file.height > 0) {
                    DetailRow(stringResource(R.string.d_resolution), "${file.width} × ${file.height}")
                }
                if (file.date > 0) DetailRow(stringResource(R.string.d_date), formatDate(file.date))
                if (file.isVideo && file.durationMs > 0) {
                    DetailRow(stringResource(R.string.d_duration), formatDuration(file.durationMs))
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
