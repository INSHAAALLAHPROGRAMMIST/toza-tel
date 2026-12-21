package uz.tozatel.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import uz.tozatel.app.core.InstallSource
import uz.tozatel.app.core.SourceKind
import uz.tozatel.app.core.Sources

class SourceTest {
    private fun kind(initiating: String?, installing: String? = null) =
        Sources.classify(initiating, installing).kind

    @Test
    fun recognisesStoresMessengersAndFiles() {
        assertEquals(SourceKind.PLAY, kind("com.android.vending", "com.android.vending"))
        assertEquals(SourceKind.STORE, kind("com.sec.android.app.samsungapps"))
        assertEquals(SourceKind.MESSENGER, kind("org.telegram.messenger"))
        assertEquals(SourceKind.FILES, kind("com.google.android.apps.nbu.files"))
        assertEquals(SourceKind.BROWSER, kind("com.android.chrome"))
        // Android 11 dan eski telefonlarda faqat "o'rnatuvchi" nomi bor.
        assertEquals(SourceKind.PLAY, kind(null, "com.android.vending"))
    }

    @Test
    fun doesNotGuess() {
        assertEquals(SourceKind.UNKNOWN, kind(null, null))
        assertEquals(SourceKind.UNKNOWN, kind("", ""))
        assertEquals(SourceKind.UNKNOWN, kind("com.android.shell", null))
        assertEquals(InstallSource(SourceKind.OTHER, "com.example.helper"), Sources.classify("com.example.helper", null))
        assertEquals(SourceKind.APK, kind("com.google.android.packageinstaller"))
        assertEquals(SourceKind.APK, kind(null, "com.miui.packageinstaller"))
    }

    @Test
    fun claimedPlayStoreNameIsNotTrusted() {
        // APK ochgan ilova o'rnatuvchi nomini "Play Market" deb yozdirishi mumkin.
        assertEquals(SourceKind.APK, kind("com.google.android.packageinstaller", "com.android.vending"))
        assertEquals(SourceKind.UNKNOWN, kind("com.android.shell", "com.android.vending"))
    }

    @Test
    fun describesWithAppName() {
        val source = InstallSource(SourceKind.MESSENGER, "org.telegram.messenger")
        assertEquals("Messenjer orqali: Telegram", Sources.describe(source, "Telegram"))
        assertEquals("Messenjer orqali: org.telegram.messenger", Sources.describe(source, null))
        assertEquals("Manbasi noma'lum", Sources.describe(InstallSource(SourceKind.UNKNOWN), null))
    }

    @Test
    fun describesSmsPermission() {
        assertNull(Sources.smsPower(read = false, receive = false, isDefaultSmsApp = false))
        assertEquals("SMS o'qiy oladi", Sources.smsPower(read = true, receive = true, isDefaultSmsApp = false))
        assertEquals("kelgan SMS'ni ko'ra oladi", Sources.smsPower(read = false, receive = true, isDefaultSmsApp = false))
        assertEquals("SMS o'qiy oladi (asosiy SMS ilovangiz)", Sources.smsPower(read = true, receive = false, isDefaultSmsApp = true))
    }
}
