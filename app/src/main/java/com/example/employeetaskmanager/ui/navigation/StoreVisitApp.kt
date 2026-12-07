package com.example.employeetaskmanager.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.employeetaskmanager.data.auth.SessionManager
import com.example.employeetaskmanager.data.store.model.Store
import com.example.employeetaskmanager.ui.auth.LoginScreen
import com.example.employeetaskmanager.ui.auth.LoginViewModel
import com.example.employeetaskmanager.ui.screens.TaskListScreen
import com.example.employeetaskmanager.ui.store.StoreSelectionScreen
import com.example.employeetaskmanager.ui.store.StoreSelectionViewModel
import com.example.employeetaskmanager.ui.viewmodel.TaskViewModel

sealed interface AppRoute {
    object Login : AppRoute
    object StoreSelection : AppRoute
    data class TaskWorkspace(val selectedStore: Store) : AppRoute
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreVisitApp(
    sessionManager: SessionManager,
    loginViewModel: LoginViewModel,
    storeSelectionViewModel: StoreSelectionViewModel,
    taskViewModel: TaskViewModel,
    modifier: Modifier = Modifier
) {
    var currentRoute by remember {
        mutableStateOf<AppRoute>(
            if (sessionManager.isLoggedIn()) AppRoute.StoreSelection else AppRoute.Login
        )
    }

    when (val route = currentRoute) {
        is AppRoute.Login -> {
            LoginScreen(
                viewModel = loginViewModel,
                onLoginSuccess = {
                    currentRoute = AppRoute.StoreSelection
                },
                modifier = modifier
            )
        }

        is AppRoute.StoreSelection -> {
            StoreSelectionScreen(
                viewModel = storeSelectionViewModel,
                onStoreSelected = { store ->
                    currentRoute = AppRoute.TaskWorkspace(store)
                },
                onLogout = {
                    loginViewModel.resetUiState()
                    currentRoute = AppRoute.Login
                },
                modifier = modifier
            )
        }

        is AppRoute.TaskWorkspace -> {
            val store = route.selectedStore
            val userSession = sessionManager.getSession()

            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = store.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Code: ${store.code} • ${store.city}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = { currentRoute = AppRoute.StoreSelection }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back to Store Selection",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = {
                                    sessionManager.clearSession()
                                    loginViewModel.resetUiState()
                                    currentRoute = AppRoute.Login
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                    contentDescription = "Logout",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                },
                modifier = modifier
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    // Selected Store Header Information Banner
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Storefront,
                                contentDescription = "Store Banner",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Store Visit Workspace",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Contact: ${store.contactPerson} (${store.phone})",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            userSession?.let {
                                Text(
                                    text = "Rep: ${it.fullName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Render Week 1-3 TaskListScreen
                    TaskListScreen(
                        viewModel = taskViewModel,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
