package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.Obra
import com.example.data.repository.ObraRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ObraViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ObraRepository
    val allObras: StateFlow<List<Obra>>

    init {
        val database = AppDatabase.getDatabase(application)
        repository = ObraRepository(database.obraDao())
        allObras = repository.allObras.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    // App Preferences / UI States
    private val _isDarkMode = MutableStateFlow(false)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _isDetailedView = MutableStateFlow(false) // Toggle between Miniatura (false) and Grandes Detalhes (true)
    val isDetailedView: StateFlow<Boolean> = _isDetailedView.asStateFlow()

    // ---------------- BIOMETRIC AUTHENTICATION STATES ----------------
    private val _isBiometricLoginEnabled = MutableStateFlow(false)
    val isBiometricLoginEnabled: StateFlow<Boolean> = _isBiometricLoginEnabled.asStateFlow()

    private val _isUserAuthenticated = MutableStateFlow(true) // Starts as true. If biometric is enabled, we prompt verification
    val isUserAuthenticated: StateFlow<Boolean> = _isUserAuthenticated.asStateFlow()

    private val _registeredFingerprints = MutableStateFlow(setOf("Nilton (Dono)", "Valdecir (Supervisor)"))
    val registeredFingerprints: StateFlow<Set<String>> = _registeredFingerprints.asStateFlow()

    fun toggleDarkMode() {
        _isDarkMode.value = !_isDarkMode.value
    }

    fun toggleDetailedView() {
        _isDetailedView.value = !_isDetailedView.value
    }

    fun setBiometricLoginEnabled(enabled: Boolean) {
        _isBiometricLoginEnabled.value = enabled
        if (enabled && _registeredFingerprints.value.isEmpty()) {
            _registeredFingerprints.value = setOf("Nilton (Dono)")
        }
        if (enabled) {
            _isUserAuthenticated.value = false
        } else {
            _isUserAuthenticated.value = true
        }
    }

    fun authenticateUser(success: Boolean) {
        if (success) {
            _isUserAuthenticated.value = true
        }
    }

    fun logoutUser() {
        if (_isBiometricLoginEnabled.value) {
            _isUserAuthenticated.value = false
        }
    }

    fun registerFingerprint(name: String): Boolean {
        if (name.isBlank()) return false
        val current = _registeredFingerprints.value.toMutableSet()
        current.add(name)
        _registeredFingerprints.value = current
        return true
    }

    fun deleteFingerprint(name: String) {
        val current = _registeredFingerprints.value.toMutableSet()
        current.remove(name)
        _registeredFingerprints.value = current
        if (current.isEmpty()) {
            _isBiometricLoginEnabled.value = false
            _isUserAuthenticated.value = true
        }
    }

    // Dynamic Lists & Summaries
    val materialSummary: StateFlow<List<MaterialMetric>> = allObras.combine(MutableStateFlow(Unit)) { obras, _ ->
        val summaryMap = mutableMapOf<String, Double>()
        obras.forEach { obra ->
            try {
                val arr = JSONArray(obra.productsJson)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val name = obj.getString("name").trim().lowercase().capitalize()
                    val qty = obj.getDouble("quantity")
                    summaryMap[name] = (summaryMap[name] ?: 0.0) + qty
                }
            } catch (e: Exception) {
                // Ignore parsing issues
            }
        }
        summaryMap.map { MaterialMetric(it.key, it.value) }.sortedByDescending { it.quantity }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val startReminders: StateFlow<List<Obra>> = allObras.combine(MutableStateFlow(Unit)) { obras, _ ->
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val today = Calendar.getInstance()
        today.set(Calendar.HOUR_OF_DAY, 0)
        today.set(Calendar.MINUTE, 0)
        today.set(Calendar.SECOND, 0)
        today.set(Calendar.MILLISECOND, 0)

        obras.filter { obra ->
            // Remind about obras that are "Aguardando" or "Iniciada"
            val stateMatch = obra.status.equals("Aguardando", ignoreCase = true) ||
                    obra.status.equals("Iniciada", ignoreCase = true)
            
            var isSoon = false
            try {
                val start = sdf.parse(obra.startDate)
                if (start != null) {
                    val startCal = Calendar.getInstance().apply { time = start }
                    val diff = (startCal.timeInMillis - today.timeInMillis) / (1000 * 60 * 60 * 24)
                    // Remind if starting in the next 7 days or already late
                    isSoon = diff in -2..7
                }
            } catch (e: Exception) {
                isSoon = true // Default to true if unparseable but matches status
            }
            stateMatch && isSoon
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val testReminders: StateFlow<List<Obra>> = allObras.combine(MutableStateFlow(Unit)) { obras, _ ->
        obras.filter { obra ->
            // Remind about tightness tests that are NOT finished
            obra.hasWaterTightnessTest && !obra.isTestFinished
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())


    // Form state variables for creating/editing active construction record
    var clientName = MutableStateFlow("")
    var clientAddress = MutableStateFlow("")
    var serviceType = MutableStateFlow("Impermeabilização") // "Impermeabilização", "Reparo" or "Análise"
    var startDate = MutableStateFlow("")
    var endDate = MutableStateFlow("")
    var status = MutableStateFlow("Iniciada") // "Em andamento", "Iniciada", "Cancelada", "Aguardando", "Pausada"
    var description = MutableStateFlow("")
    
    // Workers: Sidnei (Supervisor), Nilton, Valdecir, Geovane, Giovani
    private val _selectedWorkers = MutableStateFlow(setOf<String>())
    val selectedWorkers = _selectedWorkers.asStateFlow()

    fun toggleWorker(workerName: String) {
        val current = _selectedWorkers.value.toMutableSet()
        if (current.contains(workerName)) {
            current.remove(workerName)
        } else {
            current.add(workerName)
        }
        _selectedWorkers.value = current
    }

    fun clearWorkers() {
        _selectedWorkers.value = emptySet()
    }

    fun setWorkers(workers: Set<String>) {
        _selectedWorkers.value = workers
    }

    // Tightness test sub-form state
    var hasWaterTightnessTest = MutableStateFlow(false)
    var testStartDate = MutableStateFlow("")
    var testEndDate = MutableStateFlow("")
    var testInitialVolume = MutableStateFlow("")
    var testFinalVolume = MutableStateFlow("")
    var isTestFinished = MutableStateFlow(false)

    // Products dynamic list state
    private val _addedProducts = MutableStateFlow(listListOf<ProductItem>())
    val addedProducts = _addedProducts.asStateFlow()

    fun addProduct(name: String, qty: Double) {
        if (name.isBlank() || qty <= 0.0) return
        val list = _addedProducts.value.toMutableList()
        // Accumulate if product name exists
        val existingIndex = list.indexOfFirst { it.name.equals(name, ignoreCase = true) }
        if (existingIndex != -1) {
            val existing = list[existingIndex]
            list[existingIndex] = existing.copy(quantity = existing.quantity + qty)
        } else {
            list.add(ProductItem(name, qty))
        }
        _addedProducts.value = list
    }

    fun removeProduct(index: Int) {
        val list = _addedProducts.value.toMutableList()
        if (index in list.indices) {
            list.removeAt(index)
            _addedProducts.value = list
        }
    }

    fun clearProducts() {
        _addedProducts.value = emptyList()
    }

    fun setProducts(products: List<ProductItem>) {
        _addedProducts.value = products
    }

    // Post-construction
    var hasPostConstruction = MutableStateFlow(false)
    var postConstructionNotes = MutableStateFlow("")

    // Photos dynamic state
    private val _photos = MutableStateFlow(listListOf<String>())
    val photos = _photos.asStateFlow()

    fun addPhoto(photoUrl: String) {
        val list = _photos.value.toMutableList()
        list.add(photoUrl)
        _photos.value = list
    }

    fun removePhoto(index: Int) {
        val list = _photos.value.toMutableList()
        if (index in list.indices) {
            list.removeAt(index)
            _photos.value = list
        }
    }

    fun clearPhotos() {
        _photos.value = emptyList()
    }

    fun setPhotos(photoUrls: List<String>) {
        _photos.value = photoUrls
    }

    // Observations at the end
    var observations = MutableStateFlow("")

    // Active editing ID (if null, creating a new construction)
    private val _editingId = MutableStateFlow<Int?>(null)
    val editingId: StateFlow<Int?> = _editingId.asStateFlow()

    fun editObra(obra: Obra) {
        _editingId.value = obra.id
        clientName.value = obra.clientName
        clientAddress.value = obra.clientAddress
        serviceType.value = obra.serviceType
        startDate.value = obra.startDate
        endDate.value = obra.endDate
        status.value = obra.status
        description.value = obra.description
        
        // Parse workers
        val workers = obra.executedBy.split(", ").filter { it.isNotBlank() }.toSet()
        _selectedWorkers.value = workers

        hasWaterTightnessTest.value = obra.hasWaterTightnessTest
        testStartDate.value = obra.testStartDate
        testEndDate.value = obra.testEndDate
        testInitialVolume.value = if (obra.testInitialVolume == 0.0) "" else obra.testInitialVolume.toString()
        testFinalVolume.value = if (obra.testFinalVolume == 0.0) "" else obra.testFinalVolume.toString()
        isTestFinished.value = obra.isTestFinished

        // Parse products
        val products = mutableListOf<ProductItem>()
        try {
            val arr = JSONArray(obra.productsJson)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                products.add(ProductItem(obj.getString("name"), obj.getDouble("quantity")))
            }
        } catch (_: Exception) {}
        _addedProducts.value = products

        hasPostConstruction.value = obra.hasPostConstruction
        postConstructionNotes.value = obra.postConstructionNotes

        // Parse photos
        val loadedPhotos = mutableListOf<String>()
        try {
            val arr = JSONArray(obra.photosJson)
            for (i in 0 until arr.length()) {
                loadedPhotos.add(arr.getString(i))
            }
        } catch (_: Exception) {}
        _photos.value = loadedPhotos

        observations.value = obra.observations
    }

    fun clearForm() {
        _editingId.value = null
        clientName.value = ""
        clientAddress.value = ""
        serviceType.value = "Impermeabilização"
        startDate.value = ""
        endDate.value = ""
        status.value = "Iniciada"
        description.value = ""
        _selectedWorkers.value = emptySet()
        hasWaterTightnessTest.value = false
        testStartDate.value = ""
        testEndDate.value = ""
        testInitialVolume.value = ""
        testFinalVolume.value = ""
        isTestFinished.value = false
        _addedProducts.value = emptyList()
        hasPostConstruction.value = false
        postConstructionNotes.value = ""
        _photos.value = emptyList()
        observations.value = ""
    }

    fun saveContractor(): Boolean {
        if (clientName.value.isBlank() || clientAddress.value.isBlank()) {
            return false // Validation failed
        }

        val workersText = _selectedWorkers.value.joinToString(", ")

        // Encode products list as JSON
        val productsArray = JSONArray()
        _addedProducts.value.forEach { item ->
            val obj = JSONObject()
            obj.put("name", item.name)
            obj.put("quantity", item.quantity)
            productsArray.put(obj)
        }

        // Encode photos list as JSON
        val photosArray = JSONArray()
        _photos.value.forEach { photo ->
            photosArray.put(photo)
        }

        val parsedInitVol = testInitialVolume.value.replace(",", ".").toDoubleOrNull() ?: 0.0
        val parsedFinVol = testFinalVolume.value.replace(",", ".").toDoubleOrNull() ?: 0.0

        val newObra = Obra(
            id = _editingId.value ?: 0,
            clientName = clientName.value.trim(),
            clientAddress = clientAddress.value.trim(),
            serviceType = serviceType.value,
            startDate = startDate.value.trim(),
            endDate = endDate.value.trim(),
            status = status.value,
            description = description.value.trim(),
            executedBy = workersText,
            hasWaterTightnessTest = hasWaterTightnessTest.value,
            testStartDate = testStartDate.value.trim(),
            testEndDate = testEndDate.value.trim(),
            testInitialVolume = parsedInitVol,
            testFinalVolume = parsedFinVol,
            isTestFinished = isTestFinished.value,
            productsJson = productsArray.toString(),
            hasPostConstruction = hasPostConstruction.value,
            postConstructionNotes = postConstructionNotes.value.trim(),
            photosJson = photosArray.toString(),
            observations = observations.value.trim(),
            timestamp = System.currentTimeMillis()
        )

        viewModelScope.launch {
            if (_editingId.value == null) {
                repository.insert(newObra)
            } else {
                repository.update(newObra)
            }
            clearForm()
        }
        return true
    }

    fun deleteObra(obra: Obra) {
        viewModelScope.launch {
            repository.delete(obra)
        }
    }

    private fun <T> listListOf(): List<T> = emptyList()
}

// Helpers
data class ProductItem(val name: String, val quantity: Double)
data class MaterialMetric(val name: String, val quantity: Double)

fun calculateDaysBetween(start: String, end: String): Int {
    try {
        val format = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val startDate = format.parse(start) ?: return 1
        val endDate = format.parse(end) ?: return 1
        val diff = endDate.time - startDate.time
        val days = Math.round(diff.toDouble() / (1000.0 * 60.0 * 60.0 * 24.0)).toInt()
        return if (days <= 0) 1 else days
    } catch (e: Exception) {
        return 1
    }
}
