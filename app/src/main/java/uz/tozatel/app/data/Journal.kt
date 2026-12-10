package uz.tozatel.app.data

import android.content.Context
import uz.tozatel.app.core.DeleteResult
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** O'chirilgan har bir fayl ilovaning ichki jurnaliga yoziladi. */
object Journal {
    private const val MAX_BYTES = 512 * 1024

    private fun file(context: Context) = File(context.filesDir, "jurnal.log")

    fun add(context: Context, result: DeleteResult) {
        if (result.deleted.isEmpty()) return
        val log = file(context)
        if (log.length() > MAX_BYTES) log.writeText(log.readLines().takeLast(1000).joinToString("\n", postfix = "\n"))
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        log.appendText(result.deleted.joinToString("") { "$time  ${it.path}\n" })
    }

    fun tail(context: Context, lines: Int = 200): List<String> {
        val log = file(context)
        return if (log.exists()) log.readLines().takeLast(lines).reversed() else emptyList()
    }
}
