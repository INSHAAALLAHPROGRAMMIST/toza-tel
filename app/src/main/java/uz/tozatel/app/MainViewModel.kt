package uz.tozatel.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uz.tozatel.app.core.Category
import uz.tozatel.app.core.FileItem
import uz.tozatel.app.core.Junk
import uz.tozatel.app.core.ScanResult
import uz.tozatel.app.core.Scanner
import uz.tozatel.app.data.AppEntry
import uz.tozatel.app.data.Device
import uz.tozatel.app.data.Journal
import uz.tozatel.app.data.PowerfulApp
import uz.tozatel.app.data.Storage

class MainViewModel(app: Application) : AndroidViewModel(app) {
    var fileAccess by mutableStateOf(false)
        private set
    var usageAccess by mutableStateOf(false)
        private set
    var storage by mutableStateOf(Storage(0, 0))
        private set
    var apps by mutableStateOf<List<AppEntry>?>(null)
        private set
    var powerful by mutableStateOf<List<PowerfulApp>>(emptyList())
        private set
    var scan by mutableStateOf<ScanResult?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set
    var chosen by mutableStateOf(Category.entries.filter { it.defaultOn }.toSet())
        private set
    var chosenBig by mutableStateOf(emptySet<String>())
        private set

    /** Ilova oldinga chiqqanda: ruxsatlar va ro'yxatlar o'zgargan bo'lishi mumkin. */
    fun refresh() {
        val context = getApplication<Application>()
        fileAccess = Device.hasFileAccess(context)
        usageAccess = Device.hasUsageAccess(context)
        viewModelScope.launch {
            storage = withContext(Dispatchers.IO) { Device.storage() }
            powerful = withContext(Dispatchers.IO) { Device.powerfulApps(context) }
            apps = withContext(Dispatchers.IO) { Device.apps(context) }
        }
    }

    fun toggle(category: Category) {
        chosen = if (category in chosen) chosen - category else chosen + category
    }

    fun toggleBig(path: String) {
        chosenBig = if (path in chosenBig) chosenBig - path else chosenBig + path
    }

    fun clearMessage() {
        message = null
    }

    fun startScan() {
        if (busy) return
        busy = true
        message = null
        viewModelScope.launch {
            scan = withContext(Dispatchers.IO) { Scanner.scan(Device.root()) }
            chosenBig = emptySet()
            busy = false
        }
    }

    fun selectedJunk(): List<FileItem> =
        scan?.junk?.filterKeys { it in chosen }?.values?.flatten().orEmpty()

    fun selectedBig(): List<FileItem> = scan?.big?.filter { it.path in chosenBig }.orEmpty()

    fun delete(items: List<FileItem>) {
        if (busy || items.isEmpty()) return
        busy = true
        val context = getApplication<Application>()
        viewModelScope.launch {
            val (result, fresh) = withContext(Dispatchers.IO) {
                val result = Scanner.delete(Device.root(), items)
                Journal.add(context, result)
                result to Scanner.scan(Device.root())
            }
            scan = fresh
            chosenBig = emptySet()
            storage = Device.storage()
            message = "${result.deleted.size} ta o'chirildi, ${Junk.formatSize(result.freed)} bo'shadi." +
                if (result.failed > 0) " ${result.failed} tasini o'chirib bo'lmadi." else ""
            busy = false
        }
    }
}
