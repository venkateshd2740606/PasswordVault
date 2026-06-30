package com.passwordvault.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.passwordvault.presentation.ui.screens.vault.*
import com.passwordvault.presentation.viewmodel.VaultViewModel

sealed class VaultRoute(val route: String) {
    data object PinSetup : VaultRoute("pin_setup")
    data object PinUnlock : VaultRoute("pin_unlock")
    data object VaultList : VaultRoute("vault_list")
    data object AddEntry : VaultRoute("add_entry")
    data object EditEntry : VaultRoute("edit_entry/{entryId}") {
        fun create(id: Long) = "edit_entry/$id"
    }
    data object Categories : VaultRoute("categories")
    data object Settings : VaultRoute("settings")
}

@Composable
fun PasswordVaultNavHost(viewModel: VaultViewModel = hiltViewModel()) {
    val navController = rememberNavController()
    val isPinSet by viewModel.isPinSet.collectAsState()
    val isUnlocked by viewModel.isUnlocked.collectAsState()

    val startDestination = when {
        !isPinSet -> VaultRoute.PinSetup.route
        !isUnlocked -> VaultRoute.PinUnlock.route
        else -> VaultRoute.VaultList.route
    }

    key(isPinSet, isUnlocked) {
        NavHost(navController, startDestination = startDestination) {
        composable(VaultRoute.PinSetup.route) {
            PinLockScreen(isSetup = true, onUnlocked = {
                navController.navigate(VaultRoute.VaultList.route) {
                    popUpTo(VaultRoute.PinSetup.route) { inclusive = true }
                }
            })
        }
        composable(VaultRoute.PinUnlock.route) {
            PinLockScreen(isSetup = false, onUnlocked = {
                navController.navigate(VaultRoute.VaultList.route) {
                    popUpTo(VaultRoute.PinUnlock.route) { inclusive = true }
                }
            })
        }
        composable(VaultRoute.VaultList.route) {
            VaultListScreen(
                onAdd = { navController.navigate(VaultRoute.AddEntry.route) },
                onEdit = { id -> navController.navigate(VaultRoute.EditEntry.create(id)) },
                onCategories = { navController.navigate(VaultRoute.Categories.route) },
                onSettings = { navController.navigate(VaultRoute.Settings.route) },
                onLock = {
                    viewModel.lockVault()
                    navController.navigate(VaultRoute.PinUnlock.route) {
                        popUpTo(VaultRoute.VaultList.route) { inclusive = true }
                    }
                }
            )
        }
        composable(VaultRoute.AddEntry.route) {
            EditVaultEntryScreen(entryId = null, onDone = { navController.popBackStack() })
        }
        composable(
            VaultRoute.EditEntry.route,
            arguments = listOf(navArgument("entryId") { type = NavType.LongType })
        ) { backStack ->
            val id = backStack.arguments?.getLong("entryId") ?: 0L
            EditVaultEntryScreen(entryId = id, onDone = { navController.popBackStack() })
        }
        composable(VaultRoute.Categories.route) {
            CategoriesScreen(onBack = { navController.popBackStack() })
        }
        composable(VaultRoute.Settings.route) {
            VaultSettingsScreen(onBack = { navController.popBackStack() })
        }
        }
    }
}
