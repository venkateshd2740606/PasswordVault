package com.passwordvault.presentation.ui.screens.vault

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.passwordvault.domain.model.VaultEntry
import com.passwordvault.presentation.viewmodel.VaultViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PinLockScreen(
    isSetup: Boolean,
    onUnlocked: () -> Unit,
    viewModel: VaultViewModel = hiltViewModel()
) {
    val state by viewModel.pinState.collectAsState()
    val isUnlocked by viewModel.isUnlocked.collectAsState()

    LaunchedEffect(isUnlocked) {
        if (isUnlocked && !isSetup) onUnlocked()
    }
    LaunchedEffect(isUnlocked, isSetup) {
        if (isUnlocked && isSetup) onUnlocked()
    }

    Scaffold(topBar = { TopAppBar(title = { Text(if (isSetup) "Set Master PIN" else "Unlock Vault") }) }) { padding ->
        Column(
            Modifier.padding(padding).padding(24.dp).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.Lock, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
            Text(
                if (isSetup) "Create a 4-6 digit PIN to protect your vault" else "Enter your PIN",
                style = MaterialTheme.typography.bodyLarge
            )
            PinField(
                value = state.pin,
                onValueChange = { viewModel.updatePinState { s -> s.copy(pin = it.filter { c -> c.isDigit() }.take(6)) } },
                label = "PIN"
            )
            if (isSetup) {
                PinField(
                    value = state.confirmPin,
                    onValueChange = { viewModel.updatePinState { s -> s.copy(confirmPin = it.filter { c -> c.isDigit() }.take(6)) } },
                    label = "Confirm PIN"
                )
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                onClick = { viewModel.submitPin(isSetup) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isSetup) "Create PIN" else "Unlock")
            }
        }
    }
}

@Composable
private fun PinField(value: String, onValueChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = Modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultListScreen(
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onCategories: () -> Unit,
    onSettings: () -> Unit,
    onLock: () -> Unit,
    viewModel: VaultViewModel = hiltViewModel()
) {
    val entries by viewModel.entries.collectAsState()
    val category by viewModel.selectedCategory.collectAsState()
    val categories by viewModel.allCategories.collectAsState()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (category == null) "Password Vault" else category!!) },
                actions = {
                    IconButton(onClick = onCategories) { Icon(Icons.Default.Category, "Categories") }
                    IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, "Settings") }
                    IconButton(onClick = onLock) { Icon(Icons.Default.Lock, "Lock") }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) { Icon(Icons.Default.Add, "Add") }
        }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = category == null,
                    onClick = { viewModel.filterCategory(null) },
                    label = { Text("All") }
                )
                categories.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { viewModel.filterCategory(cat) },
                        label = { Text(cat) }
                    )
                }
            }
            if (entries.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No entries yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(entries, key = { it.id }) { entry ->
                        VaultEntryCard(
                            entry = entry,
                            onEdit = { onEdit(entry.id) },
                            onCopyPassword = { copyToClipboard(context, "password", entry.password) },
                            onDelete = { viewModel.deleteEntry(entry.id) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VaultEntryCard(
    entry: VaultEntry,
    onEdit: () -> Unit,
    onCopyPassword: () -> Unit,
    onDelete: () -> Unit
) {
    var showDelete by remember { mutableStateOf(false) }
    Card(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(entry.title, fontWeight = FontWeight.Bold)
                Text(entry.category, style = MaterialTheme.typography.labelSmall)
            }
            if (entry.username.isNotBlank()) Text("User: ${entry.username}", style = MaterialTheme.typography.bodySmall)
            if (entry.website.isNotBlank()) Text(entry.website, style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onCopyPassword) { Text("Copy password") }
                TextButton(onClick = { showDelete = true }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Delete entry?") },
            text = { Text("Remove \"${entry.title}\" from vault?") },
            confirmButton = {
                TextButton(onClick = { onDelete(); showDelete = false }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditVaultEntryScreen(
    entryId: Long?,
    onDone: () -> Unit,
    viewModel: VaultViewModel = hiltViewModel()
) {
    val state by viewModel.editState.collectAsState()
    val categories by viewModel.allCategories.collectAsState()

    LaunchedEffect(entryId) {
        if (entryId != null && entryId > 0) viewModel.loadEntry(entryId)
        else viewModel.resetEditState()
    }
    LaunchedEffect(state.saved) { if (state.saved) onDone() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (entryId == null || entryId == 0L) "Add Entry" else "Edit Entry") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.padding(padding).padding(16.dp).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = state.title,
                onValueChange = { viewModel.updateEditState { s -> s.copy(title = it) } },
                label = { Text("Title *") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.username,
                onValueChange = { viewModel.updateEditState { s -> s.copy(username = it) } },
                label = { Text("Username") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.password,
                onValueChange = { viewModel.updateEditState { s -> s.copy(password = it) } },
                label = { Text("Password") },
                visualTransformation = if (state.showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { viewModel.updateEditState { s -> s.copy(showPassword = !s.showPassword) } }) {
                        Icon(if (state.showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility, null)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.website,
                onValueChange = { viewModel.updateEditState { s -> s.copy(website = it) } },
                label = { Text("Website") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.notes,
                onValueChange = { viewModel.updateEditState { s -> s.copy(notes = it) } },
                label = { Text("Notes") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )
            var expanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                OutlinedTextField(
                    value = state.category,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Category") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat) },
                            onClick = {
                                viewModel.updateEditState { s -> s.copy(category = cat) }
                                expanded = false
                            }
                        )
                    }
                }
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = { viewModel.saveEntry() }, modifier = Modifier.fillMaxWidth()) {
                Text("Save")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(onBack: () -> Unit, viewModel: VaultViewModel = hiltViewModel()) {
    val stored by viewModel.storedCategories.collectAsState()
    val all by viewModel.allCategories.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Categories") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Text("Default categories", fontWeight = FontWeight.Bold) }
            items(all) { cat ->
                val inUse = stored.contains(cat)
                ListItem(
                    headlineContent = { Text(cat) },
                    supportingContent = { Text(if (inUse) "In use" else "Default") }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultSettingsScreen(onBack: () -> Unit, viewModel: VaultViewModel = hiltViewModel()) {
    val current by viewModel.changePinCurrent.collectAsState()
    val newPin by viewModel.changePinNew.collectAsState()
    val confirm by viewModel.changePinConfirm.collectAsState()
    val error by viewModel.changePinError.collectAsState()
    val success by viewModel.changePinSuccess.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.padding(padding).padding(16.dp).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Change PIN", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            PinField(current, { viewModel.updateChangePinCurrent(it.filter { c -> c.isDigit() }.take(6)) }, "Current PIN")
            PinField(newPin, { viewModel.updateChangePinNew(it.filter { c -> c.isDigit() }.take(6)) }, "New PIN")
            PinField(confirm, { viewModel.updateChangePinConfirm(it.filter { c -> c.isDigit() }.take(6)) }, "Confirm new PIN")
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (success) Text("PIN changed successfully", color = MaterialTheme.colorScheme.primary)
            Button(onClick = { viewModel.submitChangePin() }, modifier = Modifier.fillMaxWidth()) {
                Text("Update PIN")
            }
            Text(
                "All data is stored locally on this device. No cloud sync.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}
