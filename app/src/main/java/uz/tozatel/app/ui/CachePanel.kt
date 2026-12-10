package uz.tozatel.app.ui

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.os.storage.StorageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import uz.tozatel.app.MainViewModel
import uz.tozatel.app.core.Junk
import uz.tozatel.app.data.Device

private const val SHOWN = 10
private const val MIN_CACHE = 1024L * 1024

/**
 * Kesh: har bir telefonda ishlaydigan yo'l - eng ko'p keshli ilovalar va ularning sozlamalari.
 * Tizimning umumiy oynasi qo'shimcha: ayrim ishlab chiqaruvchilar uni ko'rsatmaydi.
 */
@Composable
fun CachePanel(model: MainViewModel) {
    val context = LocalContext.current

    Panel {
        Heading("Ilovalar keshi")
        Muted("Android boshqa ilovaning keshini to'g'ridan-to'g'ri o'chirishga ruxsat bermaydi. \"Ochish\"ni bosing, so'ng \"Xotira\" bo'limida \"Keshni tozalash\"ni tanlang va orqaga qayting.")

        val apps = model.apps
        if (!model.usageAccess) {
            Muted("Qaysi ilovada qancha kesh borligini ko'rish uchun \"Foydalanish statistikasi\" ruxsati kerak.")
            OutlinedButton(onClick = { context.open(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }) {
                Text("Ruxsat berish")
            }
        } else if (apps == null) {
            Muted("Yuklanmoqda…")
        } else {
            Text("Jami kesh: ${Junk.formatSize(apps.sumOf { it.cache ?: 0L })}")
            val top = apps.filter { (it.cache ?: 0L) >= MIN_CACHE }
                .sortedByDescending { it.cache }
                .take(SHOWN)
            if (top.isEmpty()) Muted("1 MB dan katta kesh yo'q.")
            top.forEach { app ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(app.label)
                        Muted(Junk.formatSize(app.cache ?: 0L))
                    }
                    TextButton(onClick = { context.open(Device.appSettings(app.pkg)) }) { Text("Ochish") }
                }
            }
        }

        OutlinedButton(
            onClick = { context.open(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Telefonning xotira oynasi") }

        if (Build.VERSION.SDK_INT >= 30) SystemCacheDialog(model)
    }
}

@Composable
private fun SystemCacheDialog(model: MainViewModel) {
    var result by remember { mutableStateOf<String?>(null) }
    var started by remember { mutableLongStateOf(0L) }
    val missing = "Telefoningiz bu oynani ko'rsatmaydi. Yuqoridagi ro'yxatdan foydalaning."
    val dialog = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        result = when {
            it.resultCode == Activity.RESULT_OK -> "Kesh tozalandi."
            // Bir soniyaga yetmay qaytgan bo'lsa, odam hech qanday oynani ko'rmagan.
            SystemClock.elapsedRealtime() - started < 1000 -> missing
            else -> "Kesh tozalanmadi."
        }
        model.refresh()
    }

    TextButton(
        enabled = model.fileAccess,
        onClick = {
            result = null
            started = SystemClock.elapsedRealtime()
            // ForResult shart: aks holda tizim kim so'rayotganini bilmay, oynani ko'rsatmaydi.
            runCatching { dialog.launch(Intent(StorageManager.ACTION_CLEAR_APP_CACHE)) }
                .onFailure { result = missing }
        },
    ) { Text("Keshni tizim orqali tozalash") }
    result?.let { Text(it) }
}
