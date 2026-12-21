package uz.tozatel.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uz.tozatel.app.MainViewModel
import uz.tozatel.app.core.Junk
import uz.tozatel.app.data.AppEntry
import uz.tozatel.app.data.Device

private enum class Sort(val title: String) { SIZE("Hajm"), CACHE("Kesh"), DATE("Yangi"), UNUSED("Ishlatilmagan"), NAME("Nomi") }

private const val YEAR_2008 = 1_199_145_600_000L

@Composable
fun AppsScreen(model: MainViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf(Sort.SIZE) }
    var system by rememberSaveable { mutableStateOf(false) }
    var boot by rememberSaveable { mutableStateOf(false) }

    val shown = model.apps.orEmpty()
        .filter { (system || !it.system) && (!boot || it.bootStart) }
        .filter { it.label.contains(query, true) || it.pkg.contains(query, true) }
        .let { list ->
            when (sort) {
                Sort.SIZE -> list.sortedByDescending { it.size }
                Sort.CACHE -> list.sortedByDescending { it.cache ?: 0L }
                Sort.DATE -> list.sortedByDescending { it.installed }
                Sort.UNUSED -> list.sortedBy { it.lastUsed ?: 0L }
                Sort.NAME -> list.sortedBy { it.label.lowercase() }
            }
        }

    Page {
        if (!model.usageAccess) item { UsageAccessPanel() }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Qidirish") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Sort.entries
                    .filter { model.usageAccess || (it != Sort.UNUSED && it != Sort.CACHE) }
                    .forEach {
                        FilterChip(selected = sort == it, onClick = { sort = it }, label = { Text(it.title) })
                    }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = system, onClick = { system = !system }, label = { Text("Tizim ilovalari") })
                FilterChip(selected = boot, onClick = { boot = !boot }, label = { Text("Telefon bilan yoqiladi") })
            }
            Muted(if (model.apps == null) "Yuklanmoqda…" else "${shown.size} ta ilova")
        }
        items(shown, key = { it.pkg }) { AppRow(it) }
    }
}

@Composable
private fun AppRow(app: AppEntry) {
    val context = LocalContext.current
    val icon by produceState<ImageBitmap?>(null, app.pkg) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.packageManager.getApplicationIcon(app.pkg).toBitmap(96, 96).asImageBitmap()
            }.getOrNull()
        }
    }

    Panel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            icon?.let { Image(it, contentDescription = null, modifier = Modifier.size(40.dp)) }
                ?: Spacer(Modifier.size(40.dp))
            Column(Modifier.weight(1f)) {
                Text(app.label)
                Muted(
                    buildString {
                        append(Junk.formatSize(app.size))
                        app.cache?.let { append(" · kesh ${Junk.formatSize(it)}") }
                        // Ayrim tizim ilovalarida sana yozilmagan (1970-yil chiqadi).
                        if (app.installed > YEAR_2008) append(" · o'rnatilgan ${date(app.installed)}")
                        app.lastUsed?.let { append(" · ishlatilgan ${date(it)}") }
                    },
                )
                app.source?.let { Muted(it) }
            }
        }
        Row {
            TextButton(onClick = { context.open(Device.appSettings(app.pkg)) }) { Text("Sozlamalar") }
            if (!app.system) {
                TextButton(onClick = { context.open(Device.uninstall(app.pkg)) }) { Text("O'chirish") }
            }
        }
    }
}
