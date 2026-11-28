@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.shenlong.galeria.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.shenlong.galeria.GalleryViewModel
import com.shenlong.galeria.R
import com.shenlong.galeria.data.SOURCE_TRASH

/** Papelera: restaurar, eliminar definitivamente o vaciar. Mantén pulsado para seleccionar. */
@Composable
fun TrashScreen(
    vm: GalleryViewModel,
    onBack: () -> Unit,
    onOpenMedia: (source: String, key: String) -> Unit,
) {
    val items = vm.trashed
    var selected by remember { mutableStateOf(setOf<String>()) }
    val selecting = selected.isNotEmpty()
    val selectedItems = items.filter { it.key in selected }

    BackHandler(enabled = selecting) { selected = emptySet() }

    val onDone = {
        selected = emptySet()
        vm.refresh()
    }
    val trashAction = rememberTrashAction(onDone)   // restaurar = trash(false)
    val deleteAction = rememberDeleteAction(onDone) // eliminar definitivamente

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
                        IconButton(onClick = { trashAction(selectedItems, false) }) {
                            Icon(Icons.Filled.Restore, stringResource(R.string.restore))
                        }
                        IconButton(onClick = { deleteAction(selectedItems) }) {
                            Icon(Icons.Filled.DeleteForever, stringResource(R.string.delete_forever))
                        }
                    },
                )
            } else {
                TopAppBar(
                    title = { Text(stringResource(R.string.trash_title)) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                        }
                    },
                    actions = {
                        if (items.isNotEmpty()) {
                            TextButton(onClick = { deleteAction(items) }) {
                                Text(stringResource(R.string.trash_empty_action))
                            }
                        }
                    },
                )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (items.isEmpty()) {
                Column(
                    Modifier.align(Alignment.Center).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        Icons.Filled.DeleteForever, null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.outline,
                    )
                    Text(
                        stringResource(R.string.trash_empty_text),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    Text(
                        stringResource(R.string.trash_info),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(vm.columns),
                    contentPadding = PaddingValues(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            stringResource(R.string.trash_info),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                        )
                    }
                    items(items, key = { it.key }) { file ->
                        val isSelected = file.key in selected
                        val daysLeft = if (file.expiresMs > 0) {
                            ((file.expiresMs - System.currentTimeMillis()) / 86_400_000L).toInt().coerceAtLeast(0)
                        } else null
                        Box(
                            Modifier
                                .aspectRatio(1f)
                                .combinedClickable(
                                    onClick = {
                                        if (selecting) {
                                            selected = if (isSelected) selected - file.key else selected + file.key
                                        } else {
                                            onOpenMedia(SOURCE_TRASH, file.key)
                                        }
                                    },
                                    onLongClick = {
                                        selected = if (isSelected) selected - file.key else selected + file.key
                                    },
                                ),
                        ) {
                            Thumb(file, Modifier.fillMaxSize())

                            if (daysLeft != null) {
                                Text(
                                    stringResource(R.string.trash_days_left, daysLeft),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(4.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.Black.copy(alpha = 0.6f))
                                        .padding(horizontal = 5.dp, vertical = 1.dp),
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
