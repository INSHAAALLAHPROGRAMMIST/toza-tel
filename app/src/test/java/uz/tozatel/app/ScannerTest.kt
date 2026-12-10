package uz.tozatel.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import uz.tozatel.app.core.Category
import uz.tozatel.app.core.FileItem
import uz.tozatel.app.core.Junk
import uz.tozatel.app.core.Scanner
import java.io.File

class ScannerTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val now = 100 * Junk.DAY
    private fun classify(path: String, age: Long = 2 * Junk.DAY) = Junk.classifyFile(path, now - age, now)

    @Test
    fun classifiesKnownJunk() {
        assertEquals(Category.TEMP, classify("Download/a.TMP"))
        assertEquals(Category.LOG, classify("app/run.log"))
        assertEquals(Category.THUMB, classify("DCIM/.thumbnails/1.jpg", age = 0))
        assertEquals(Category.PARTIAL, classify("Download/film.mp4.crdownload"))
        assertEquals(Category.APK, classify("Download/game.apk"))
    }

    @Test
    fun leavesUserAndForeignFilesAlone() {
        assertNull(classify("DCIM/photo.jpg"))
        assertNull(classify("Documents/hisobot.pdf"))
        assertNull(classify("Android/media/app/x.tmp"))
        assertNull(classify("DCIM/.thumbnails/.nomedia"))
        // Hozir yozilayotgan fayllar hali chiqindi emas.
        assertNull(classify("Download/a.tmp", age = 60_000))
        assertNull(classify("Download/a.part", age = 60_000))
    }

    @Test
    fun protectsStandardAndHiddenDirs() {
        assertFalse(Junk.isRemovableEmptyDir("DCIM"))
        assertFalse(Junk.isRemovableEmptyDir("Android/media/x"))
        assertFalse(Junk.isRemovableEmptyDir("app/.cache"))
        assertTrue(Junk.isRemovableEmptyDir("eski_dastur"))
        assertTrue(Junk.isRemovableEmptyDir("Pictures/bosh"))
    }

    private fun file(path: String, size: Int = 3): File =
        File(tmp.root, path).apply {
            parentFile!!.mkdirs()
            writeBytes(ByteArray(size))
            setLastModified(0)
        }

    @Test
    fun scanFindsJunkAndBigFiles() {
        file("Download/a.tmp")
        file("Download/keep.txt")
        file("Download/video.mp4", size = 200)
        File(tmp.root, "bosh").mkdirs()

        val result = Scanner.scan(tmp.root, bigFile = 100)

        assertEquals(listOf("a.tmp"), result.junk.getValue(Category.TEMP).map { File(it.path).name })
        assertEquals(listOf("bosh"), result.junk.getValue(Category.EMPTY_DIR).map { File(it.path).name })
        assertEquals(listOf("video.mp4"), result.big.map { File(it.path).name })
    }

    @Test
    fun deleteStaysInsideRootAndKeepsNonEmptyDirs() {
        val root = tmp.newFolder("root")
        val outside = tmp.newFile("outside.tmp")
        val inside = File(root, "a.tmp").apply { writeText("abc") }
        val dir = File(root, "d").apply { mkdirs(); File(this, "x").writeText("1") }

        val result = Scanner.delete(
            root,
            listOf(
                FileItem(inside.path, 3),
                FileItem(outside.path, 0),
                FileItem(File(root, "../outside.tmp").path, 0),
                FileItem(dir.path, 0),
            ),
        )

        assertEquals(3L, result.freed)
        assertEquals(3, result.failed)
        assertFalse(inside.exists())
        assertTrue(outside.exists())
        assertTrue(dir.exists())
    }
}
