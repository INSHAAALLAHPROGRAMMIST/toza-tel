package uz.tozatel.app.core

/** Ilova qayerdan o'rnatilgani. */
enum class SourceKind { PLAY, STORE, MESSENGER, FILES, BROWSER, APK, OTHER, UNKNOWN }

/** [via]: o'rnatgan ilovaning paket nomi (noma'lum bo'lsa yo'q). */
data class InstallSource(val kind: SourceKind, val via: String? = null)

/** Android aytgan paket nomlaridan xulosa chiqaradi. Aytilmagan narsa taxmin qilinmaydi. */
object Sources {
    private const val PLAY = "com.android.vending"
    private const val SHELL = "com.android.shell"

    private val STORES = setOf(
        "com.sec.android.app.samsungapps", "com.huawei.appmarket", "com.hihonor.appmarket",
        "com.xiaomi.mipicks", "com.xiaomi.market", "com.heytap.market", "com.oppo.market",
        "com.vivo.appstore", "com.bbk.appstore", "com.transsnet.store", "com.amazon.venezia",
        "org.fdroid.fdroid", "com.aurora.store", "ru.vk.store", "com.apkpure.aegon", "com.uptodown",
    )
    private val MESSENGERS = setOf(
        "org.telegram.messenger", "org.telegram.messenger.web", "org.telegram.messenger.beta",
        "org.telegram.plus", "org.thunderdog.challegram", "nekox.messenger", "tw.nekomimi.nekogram",
        "com.whatsapp", "com.whatsapp.w4b", "com.imo.android.imoim",
    )
    private val FILE_MANAGERS = setOf(
        "com.google.android.apps.nbu.files", "com.android.documentsui", "com.google.android.documentsui",
        "com.sec.android.app.myfiles", "com.mi.android.globalFileexplorer", "com.huawei.filemanager",
        "com.hihonor.filemanager", "com.ghisler.android.TotalCommander", "ru.zdevs.zarchiver",
        "pl.solidexplorer2", "com.alphainventor.filemanager",
    )
    private val BROWSERS = setOf(
        "com.android.chrome", "org.mozilla.firefox", "com.opera.browser", "com.opera.mini.native",
        "com.microsoft.emmx", "com.brave.browser", "com.yandex.browser", "com.sec.android.app.sbrowser",
        "com.UCMobile.intl",
    )

    /** Tizimning APK o'rnatish oynasi: faylni qaysi ilova ochganini Android aytmaydi. */
    private fun isSystemInstaller(pkg: String) = pkg.endsWith(".packageinstaller")

    /**
     * [initiating]: o'rnatishni haqiqatan boshlagan ilova (Android 11+). [installing]: "o'rnatuvchi"
     * deb yozilgan nom; uni APK ochgan ilova o'zi ko'rsatishi mumkin, shuning uchun ikkinchi o'rinda.
     */
    fun classify(initiating: String?, installing: String?): InstallSource {
        val actor = initiating?.takeIf { it.isNotBlank() } ?: installing?.takeIf { it.isNotBlank() }
        return when {
            actor == null || actor == SHELL -> InstallSource(SourceKind.UNKNOWN)
            isSystemInstaller(actor) -> InstallSource(SourceKind.APK)
            actor == PLAY -> InstallSource(SourceKind.PLAY, actor)
            actor in STORES -> InstallSource(SourceKind.STORE, actor)
            actor in MESSENGERS -> InstallSource(SourceKind.MESSENGER, actor)
            actor in FILE_MANAGERS -> InstallSource(SourceKind.FILES, actor)
            actor in BROWSERS -> InstallSource(SourceKind.BROWSER, actor)
            else -> InstallSource(SourceKind.OTHER, actor)
        }
    }

    /** [viaName]: [InstallSource.via] ilovasining ekrandagi nomi. */
    fun describe(source: InstallSource, viaName: String?): String {
        val name = viaName ?: source.via.orEmpty()
        return when (source.kind) {
            SourceKind.PLAY -> "Play Market'dan"
            SourceKind.STORE -> "Boshqa do'kondan: $name"
            SourceKind.MESSENGER -> "Messenjer orqali: $name"
            SourceKind.FILES -> "Fayl menejeri orqali: $name"
            SourceKind.BROWSER -> "Brauzer orqali: $name"
            SourceKind.APK -> "APK fayldan (qaysi ilovada ochilgani noma'lum)"
            SourceKind.OTHER -> "$name orqali"
            SourceKind.UNKNOWN -> "Manbasi noma'lum"
        }
    }

    /** SMS huquqi haqida qisqa yozuv; huquq yo'q bo'lsa null. */
    fun smsPower(read: Boolean, receive: Boolean, isDefaultSmsApp: Boolean): String? {
        val power = when {
            read -> "SMS o'qiy oladi"
            receive -> "kelgan SMS'ni ko'ra oladi"
            else -> return null
        }
        return if (isDefaultSmsApp) "$power (asosiy SMS ilovangiz)" else power
    }
}
