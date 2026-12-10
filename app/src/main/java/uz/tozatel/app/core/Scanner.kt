package uz.tozatel.app.core

import java.io.File

data class FileItem(val path: String, val size: Long)

data class ScanResult(
    val junk: Map<Category, List<FileItem>>,
    val big: List<FileItem>,
)

data class DeleteResult(val deleted: List<FileItem>, val failed: Int) {
    val freed: Long get() = deleted.sumOf { it.size }
}

object Scanner {
    const val BIG_FILE = 50L * 1024 * 1024

    fun scan(root: File, now: Long = System.currentTimeMillis(), bigFile: Long = BIG_FILE): ScanResult {
        val junk = Category.entries.associateWith { mutableListOf<FileItem>() }
        val big = mutableListOf<FileItem>()
        val base = root.canonicalFile
        val stack = ArrayDeque<File>().apply { add(base) }

        while (stack.isNotEmpty()) {
            val dir = stack.removeLast()
            val children = dir.listFiles() ?: continue
            val rel = dir.path.removePrefix(base.path).trimStart(File.separatorChar).replace('\\', '/')
            if (children.isEmpty()) {
                if (rel.isNotEmpty() && Junk.isRemovableEmptyDir(rel)) {
                    junk.getValue(Category.EMPTY_DIR).add(FileItem(dir.path, 0))
                }
                continue
            }
            for (child in children) {
                // Simvolik havolalar bo'ylab yurilmaydi.
                if (child.canonicalPath != child.absolutePath) continue
                val childRel = if (rel.isEmpty()) child.name else "$rel/${child.name}"
                if (child.isDirectory) {
                    if (childRel.equals("Android/data", true) || childRel.equals("Android/obb", true)) continue
                    stack.add(child)
                } else {
                    val size = child.length()
                    Junk.classifyFile(childRel, child.lastModified(), now)
                        ?.let { junk.getValue(it).add(FileItem(child.path, size)) }
                    if (size >= bigFile) big.add(FileItem(child.path, size))
                }
            }
        }
        big.sortByDescending { it.size }
        return ScanResult(junk, big)
    }

    /** Faqat ildiz ichidagi fayllarni o'chiradi. Papka bo'sh bo'lmasa, o'chmaydi. */
    fun delete(root: File, items: List<FileItem>): DeleteResult {
        val prefix = root.canonicalPath + File.separator
        val deleted = mutableListOf<FileItem>()
        var failed = 0
        for (item in items) {
            val file = File(item.path)
            if (file.canonicalPath.startsWith(prefix) && file.delete()) deleted.add(item) else failed++
        }
        return DeleteResult(deleted, failed)
    }
}
