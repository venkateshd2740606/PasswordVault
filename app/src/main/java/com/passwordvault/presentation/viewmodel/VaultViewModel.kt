package com.passwordvault.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.passwordvault.data.local.VaultPinStore
import com.passwordvault.domain.model.DEFAULT_VAULT_CATEGORIES
import com.passwordvault.domain.model.VaultEntry
import com.passwordvault.domain.repository.VaultRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PinUiState(
    val pin: String = "",
    val confirmPin: String = "",
    val error: String? = null,
    val isSetupMode: Boolean = false
)

data class EditEntryUiState(
    val id: Long = 0,
    val title: String = "",
    val username: String = "",
    val password: String = "",
    val website: String = "",
    val notes: String = "",
    val category: String = "General",
    val showPassword: Boolean = false,
    val error: String? = null,
    val saved: Boolean = false
)

@HiltViewModel
class VaultViewModel @Inject constructor(
    private val repository: VaultRepository,
    private val pinStore: VaultPinStore
) : ViewModel() {

    val isPinSet = pinStore.isPinSet.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val isUnlocked = pinStore.isUnlocked.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    val entries: StateFlow<List<VaultEntry>> = _selectedCategory
        .flatMapLatest { cat -> repository.observeEntries(cat) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val storedCategories: StateFlow<List<String>> = repository.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCategories: StateFlow<List<String>> = combine(storedCategories, selectedCategory) { stored, _ ->
        (DEFAULT_VAULT_CATEGORIES + stored).distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DEFAULT_VAULT_CATEGORIES)

    private val _pinState = MutableStateFlow(PinUiState())
    val pinState: StateFlow<PinUiState> = _pinState.asStateFlow()

    private val _editState = MutableStateFlow(EditEntryUiState())
    val editState: StateFlow<EditEntryUiState> = _editState.asStateFlow()

    private val _changePinCurrent = MutableStateFlow("")
    private val _changePinNew = MutableStateFlow("")
    private val _changePinConfirm = MutableStateFlow("")
    private val _changePinError = MutableStateFlow<String?>(null)
    private val _changePinSuccess = MutableStateFlow(false)

    val changePinCurrent = _changePinCurrent.asStateFlow()
    val changePinNew = _changePinNew.asStateFlow()
    val changePinConfirm = _changePinConfirm.asStateFlow()
    val changePinError = _changePinError.asStateFlow()
    val changePinSuccess = _changePinSuccess.asStateFlow()

    fun filterCategory(category: String?) {
        _selectedCategory.value = category
    }

    fun updatePinState(transform: (PinUiState) -> PinUiState) {
        _pinState.value = transform(_pinState.value).copy(error = null)
    }

    fun submitPin(isSetup: Boolean) {
        val s = _pinState.value
        if (!pinStore.isValidPin(s.pin)) {
            _pinState.value = s.copy(error = "Enter a 4-6 digit PIN")
            return
        }
        viewModelScope.launch {
            if (isSetup) {
                if (s.pin != s.confirmPin) {
                    _pinState.value = s.copy(error = "PINs do not match")
                    return@launch
                }
                pinStore.setPin(s.pin)
                _pinState.value = PinUiState()
            } else {
                if (!pinStore.checkPin(s.pin)) {
                    _pinState.value = s.copy(error = "Incorrect PIN", pin = "")
                    return@launch
                }
                _pinState.value = PinUiState()
            }
        }
    }

    fun lockVault() {
        viewModelScope.launch { pinStore.lock() }
    }

    fun loadEntry(id: Long) {
        viewModelScope.launch {
            val entry = repository.getEntry(id) ?: return@launch
            _editState.value = EditEntryUiState(
                id = entry.id,
                title = entry.title,
                username = entry.username,
                password = entry.password,
                website = entry.website,
                notes = entry.notes,
                category = entry.category
            )
        }
    }

    fun resetEditState() {
        _editState.value = EditEntryUiState()
    }

    fun updateEditState(transform: (EditEntryUiState) -> EditEntryUiState) {
        _editState.value = transform(_editState.value).copy(error = null, saved = false)
    }

    fun saveEntry() {
        val s = _editState.value
        if (s.title.isBlank()) {
            _editState.value = s.copy(error = "Title is required")
            return
        }
        viewModelScope.launch {
            repository.saveEntry(
                VaultEntry(
                    id = s.id,
                    title = s.title,
                    username = s.username,
                    password = s.password,
                    website = s.website,
                    notes = s.notes,
                    category = s.category,
                    updatedAt = System.currentTimeMillis()
                )
            )
            _editState.value = EditEntryUiState(saved = true)
        }
    }

    fun deleteEntry(id: Long) {
        viewModelScope.launch { repository.deleteEntry(id) }
    }

    fun updateChangePinCurrent(v: String) { _changePinCurrent.value = v; _changePinError.value = null }
    fun updateChangePinNew(v: String) { _changePinNew.value = v; _changePinError.value = null }
    fun updateChangePinConfirm(v: String) { _changePinConfirm.value = v; _changePinError.value = null }

    fun submitChangePin() {
        val current = _changePinCurrent.value
        val newPin = _changePinNew.value
        val confirm = _changePinConfirm.value
        if (!pinStore.isValidPin(newPin)) {
            _changePinError.value = "New PIN must be 4-6 digits"
            return
        }
        if (newPin != confirm) {
            _changePinError.value = "New PINs do not match"
            return
        }
        viewModelScope.launch {
            if (!pinStore.changePin(current, newPin)) {
                _changePinError.value = "Current PIN is incorrect"
            } else {
                _changePinSuccess.value = true
                _changePinCurrent.value = ""
                _changePinNew.value = ""
                _changePinConfirm.value = ""
            }
        }
    }

    fun resetChangePinForm() {
        _changePinCurrent.value = ""
        _changePinNew.value = ""
        _changePinConfirm.value = ""
        _changePinError.value = null
        _changePinSuccess.value = false
    }
}
