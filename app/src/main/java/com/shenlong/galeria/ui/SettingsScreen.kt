@file:OptIn(ExperimentalMaterial3Api::class)

package com.shenlong.galeria.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shenlong.galeria.GalleryViewModel
import com.shenlong.galeria.R
import com.shenlong.galeria.data.SortField
import com.shenlong.galeria.data.ThemeMode
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(vm: GalleryViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val versionName = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "1.0"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
        ) {
            // Tema
            SectionTitle(stringResource(R.string.theme))
            RadioRow(stringResource(R.string.theme_system), vm.themeMode == ThemeMode.SYSTEM) { vm.updateThemeMode(ThemeMode.SYSTEM) }
            RadioRow(stringResource(R.string.theme_light), vm.themeMode == ThemeMode.LIGHT) { vm.updateThemeMode(ThemeMode.LIGHT) }
            RadioRow(stringResource(R.string.theme_dark), vm.themeMode == ThemeMode.DARK) { vm.updateThemeMode(ThemeMode.DARK) }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))

            // Cuadrícula
            Text(
                stringResource(R.string.columns_photos, vm.columns),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            Slider(
                value = vm.columns.toFloat(),
                onValueChange = { vm.updateColumns(it.roundToInt()) },
                valueRange = 2f..6f,
                steps = 3,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Text(
                stringResource(R.string.columns_albums, vm.albumColumns),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            Slider(
                value = vm.albumColumns.toFloat(),
                onValueChange = { vm.updateAlbumColumns(it.roundToInt()) },
                valueRange = 1f..4f,
                steps = 2,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            SwitchRow(stringResource(R.string.show_videos), vm.showVideos) { vm.updateShowVideos(it) }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))

            // Orden
            SectionTitle(stringResource(R.string.sort_by))
            RadioRow(stringResource(R.string.sort_date), vm.sortField == SortField.DATE) { vm.updateSortField(SortField.DATE) }
            RadioRow(stringResource(R.string.sort_name), vm.sortField == SortField.NAME) { vm.updateSortField(SortField.NAME) }
            RadioRow(stringResource(R.string.sort_size), vm.sortField == SortField.SIZE) { vm.updateSortField(SortField.SIZE) }
            SwitchRow(stringResource(R.string.sort_descending), vm.sortDescending) { vm.updateSortDescending(it) }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))

            // Álbumes ocultos
            SectionTitle(stringResource(R.string.hidden_albums))
            val hidden = vm.hiddenAlbumList
            if (hidden.isEmpty()) {
                Text(
                    stringResource(R.string.hidden_none),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            } else {
                hidden.forEach { album ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Thumb(album.cover, Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)), px = 160)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                album.name.ifBlank { stringResource(R.string.unnamed_album) },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                stringResource(R.string.items_count, album.count),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = { vm.unhideAlbum(album.id) }) {
                            Text(stringResource(R.string.unhide_album))
                        }
                    }
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))

            // Acerca de
            SectionTitle(stringResource(R.string.about))
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(painterResource(R.drawable.ic_logo), null, Modifier.size(56.dp))
                Spacer(Modifier.width(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.version, versionName),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun RadioRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(16.dp))
        Text(label)
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, onValueChange = onChange, role = Role.Switch)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}
