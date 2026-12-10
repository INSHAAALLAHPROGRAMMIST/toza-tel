package uz.tozatel.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import uz.tozatel.app.MainViewModel
import uz.tozatel.app.core.Junk
import uz.tozatel.app.data.Device
import java.io.File

@Composable
fun BigFilesScreen(model: MainViewModel) {
    var confirm by remember { mutableStateOf(false) }
    val scan = model.scan
    val selected = model.selectedBig()
    val size = selected.sumOf { it.size }
    val root = Device.root().path

    Page {
        if (!model.fileAccess) {
            item { FileAccessPanel(model) }
            return@Page
        }
        item {
            Button(onClick = model::startScan, enabled = !model.busy, modifier = Modifier.fillMaxWidth()) {
                Text(if (scan == null) "Katta fayllarni qidirish" else "Qayta qidirish")
            }
            if (model.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            Muted("50 MB va undan katta fayllar. Hech biri o'zi belgilanmaydi.")
        }
        model.message?.let { item { Panel { Text(it) } } }
        if (selected.isNotEmpty()) {
            item {
                Button(onClick = { confirm = true }, enabled = !model.busy, modifier = Modifier.fillMaxWidth()) {
                    Text("O'chirish: ${selected.size} ta, ${Junk.formatSize(size)}")
                }
            }
        }
        if (scan != null) {
            if (scan.big.isEmpty()) item { Panel { Text("Katta fayl topilmadi.") } }
            items(scan.big, key = { it.path }) { file ->
                Panel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = file.path in model.chosenBig,
                            onCheckedChange = { model.toggleBig(file.path) },
                        )
                        Column {
                            Text("${File(file.path).name} · ${Junk.formatSize(file.size)}")
                            Muted(file.path.removePrefix("$root/"))
                        }
                    }
                }
            }
        }
    }

    if (confirm) {
        Confirm(
            title = "O'chirilsinmi?",
            text = "${selected.size} ta fayl (${Junk.formatSize(size)}) butunlay o'chiriladi:\n" +
                selected.take(5).joinToString("\n") { File(it.path).name } +
                if (selected.size > 5) "\n…" else "",
            onYes = { confirm = false; model.delete(selected) },
            onNo = { confirm = false },
        )
    }
}
