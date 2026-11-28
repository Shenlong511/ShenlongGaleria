package com.shenlong.galeria.data

import android.content.Context

/** Ajustes y favoritos guardados en el dispositivo (SharedPreferences). */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("shenlong_prefs", Context.MODE_PRIVATE)

    var themeMode: ThemeMode
        get() = runCatching { ThemeMode.valueOf(sp.getString("theme", "") ?: "") }.getOrDefault(ThemeMode.SYSTEM)
        set(v) = sp.edit().putString("theme", v.name).apply()

    var columns: Int
        get() = sp.getInt("columns", 3).coerceIn(2, 6)
        set(v) = sp.edit().putInt("columns", v.coerceIn(2, 6)).apply()

    var albumColumns: Int
        get() = sp.getInt("album_columns", 2).coerceIn(1, 4)
        set(v) = sp.edit().putInt("album_columns", v.coerceIn(1, 4)).apply()

    var sortField: SortField
        get() = runCatching { SortField.valueOf(sp.getString("sort_field", "") ?: "") }.getOrDefault(SortField.DATE)
        set(v) = sp.edit().putString("sort_field", v.name).apply()

    var sortDescending: Boolean
        get() = sp.getBoolean("sort_desc", true)
        set(v) = sp.edit().putBoolean("sort_desc", v).apply()

    var showVideos: Boolean
        get() = sp.getBoolean("show_videos", true)
        set(v) = sp.edit().putBoolean("show_videos", v).apply()

    var favorites: Set<String>
        get() = sp.getStringSet("favorites", emptySet())?.toSet() ?: emptySet()
        set(v) = sp.edit().putStringSet("favorites", v).apply()

    var hiddenAlbums: Set<String>
        get() = sp.getStringSet("hidden_albums", emptySet())?.toSet() ?: emptySet()
        set(v) = sp.edit().putStringSet("hidden_albums", v).apply()
}
