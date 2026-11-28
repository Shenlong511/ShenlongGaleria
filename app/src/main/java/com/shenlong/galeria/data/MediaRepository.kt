package com.shenlong.galeria.data

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Lee fotos y videos del dispositivo usando MediaStore. */
class MediaRepository(private val context: Context) {

    suspend fun loadAll(): List<MediaFile> = withContext(Dispatchers.IO) {
        try {
            query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, isVideo = false, trashed = false) +
                query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, isVideo = true, trashed = false)
        } catch (e: SecurityException) {
            emptyList() // todavía sin permiso
        }
    }

    /** Elementos en la papelera del sistema (solo Android 11 o superior). */
    suspend fun loadTrashed(): List<MediaFile> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < 30) return@withContext emptyList()
        try {
            query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, isVideo = false, trashed = true) +
                query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, isVideo = true, trashed = true)
        } catch (e: Exception) {
            emptyList()
        }
    }

    @Suppress("DEPRECATION")
    private fun query(collection: Uri, isVideo: Boolean, trashed: Boolean): List<MediaFile> {
        val withTrash = trashed && Build.VERSION.SDK_INT >= 30
        val projection = mutableListOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.DATE_ADDED,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.WIDTH,
            MediaStore.MediaColumns.HEIGHT,
            MediaStore.MediaColumns.DATA,
            COL_DATE_TAKEN,
            COL_BUCKET_ID,
            COL_BUCKET_NAME,
        )
        if (isVideo) projection += MediaStore.Video.VideoColumns.DURATION
        if (withTrash) projection += MediaStore.MediaColumns.DATE_EXPIRES

        val args = Bundle().apply {
            putString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER, "${MediaStore.MediaColumns.DATE_ADDED} DESC")
            if (withTrash) putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_ONLY)
        }

        val out = ArrayList<MediaFile>()
        context.contentResolver.query(collection, projection.toTypedArray(), args, null)?.use { c ->
            val iId = c.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val iName = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val iMime = c.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
            val iAdded = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
            val iSize = c.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            val iW = c.getColumnIndexOrThrow(MediaStore.MediaColumns.WIDTH)
            val iH = c.getColumnIndexOrThrow(MediaStore.MediaColumns.HEIGHT)
            val iData = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DATA)
            val iTaken = c.getColumnIndexOrThrow(COL_DATE_TAKEN)
            val iBucket = c.getColumnIndexOrThrow(COL_BUCKET_ID)
            val iBucketName = c.getColumnIndexOrThrow(COL_BUCKET_NAME)
            val iDur = if (isVideo) c.getColumnIndexOrThrow(MediaStore.Video.VideoColumns.DURATION) else -1
            val iExp = if (withTrash) c.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_EXPIRES) else -1

            while (c.moveToNext()) {
                val id = c.getLong(iId)
                val added = c.getLong(iAdded) * 1000L
                val taken = c.getLong(iTaken)
                out += MediaFile(
                    id = id,
                    uri = ContentUris.withAppendedId(collection, id),
                    name = c.getString(iName) ?: "",
                    mime = c.getString(iMime) ?: if (isVideo) "video/*" else "image/*",
                    isVideo = isVideo,
                    date = if (taken > 0) taken else added,
                    size = c.getLong(iSize),
                    width = c.getInt(iW),
                    height = c.getInt(iH),
                    durationMs = if (iDur >= 0) c.getLong(iDur) else 0L,
                    bucketId = c.getLong(iBucket),
                    bucketName = c.getString(iBucketName) ?: "",
                    path = c.getString(iData),
                    trashed = trashed,
                    expiresMs = if (iExp >= 0) c.getLong(iExp) * 1000L else 0L,
                )
            }
        }
        return out
    }

    /** Construye un MediaFile a partir de un Uri recibido con "Abrir con...". */
    fun fromExternalUri(uri: Uri): MediaFile {
        val mime = context.contentResolver.getType(uri) ?: "image/*"
        var name = uri.lastPathSegment ?: "media"
        var size = 0L
        try {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null, null, null,
            )?.use { c ->
                if (c.moveToFirst()) {
                    val iName = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val iSize = c.getColumnIndex(OpenableColumns.SIZE)
                    if (iName >= 0) name = c.getString(iName) ?: name
                    if (iSize >= 0) size = c.getLong(iSize)
                }
            }
        } catch (e: Exception) {
            // Datos opcionales
        }
        return MediaFile(
            id = -1, uri = uri, name = name, mime = mime, isVideo = mime.startsWith("video"),
            date = 0, size = size, width = 0, height = 0, durationMs = 0,
            bucketId = 0, bucketName = "", path = null,
        )
    }

    private companion object {
        // Nombres de columna estables desde API 1 (las constantes de MediaStore varían según la versión).
        const val COL_DATE_TAKEN = "datetaken"
        const val COL_BUCKET_ID = "bucket_id"
        const val COL_BUCKET_NAME = "bucket_display_name"
    }
}
