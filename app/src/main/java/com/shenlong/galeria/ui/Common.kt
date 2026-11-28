package com.shenlong.galeria.ui

import android.app.Activity
import android.app.RecoverableSecurityException
import android.app.WallpaperManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.shenlong.galeria.R
import com.shenlong.galeria.data.MediaFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import java.util.Locale

// ---- Marca ----------------------------------------------------------------------------------

private const val TITLE_ASPECT = 1600f / 251f

/** El título neón "SHENLONG GALERÍA" (PNG con transparencia, sin recuadro). */
@Composable
fun BrandTitle(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.title_shenlong),
        contentDescription = stringResource(R.string.app_name),
        contentScale = ContentScale.Fit,
        modifier = modifier.height(42.dp).aspectRatio(TITLE_ASPECT),
    )
}

@Composable
fun EmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.Filled.PhotoLibrary,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.outline,
        )
        Text(
            stringResource(R.string.empty_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            stringResource(R.string.empty_text),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

// ---- Miniaturas -----------------------------------------------------------------------------

@Composable
fun Thumb(
    file: MediaFile,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    px: Int = 360,
) {
    val context = LocalContext.current
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
        AsyncImage(
            model = ImageRequest.Builder(context).data(file.viewUri).size(px).build(),
            contentDescription = file.name,
            contentScale = contentScale,
            modifier = Modifier.fillMaxSize(),
        )
        if (file.isVideo) {
            Row(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.PlayArrow, null, Modifier.size(14.dp), tint = Color.White)
                if (file.durationMs > 0) {
                    Text(formatDuration(file.durationMs), color = Color.White, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

// ---- Formato --------------------------------------------------------------------------------

fun formatDuration(ms: Long): String {
    val total = ms / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) String.format(Locale.getDefault(), "%d:%02d:%02d", h, m, s)
    else String.format(Locale.getDefault(), "%d:%02d", m, s)
}

fun formatDate(ms: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(ms))

fun formatSize(context: Context, bytes: Long): String = Formatter.formatShortFileSize(context, bytes)

// ---- Utilidades de Android ------------------------------------------------------------------

fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

fun shareMedia(context: Context, items: List<MediaFile>) {
    if (items.isEmpty()) return
    val intent = if (items.size == 1) {
        Intent(Intent.ACTION_SEND).apply {
            type = items[0].mime
            putExtra(Intent.EXTRA_STREAM, items[0].uri)
        }
    } else {
        Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = when {
                items.all { it.isVideo } -> "video/*"
                items.none { it.isVideo } -> "image/*"
                else -> "*/*"
            }
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList<Uri>(items.map { it.uri }))
        }
    }
    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(intent, null))
}

/**
 * Devuelve una función para eliminar archivos.
 * - Android 11+: diálogo del sistema (createDeleteRequest), que ya pide confirmación.
 * - Android 10 y anteriores: diálogo propio y borrado directo (con el permiso extra de Android 10 si hace falta).
 * [onDone] se llama cuando terminó el borrado.
 */
@Composable
fun rememberDeleteAction(onDone: () -> Unit): (List<MediaFile>) -> Unit {
    val context = LocalContext.current
    val currentOnDone by rememberUpdatedState(onDone)
    var confirm by remember { mutableStateOf<List<MediaFile>?>(null) }
    var legacyQueue by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var runLegacy: (List<Uri>) -> Unit = {}

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            if (legacyQueue.isNotEmpty()) runLegacy(legacyQueue) else currentOnDone()
        } else {
            legacyQueue = emptyList()
        }
    }

    runLegacy = { uris ->
        val remaining = uris.toMutableList()
        var launched = false
        while (remaining.isNotEmpty() && !launched) {
            val uri = remaining.first()
            try {
                context.contentResolver.delete(uri, null, null)
                remaining.removeAt(0)
            } catch (e: SecurityException) {
                val sender = if (Build.VERSION.SDK_INT >= 29 && e is RecoverableSecurityException) {
                    e.userAction.actionIntent.intentSender
                } else null
                if (sender != null) {
                    legacyQueue = remaining.toList()
                    launcher.launch(IntentSenderRequest.Builder(sender).build())
                    launched = true
                } else {
                    remaining.removeAt(0)
                }
            }
        }
        if (!launched) {
            legacyQueue = emptyList()
            currentOnDone()
        }
    }

    val pending = confirm
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(stringResource(R.string.delete_title)) },
            text = { Text(stringResource(R.string.delete_message, pending.size)) },
            confirmButton = {
                TextButton(onClick = {
                    confirm = null
                    runLegacy(pending.map { it.uri })
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirm = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    return { items ->
        if (items.isNotEmpty()) {
            if (Build.VERSION.SDK_INT >= 30) {
                val request = MediaStore.createDeleteRequest(context.contentResolver, items.map { it.uri })
                launcher.launch(IntentSenderRequest.Builder(request.intentSender).build())
            } else {
                confirm = items
            }
        }
    }
}


/**
 * Mover a la papelera (trash = true) o restaurar (trash = false). Solo Android 11+.
 * Usa el diálogo del sistema, que pide confirmación. [onDone] se llama al terminar.
 */
@Composable
fun rememberTrashAction(onDone: () -> Unit): (List<MediaFile>, Boolean) -> Unit {
    val context = LocalContext.current
    val currentOnDone by rememberUpdatedState(onDone)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) currentOnDone()
    }
    return { items, trash ->
        if (Build.VERSION.SDK_INT >= 30 && items.isNotEmpty()) {
            val request = MediaStore.createTrashRequest(context.contentResolver, items.map { it.uri }, trash)
            launcher.launch(IntentSenderRequest.Builder(request.intentSender).build())
        }
    }
}

/** "Eliminar" normal: a la papelera en Android 11+; definitivo (con confirmación) en versiones anteriores. */
@Composable
fun rememberDeleteOrTrash(onDone: () -> Unit): (List<MediaFile>) -> Unit {
    val trash = rememberTrashAction(onDone)
    val delete = rememberDeleteAction(onDone)
    return { items ->
        if (Build.VERSION.SDK_INT >= 30) trash(items, true) else delete(items)
    }
}

// ---- Fondo de pantalla ------------------------------------------------------------------------

enum class WallpaperTarget { HOME, LOCK, BOTH }

/** Establece la imagen como fondo de inicio, de bloqueo o ambos. Devuelve true si funcionó. */
suspend fun setWallpaper(context: Context, uri: Uri, target: WallpaperTarget): Boolean =
    withContext(Dispatchers.IO) {
        try {
            val manager = WallpaperManager.getInstance(context)
            val flags = when (target) {
                WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
                WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
            }
            val stream = context.contentResolver.openInputStream(uri) ?: return@withContext false
            stream.use { manager.setStream(it, null, true, flags) }
            true
        } catch (e: Exception) {
            false
        }
    }

fun toast(context: Context, resId: Int) {
    Toast.makeText(context, resId, Toast.LENGTH_SHORT).show()
}

/** Abre el editor del sistema ("Establecer como…") para recortar y elegir pantalla. */
fun openSystemWallpaperEditor(context: Context, file: MediaFile) {
    val intent = Intent(Intent.ACTION_ATTACH_DATA).apply {
        setDataAndType(file.uri, file.mime)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(Intent.createChooser(intent, null))
    } catch (e: Exception) {
        toast(context, R.string.wallpaper_error)
    }
}
