package uz.tozatel.app.core

import java.util.Locale

/** Tozalash turlari. Faqat shu qoidalarga mos fayllar chiqindi deb hisoblanadi. */
enum class Category(val title: String, val note: String, val defaultOn: Boolean) {
    TEMP("Vaqtinchalik fayllar", ".tmp va .temp fayllar (1 kundan eski)", true),
    LOG("Jurnal fayllari", "Dasturlar qoldirgan .log fayllar (1 kundan eski)", true),
    THUMB("Eskizlar keshi", ".thumbnails papkalari; galereya o'zi qayta yaratadi", true),
    EMPTY_DIR("Bo'sh papkalar", "Ichida hech narsa yo'q papkalar", false),
    PARTIAL("Chala yuklamalar", "Tugallanmagan yuklashlar (.crdownload, .part)", false),
    APK("O'rnatish fayllari", "Yuklab olingan .apk fayllar", false),
}

/** Android'dan mustaqil sof qoidalar. Yo'llar xotira ildiziga nisbatan, '/' bilan. */
object Junk {
    const val DAY = 24 * 60 * 60 * 1000L

    private val STANDARD_DIRS = setOf(
        "android", "dcim", "download", "documents", "movies", "music", "pictures",
        "alarms", "notifications", "ringtones", "podcasts", "audiobooks", "recordings",
    )

    private fun inAndroidDir(segments: List<String>) = segments.first().equals("android", true)

    fun classifyFile(relPath: String, lastModified: Long, now: Long): Category? {
        val segments = relPath.split('/')
        // Android/ ichidagi fayllar boshqa ilovalarniki: tegilmaydi.
        if (inAndroidDir(segments)) return null
        val name = segments.last().lowercase(Locale.ROOT)
        if (name == ".nomedia") return null
        if (segments.dropLast(1).any { it.equals(".thumbnails", true) }) return Category.THUMB
        val old = now - lastModified > DAY
        return when {
            name.endsWith(".tmp") || name.endsWith(".temp") -> Category.TEMP.takeIf { old }
            name.endsWith(".log") -> Category.LOG.takeIf { old }
            name.endsWith(".crdownload") || name.endsWith(".part") -> Category.PARTIAL.takeIf { old }
            name.endsWith(".apk") -> Category.APK
            else -> null
        }
    }

    /** Bo'sh papkani o'chirishga taklif qilish mumkinmi. */
    fun isRemovableEmptyDir(relPath: String): Boolean {
        val segments = relPath.split('/')
        if (inAndroidDir(segments)) return false
        if (segments.any { it.startsWith(".") }) return false
        return !(segments.size == 1 && segments[0].lowercase(Locale.ROOT) in STANDARD_DIRS)
    }

    fun formatSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val units = arrayOf("KB", "MB", "GB", "TB")
        var value = bytes / 1024.0
        var unit = 0
        while (value >= 1024 && unit < units.lastIndex) {
            value /= 1024
            unit++
        }
        return String.format(Locale.US, if (value < 10) "%.1f %s" else "%.0f %s", value, units[unit])
    }
}
