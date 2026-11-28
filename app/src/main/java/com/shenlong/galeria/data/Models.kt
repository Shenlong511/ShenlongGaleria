package com.shenlong.galeria.data

import android.net.Uri

/** Fuentes virtuales de navegación. Cualquier otro valor es el id de una carpeta (bucket). */
const val SOURCE_ALL = "all"
const val SOURCE_FAVORITES = "fav"
const val SOURCE_TRASH = "trash"

data class MediaFile(
    val id: Long,
    val uri: Uri,
    val name: String,
    val mime: String,
    val isVideo: Boolean,
    val date: Long,          // milisegundos
    val size: Long,          // bytes
    val width: Int,
    val height: Int,
    val durationMs: Long,    // solo video
    val bucketId: Long,
    val bucketName: String,
    val path: String?,
    val trashed: Boolean = false,
    val expiresMs: Long = 0L, // cuándo se borra solo de la papelera
) {
    /** Identificador estable (se usa para favoritos y selección). */
    val key: String = when {
        id < 0 -> "ext"
        isVideo -> "v$id"
        else -> "i$id"
    }

    /** true si viene de "Abrir con..." y no de la biblioteca de MediaStore. */
    val isExternal: Boolean get() = id < 0

    /** Uri para mostrar/reproducir. Los elementos de la papelera necesitan un parámetro extra. */
    val viewUri: Uri
        get() = if (trashed) uri.buildUpon().appendQueryParameter("includeTrashed", "1").build() else uri
}

data class Album(
    val id: Long,
    val name: String,
    val count: Int,
    val cover: MediaFile,
)

enum class SortField { DATE, NAME, SIZE }

enum class ThemeMode { SYSTEM, LIGHT, DARK }
