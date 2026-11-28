@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.shenlong.galeria.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.shenlong.galeria.GalleryViewModel
import com.shenlong.galeria.R

/**
 * Cuadrícula de fotos y videos para: todos, favoritos o un álbum.
 * Mantén pulsado un elemento para entrar en modo selección (compartir, favorito, eliminar).
 */
@Composable
fun MediaGridScreen(
    vm: GalleryViewModel,
    source: String,
    title: @Composable () -> Unit,
    onBack: (() -> Unit)?,
    onOpenMedia: (source: String, key: String) -> Unit,
    onSettings: (() -> Unit)? = null,
    bottomBar: @Composable () -> Unit = {},
) {
    val context = LocalContext.current
    val items = remember(source, vm.media, vm.favorites) { vm.itemsFor(source) }

    var selected by remember { mutableStateOf(setOf<String>()) }
    val selecting = selected.isNotEmpty()
    val selectedItems = items.filter { it.key in selected }

    BackHandler(enabled = selecting) { selected = emptySet() }

    val delete = rememberDeleteOrTrash(onDone = {
        selected = emptySet()
        vm.refresh()
    })

    Scaffold(
        topBar = {
            if (selecting) {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = { selected = emptySet() }) {
                            Icon(Icons.Filled.Close, stringResource(R.string.close))
                        }
                    },
                    title = { Text(stringResource(R.string.selected_count, selected.size)) },
                    actions = {
                        IconButton(onClick = { selected = items.map { it.key }.toSet() }) {
                            Icon(Icons.Filled.SelectAll, stringResource(R.string.select_all))
                        }
                        IconButton(onClick = { vm.toggleFavorites(selectedItems) }) {
                            Icon(Icons.Filled.Favorite, stringResource(R.string.tab_favorites))
                        }
                        IconButton(onClick = { shareMedia(context, selectedItems) }) {
                            Icon(Icons.Filled.Share, stringResource(R.string.share))
                        }
                        IconButton(onClick = { delete(selectedItems) }) {
                            Icon(Icons.Filled.Delete, stringResource(R.string.delete))
                        }
                    },
                )
            } else {
                CenterAlignedTopAppBar(
                    title = title,
                    navigationIcon = {
                        if (onBack != null) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                            }
                        }
                    },
                    actions = {
                        if (onSettings != null) {
                            IconButton(onClick = onSettings) {
                                Icon(Icons.Filled.Settings, stringResource(R.string.settings))
                            }
                        }
                    },
                )
            }
        },
        bottomBar = bottomBar,
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                vm.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                items.isEmpty() -> EmptyState(Modifier.align(Alignment.Center))
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(vm.columns),
                    contentPadding = PaddingValues(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(items, key = { it.key }) { file ->
                        val isSelected = file.key in selected
                        Box(
                            Modifier
                                .aspectRatio(1f)
                                .combinedClickable(
                                    onClick = {
                                        if (selecting) {
                                            selected = if (isSelected) selected - file.key else selected + file.key
                                        } else {
                                            onOpenMedia(source, file.key)
                                        }
                                    },
                                    onLongClick = {
                                        selected = if (isSelected) selected - file.key else selected + file.key
                                    },
                                ),
                        ) {
                            Thumb(file, Modifier.fillMaxSize())

                            if (file.key in vm.favorites && !selecting) {
                                Icon(
                                    Icons.Filled.Favorite, null,
                                    tint = Color(0xFFFF4D8D),
                                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(16.dp),
                                )
                            }
                            if (selecting) {
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .background(if (isSelected) Color.Black.copy(alpha = 0.35f) else Color.Transparent),
                                )
                                Box(
                                    Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primary
                                            else Color.Black.copy(alpha = 0.35f),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            Icons.Filled.Check, null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
