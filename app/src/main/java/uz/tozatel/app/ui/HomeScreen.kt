package uz.tozatel.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import uz.tozatel.app.MainViewModel
import uz.tozatel.app.core.Junk
import uz.tozatel.app.data.Device
import uz.tozatel.app.data.Journal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun date(time: Long): String = SimpleDateFormat("dd.MM.yyyy", Locale.US).format(Date(time))

@Composable
fun HomeScreen(model: MainViewModel, openCleaner: () -> Unit) {
    val context = LocalContext.current
    var journal by remember { mutableStateOf<List<String>?>(null) }
    val recent = model.apps.orEmpty()
        .filter { !it.system && System.currentTimeMillis() - it.installed < 14 * Junk.DAY }
        .sortedByDescending { it.installed }

    Page {
        item {
            Panel {
                Heading("Telefon xotirasi")
                val storage = model.storage
                val used = storage.total - storage.free
                Text(
                    "${Junk.formatSize(storage.free)} bo'sh",
                    style = MaterialTheme.typography.headlineMedium,
                )
                LinearProgressIndicator(
                    progress = { if (storage.total > 0) used.toFloat() / storage.total else 0f },
                    modifier = Modifier.fillMaxWidth(),
                )
                Muted("${Junk.formatSize(used)} band, jami ${Junk.formatSize(storage.total)}")
                Button(onClick = openCleaner, modifier = Modifier.fillMaxWidth()) {
                    Text("Chiqindilarni tekshirish")
                }
            }
        }
        item {
            Panel {
                Heading("So'nggi 14 kunda o'rnatilgan")
                if (model.apps == null) Muted("Yuklanmoqda…")
                else if (recent.isEmpty()) Muted("Yangi ilova yo'q.")
                recent.forEach { app ->
                    Column(
                        Modifier.fillMaxWidth()
                            .clickable { context.open(Device.appSettings(app.pkg)) }
                            .padding(vertical = 4.dp),
                    ) {
                        Text(app.label)
                        Muted(listOfNotNull(date(app.installed), app.source).joinToString(" · "))
                    }
                }
            }
        }
        item {
            Panel {
                Heading("Maxsus huquqli ilovalar")
                Muted("Bu ilovalar ekran, SMS yoki bildirishnomalarni o'qishi, qurilmani boshqarishi mumkin. Bu o'z-o'zidan yomon degani emas: tanimasangiz, huquqini oling yoki o'chiring.")
                if (model.powerful.isEmpty()) Text("Uchinchi tomon ilovalarida bunday huquq topilmadi.")
                model.powerful.forEach { app ->
                    Column(
                        Modifier.fillMaxWidth()
                            .clickable { context.open(Device.appSettings(app.pkg)) }
                            .padding(vertical = 4.dp),
                    ) {
                        Text(
                            app.label,
                            color = if (app.smsOnly) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                        )
                        Muted(app.powers.joinToString(", "))
                        Muted(app.source)
                    }
                }
            }
        }
        item {
            TextButton(onClick = { journal = Journal.tail(context) }) { Text("O'chirishlar jurnali") }
            Muted("Versiya ${context.packageManager.getPackageInfo(context.packageName, 0).versionName}")
        }
    }

    journal?.let { lines ->
        AlertDialog(
            onDismissRequest = { journal = null },
            confirmButton = { TextButton(onClick = { journal = null }) { Text("Yopish") } },
            title = { Text("Jurnal") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (lines.isEmpty()) Text("Hali hech narsa o'chirilmagan.")
                    lines.forEach { Muted(it) }
                }
            },
        )
    }
}
