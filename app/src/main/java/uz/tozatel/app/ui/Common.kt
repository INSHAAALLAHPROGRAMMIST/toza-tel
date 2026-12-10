package uz.tozatel.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import uz.tozatel.app.MainViewModel
import uz.tozatel.app.data.Device

// Ranglar TozaPC bilan bir xil.
private val Light = lightColorScheme(
    primary = Color(0xFF2563EB),
    secondaryContainer = Color(0xFFDBEAFE),
    tertiary = Color(0xFF16A34A),
    background = Color(0xFFF1F5F9),
    surface = Color(0xFFF1F5F9),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFFFFFFF),
    error = Color(0xFFDC2626),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF60A5FA),
    secondaryContainer = Color(0xFF1B2A4A),
    tertiary = Color(0xFF22C55E),
    background = Color(0xFF0B1220),
    surface = Color(0xFF0B1220),
    surfaceContainer = Color(0xFF162036),
    surfaceContainerHighest = Color(0xFF162036),
)

@Composable
fun TozaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}

@Composable
fun Page(content: LazyListScope.() -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

@Composable
fun Muted(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
fun Heading(text: String) = Text(text, style = MaterialTheme.typography.titleMedium)

@Composable
fun Confirm(title: String, text: String, onYes: () -> Unit, onNo: () -> Unit) {
    AlertDialog(
        onDismissRequest = onNo,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onYes) { Text("Ha, o'chirilsin") } },
        dismissButton = { TextButton(onClick = onNo) { Text("Bekor qilish") } },
    )
}

/** Telefonda bunday sozlama oynasi bo'lmasa, ilova yiqilmaydi. */
fun Context.open(intent: Intent) {
    runCatching { startActivity(intent) }
        .onFailure { Toast.makeText(this, "Bu telefonda ochib bo'lmadi", Toast.LENGTH_LONG).show() }
}

@Composable
fun FileAccessPanel(model: MainViewModel) {
    val context = LocalContext.current
    val legacy = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { model.refresh() }

    Panel {
        Heading("Fayllarga ruxsat kerak")
        Text("Chiqindi va katta fayllarni topish uchun ilova telefon xotirasini ko'rishi kerak. Ilovada internet ruxsati yo'q, fayllaringiz hech qayerga yuborilmaydi.")
        Button(onClick = {
            if (Build.VERSION.SDK_INT >= 30) {
                val own = Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Device.packageUri(context.packageName),
                )
                runCatching { context.startActivity(own) }
                    .onFailure { context.open(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)) }
            } else {
                legacy.launch(
                    arrayOf(
                        Manifest.permission.READ_EXTERNAL_STORAGE,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    ),
                )
            }
        }) { Text("Ruxsat berish") }
    }
}

@Composable
fun UsageAccessPanel() {
    val context = LocalContext.current
    Panel {
        Heading("To'liq hajmni ko'rish")
        Muted("Ilovalarning ma'lumot va kesh hajmi hamda oxirgi ishlatilgan vaqti uchun \"Foydalanish statistikasi\" ruxsati kerak. Hozircha faqat APK hajmi ko'rsatilyapti.")
        Button(onClick = { context.open(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }) {
            Text("Ruxsat berish")
        }
    }
}
