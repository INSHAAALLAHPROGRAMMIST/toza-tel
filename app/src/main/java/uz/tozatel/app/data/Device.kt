package uz.tozatel.app.data

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AppOpsManager
import android.app.admin.DevicePolicyManager
import android.app.usage.StorageStatsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.app.NotificationManagerCompat
import java.io.File

data class AppEntry(
    val label: String,
    val pkg: String,
    val system: Boolean,
    val installed: Long,
    /** Foydalanish statistikasi ruxsati bo'lsa to'liq hajm, aks holda faqat APK hajmi. */
    val size: Long,
    val cache: Long?,
    val lastUsed: Long?,
    val bootStart: Boolean,
)

/** Qurilmani boshqarish yoki kuzatish imkonini beradigan huquqqa ega ilova. */
data class PowerfulApp(val label: String, val pkg: String, val powers: List<String>)

data class Storage(val total: Long, val free: Long)

object Device {
    fun root(): File = Environment.getExternalStorageDirectory()

    fun storage(): Storage {
        val stat = StatFs(root().path)
        return Storage(stat.totalBytes, stat.availableBytes)
    }

    fun hasFileAccess(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= 30) {
            Environment.isExternalStorageManager()
        } else {
            context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
        }

    @Suppress("DEPRECATION")
    fun hasUsageAccess(context: Context): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java)
        val mode = ops.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName,
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun packageUri(pkg: String): Uri = Uri.fromParts("package", pkg, null)

    fun appSettings(pkg: String) =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri(pkg))

    fun uninstall(pkg: String) = Intent(Intent.ACTION_DELETE, packageUri(pkg))

    fun apps(context: Context): List<AppEntry> {
        val pm = context.packageManager
        val usage = hasUsageAccess(context)
        val stats = context.getSystemService(StorageStatsManager::class.java)
        val now = System.currentTimeMillis()
        val lastUsed = if (usage) {
            context.getSystemService(UsageStatsManager::class.java)
                .queryAndAggregateUsageStats(now - 365 * 86_400_000L, now)
                .mapValues { it.value.lastTimeUsed }
        } else {
            emptyMap()
        }
        val boot = pm.queryBroadcastReceivers(Intent(Intent.ACTION_BOOT_COMPLETED), 0)
            .map { it.activityInfo.packageName }
            .toSet()

        return pm.getInstalledPackages(0)
            .filter { it.packageName != context.packageName }
            .mapNotNull { info ->
                val app = info.applicationInfo ?: return@mapNotNull null
                val storage = if (usage) {
                    runCatching {
                        stats.queryStatsForPackage(app.storageUuid, info.packageName, Process.myUserHandle())
                    }.getOrNull()
                } else {
                    null
                }
                AppEntry(
                    label = app.loadLabel(pm).toString(),
                    pkg = info.packageName,
                    system = isSystem(app),
                    installed = info.firstInstallTime,
                    size = storage?.let { it.appBytes + it.dataBytes }
                        ?: app.sourceDir?.let { File(it).length() } ?: 0L,
                    cache = storage?.cacheBytes,
                    lastUsed = lastUsed[info.packageName]?.takeIf { it > 0 },
                    bootStart = info.packageName in boot,
                )
            }
    }

    private fun isSystem(app: ApplicationInfo) =
        app.flags and ApplicationInfo.FLAG_SYSTEM != 0

    fun powerfulApps(context: Context): List<PowerfulApp> {
        val pm = context.packageManager
        val found = linkedMapOf<String, MutableList<String>>()
        fun add(pkg: String, power: String) {
            val list = found.getOrPut(pkg) { mutableListOf() }
            if (power !in list) list.add(power)
        }

        context.getSystemService(AccessibilityManager::class.java)
            .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .forEach { add(it.resolveInfo.serviceInfo.packageName, "ekranni o'qiydi va boshqaradi") }
        context.getSystemService(DevicePolicyManager::class.java).activeAdmins
            ?.forEach { add(it.packageName, "qurilma administratori") }
        NotificationManagerCompat.getEnabledListenerPackages(context)
            .forEach { add(it, "bildirishnomalarni o'qiydi") }

        return found.mapNotNull { (pkg, powers) ->
            val app = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull()
                ?: return@mapNotNull null
            if (isSystem(app) || pkg == context.packageName) return@mapNotNull null
            PowerfulApp(app.loadLabel(pm).toString(), pkg, powers)
        }
    }
}
