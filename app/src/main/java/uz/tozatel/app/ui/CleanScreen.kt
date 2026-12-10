package uz.tozatel.app.ui

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.storage.StorageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import uz.tozatel.app.MainViewModel
import uz.tozatel.app.core.Category
import uz.tozatel.app.core.FileItem
import uz.tozatel.app.core.Junk
import uz.tozatel.app.data.Device

private const val PREVIEW = 50

@Composable
fun CleanScreen(model: MainViewModel) {
    var confirm by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf<Category?>(null) }
    val scan = model.scan
    val selected = model.selectedJunk()
    val size = selected.sumOf { it.size }
    var cacheResult by remember { mutableStateOf<String?>(null) }
    val cacheDialog = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        cacheResult = if (it.resultCode == Activity.RESULT_OK) "Kesh tozalandi." else "Kesh tozalanmadi."
        model.refresh()
    }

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
                    Muted("Android boshqa ilovalar keshini to'g'ridan-to'g'ri o'chirishga ruxsat bermaydi. Bu tugma tizimning o'z oynasini ochadi va tasdiqni siz berasiz. U keshning faqat tashqi qismini tozalaydi, shuning uchun bo'shagan joy kam bo'lishi mumkin.")
                    OutlinedButton(
                        enabled = model.fileAccess,
                        onClick = {
                            cacheResult = null
                            // ForResult shart: aks holda tizim kim so'rayotganini bilmay, oynani ko'rsatmaydi.
                            runCatching { cacheDialog.launch(Intent(StorageManager.ACTION_CLEAR_APP_CACHE)) }
                                .onFailure { cacheResult = "Bu telefonda tizim oynasi yo'q." }
                        },
                    ) { Text("Keshni tizim orqali tozalash") }
                    if (!model.fileAccess) Muted("Avval yuqoridagi tugma orqali fayllarga ruxsat bering.")
                    cacheResult?.let { Text(it) }
                    Muted("Oyna chiqmasa: \"Dasturlar\" sahifasida \"Kesh\" bo'yicha saralang, ilovaning \"Sozlamalar\"ini oching, \"Xotira\" bo'limida keshni tozalang.")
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
