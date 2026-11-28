package com.shenlong.galeria

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.shenlong.galeria.ui.AppNavigation
import com.shenlong.galeria.ui.PermissionGate
import com.shenlong.galeria.ui.ViewerScreen
import com.shenlong.galeria.ui.theme.ShenlongTheme

class MainActivity : ComponentActivity() {

    private val vm: GalleryViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // "Abrir con..." desde otra app: mostramos solo ese archivo, sin pedir permisos.
        val external: Uri? = if (intent?.action == Intent.ACTION_VIEW) intent?.data else null

        setContent {
            ShenlongTheme(themeMode = vm.themeMode) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    if (external != null) {
                        val file = remember(external) { vm.externalFile(external) }
                        ViewerScreen(
                            vm = vm,
                            items = listOf(file),
                            startKey = file.key,
                            canModify = false,
                            onBack = { finish() },
                        )
                    } else {
                        PermissionGate(onGranted = { vm.refresh() }) {
                            AppNavigation(vm)
                        }
                    }
                }
            }
        }
    }
}
