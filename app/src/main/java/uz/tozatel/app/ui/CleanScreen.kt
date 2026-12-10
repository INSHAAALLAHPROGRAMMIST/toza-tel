package uz.tozatel.app.ui

import android.content.Intent
import android.os.Build
import android.os.storage.StorageManager
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import uz.tozatel.app.MainViewModel
import uz.tozatel.app.core.Category
import uz.tozatel.app.core.FileItem
import uz.tozatel.app.core.Junk
import uz.tozatel.app.data.Device

private const val PREVIEW = 50

@Composable
fun CleanScreen(model: MainViewModel) {
    val context = LocalContext.current
    var confirm by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf<Category?>(null) }
    val scan = model.scan
    val selected = model.selectedJunk()
    val size = selected.sumOf { it.size }

    Page {
        if (!model.fileAccess) {
            item { FileAccessPanel(model) }
        } else {
            item {
                Button(
                    onClick = model::startScan,
                    enabled = !model.busy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (scan == null) "Tekshirish" else "Qayta tekshirish") }
                if (model.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            model.message?.let { item { Panel { Text(it) } } }
            if (scan != null) {
                Category.entries.forEach { category ->
                    val files = scan.junk[category].orEmpty()
                    item(key = category.name) {
                        CategoryPanel(
                            category = category,
                            files = files,
                            checked = category in model.chosen,
                            expanded = expanded == category,
                            onCheck = { model.toggle(category) },
                            onExpand = { expanded = if (expanded == category) null else category },
                        )
                    }
                }
                item {
                    Button(
                        onClick = { confirm = true },
                        enabled = !model.busy && selected.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("O'chirish: ${selected.size} ta, ${Junk.formatSize(size)}") }
                }
            }
        }
        if (Build.VERSION.SDK_INT >= 30) {
            item {
                Panel {
                    Heading("Ilovalar keshi")
                    Muted("Android boshqa ilovalar keshini to'g'ridan-to'g'ri o'chirishga ruxsat bermaydi. Bu tugma tizimning o'z oynasini ochadi va tasdiqni siz berasiz.")
                    OutlinedButton(
                        enabled = model.fileAccess,
                        onClick = { context.open(Intent(StorageManager.ACTION_CLEAR_APP_CACHE)) },
                    ) { Text("Keshni tizim orqali tozalash") }
                }
            }
        }
    }

    if (confirm) {
        Confirm(
            title = "O'chirilsinmi?",
            text = "${selected.size} ta element (${Junk.formatSize(size)}) butunlay o'chiriladi. Buni qaytarib bo'lmaydi.",
            onYes = { confirm = false; model.delete(selected) },
            onNo = { confirm = false },
        )
    }
}

@Composable
private fun CategoryPanel(
    category: Category,
    files: List<FileItem>,
    checked: Boolean,
    expanded: Boolean,
    onCheck: () -> Unit,
    onExpand: () -> Unit,
) {
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = checked, onCheckedChange = { onCheck() })
            Heading(category.title)
        }
        Muted(category.note)
        Text(
            if (files.isEmpty()) "Topilmadi"
            else "${files.size} ta, ${Junk.formatSize(files.sumOf { it.size })}",
        )
        if (files.isNotEmpty()) {
            TextButton(onClick = onExpand) { Text(if (expanded) "Yopish" else "Ro'yxatni ko'rish") }
        }
        if (expanded) {
            val root = Device.root().path
            files.take(PREVIEW).forEach { Muted(it.path.removePrefix("$root/")) }
            if (files.size > PREVIEW) Muted("… yana ${files.size - PREVIEW} ta")
        }
    }
}
