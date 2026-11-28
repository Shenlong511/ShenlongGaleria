@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.shenlong.galeria.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shenlong.galeria.GalleryViewModel
import com.shenlong.galeria.R
import com.shenlong.galeria.data.Album
import com.shenlong.galeria.data.SOURCE_ALL
import com.shenlong.galeria.data.SOURCE_FAVORITES

/** Pantalla principal: pestañas Álbumes / Fotos / Favoritos. */
@Composable
fun HomeScreen(
    vm: GalleryViewModel,
    onOpenAlbum: (String) -> Unit,
    onOpenMedia: (source: String, key: String) -> Unit,
    onSettings: () -> Unit,
    onTrash: () -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }

    val bottomBar: @Composable () -> Unit = {
        NavigationBar {
            NavigationBarItem(
                selected = tab == 0, onClick = { tab = 0 },
                icon = { Icon(Icons.Filled.Collections, null) },
                label = { Text(stringResource(R.string.tab_albums)) },
            )
            NavigationBarItem(
                selected = tab == 1, onClick = { tab = 1 },
                icon = { Icon(Icons.Filled.PhotoLibrary, null) },
                label = { Text(stringResource(R.string.tab_photos)) },
            )
            NavigationBarItem(
                selected = tab == 2, onClick = { tab = 2 },
                icon = { Icon(Icons.Filled.Favorite, null) },
                label = { Text(stringResource(R.string.tab_favorites)) },
            )
        }
    }

    when (tab) {
        0 -> AlbumsScreen(vm, onOpenAlbum, onSettings, onTrash, bottomBar)
        1 -> MediaGridScreen(
            vm = vm,
            source = SOURCE_ALL,
            title = { BrandTitle() },
            onBack = null,
            onOpenMedia = onOpenMedia,
            onSettings = onSettings,
            bottomBar = bottomBar,
        )
        else -> MediaGridScreen(
            vm = vm,
            source = SOURCE_FAVORITES,
            title = { Text(stringResource(R.string.tab_favorites)) },
            onBack = null,
            onOpenMedia = onOpenMedia,
            onSettings = onSettings,
            bottomBar = bottomBar,
        )
    }
}

@Composable
private fun AlbumsScreen(
    vm: GalleryViewModel,
    onOpenAlbum: (String) -> Unit,
    onSettings: () -> Unit,
    onTrash: () -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { BrandTitle() },
                actions = {
                    if (vm.trashSupported) {
                        IconButton(onClick = onTrash) {
                            Icon(Icons.Filled.Delete, stringResource(R.string.trash_title))
                        }
                    }
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Filled.Settings, stringResource(R.string.settings))
                    }
                },
            )
        },
        bottomBar = bottomBar,
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            val albums = vm.albums
            when {
                vm.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                albums.isEmpty() -> EmptyState(Modifier.align(Alignment.Center))
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(vm.albumColumns),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(albums, key = { it.id }) { album ->
                        AlbumCard(
                            album = album,
                            onClick = { onOpenAlbum(album.id.toString()) },
                            onHide = { vm.hideAlbum(album.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumCard(album: Album, onClick: () -> Unit, onHide: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val unnamed = stringResource(R.string.unnamed_album)

    Column(Modifier.combinedClickable(onClick = onClick, onLongClick = { menu = true })) {
        Box {
            Thumb(
                file = album.cover,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp)),
                px = 480,
            )
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.hide_album)) },
                    leadingIcon = { Icon(Icons.Filled.VisibilityOff, null) },
                    onClick = { menu = false; onHide() },
                )
            }
        }
        Text(
            album.name.ifBlank { unnamed },
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 4.dp, top = 6.dp),
        )
        Text(
            stringResource(R.string.items_count, album.count),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}
