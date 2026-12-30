package com.dropora.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import com.dropora.app.ui.theme.SunsetOrange
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.dropora.app.data.UserRole
import com.dropora.app.ui.screens.AdminScreen
import com.dropora.app.ui.screens.CreateDropScreen
import com.dropora.app.ui.screens.DeliveryReportsScreen
import com.dropora.app.ui.screens.DropDetailScreen
import com.dropora.app.ui.screens.DropMapScreen
import com.dropora.app.ui.screens.DropsScreen
import com.dropora.app.ui.screens.EditProfileScreen
import com.dropora.app.ui.screens.HomeScreen
import com.dropora.app.ui.screens.HubsScreen
import com.dropora.app.ui.screens.LiveTrackingScreen
import com.dropora.app.ui.screens.MaterialAllocationScreen
import com.dropora.app.ui.screens.ProfileScreen
import com.dropora.app.ui.screens.ReliefManagementScreen
import com.dropora.app.ui.screens.ReliefRequestScreen
import com.dropora.app.ui.screens.ReliefResourceScreen
import com.dropora.app.ui.screens.ReliefRouteSheetScreen
import com.dropora.app.ui.screens.RoutePlannerScreen
import com.dropora.app.ui.screens.SafetyGuidesScreen
import com.dropora.app.ui.screens.VolunteerManagementScreen
import com.dropora.app.ui.screens.VolunteerScreen
import com.dropora.app.ui.viewmodel.DroporaViewModel
import kotlinx.coroutines.launch

private object Routes {
    const val HOME = "home"
    const val DROPS = "drops"
    const val HUBS = "hubs"
    const val PROFILE = "profile"
    const val CREATE = "create"
    const val DETAIL = "detail/{dropId}"
    const val EDIT_PROFILE = "edit_profile"
    const val RELIEF = "relief"
    const val RELIEF_MANAGE = "relief_manage"
    const val RELIEF_RESOURCES = "relief_resources"
    const val VOLUNTEER_MANAGE = "volunteer_manage"
    const val ALLOCATIONS = "allocations"
    const val MAP = "map"
    const val ROUTE_PLANNER = "route_planner"
    const val ROUTE_SHEET = "route_sheet"
    const val LIVE_TRACK = "live_track/{dropId}"
    const val SAFETY_GUIDES = "safety_guides"
    const val REPORTS = "reports"

    fun detail(dropId: String) = "detail/$dropId"
    fun liveTrack(dropId: String) = "live_track/$dropId"
}

private data class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val bottomTabs = listOf(
    BottomTab(Routes.HOME, "Home", Icons.Rounded.Home),
    BottomTab(Routes.DROPS, "Drops", Icons.Rounded.LocalShipping),
    BottomTab(Routes.HUBS, "Hubs", Icons.Rounded.Storefront),
    BottomTab(Routes.PROFILE, "Profile", Icons.Rounded.Person)
)

@Composable
fun DroporaApp(
    viewModel: DroporaViewModel,
    onOpenWelcome: () -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val activeRole = uiState.settings.role
    val roleHomeTab = when (activeRole) {
        UserRole.USER -> BottomTab(Routes.HOME, "Home", Icons.Rounded.Home)
        UserRole.VOLUNTEER -> BottomTab(Routes.HOME, "Tasks", Icons.Rounded.VolunteerActivism)
        UserRole.ADMIN -> BottomTab(Routes.HOME, "Admin", Icons.Rounded.AdminPanelSettings)
    }
    val roleBottomTabs = listOf(roleHomeTab) + bottomTabs.drop(1)
    val showBottomBar = currentRoute in roleBottomTabs.map { it.route }
    val showFab = (currentRoute == Routes.HOME && activeRole == UserRole.USER) || currentRoute == Routes.DROPS

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun showMessage(message: String) {
        scope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (showFab) {
                ExtendedFloatingActionButton(
                    onClick = {
                        viewModel.clearPrefill()
                        navController.navigate(Routes.CREATE)
                    },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("New Drop") },
                    shape = RoundedCornerShape(16.dp),
                    containerColor = SunsetOrange,
                    contentColor = Color.White
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                androidx.compose.foundation.layout.Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        roleBottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (showBottomBar) innerPadding.calculateBottomPadding() else 0.dp)
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME
            ) {
                composable(Routes.HOME) {
                    when (activeRole) {
                        UserRole.USER -> HomeScreen(
                            uiState = uiState,
                            onCreateDrop = {
                                viewModel.clearPrefill()
                                navController.navigate(Routes.CREATE)
                            },
                            onOpenDropDetail = { id -> navController.navigate(Routes.detail(id)) },
                            onOpenDropsTab = { navigateToTab(Routes.DROPS) },
                            onOpenHubsTab = { navigateToTab(Routes.HUBS) },
                            onOpenReliefRequest = { navController.navigate(Routes.RELIEF) },
                            onOpenReliefManagement = { navController.navigate(Routes.RELIEF_MANAGE) },
                            onOpenSafetyGuides = { navController.navigate(Routes.SAFETY_GUIDES) },
                            onTrackLookup = { code ->
                                val found = viewModel.findByTrackingCode(code)
                                if (found != null) {
                                    navController.navigate(Routes.detail(found.id))
                                } else {
                                    showMessage("No parcel found matching \"$code\"")
                                }
                            },
                            modifier = Modifier.padding(top = innerPadding.calculateTopPadding())
                        )
                        UserRole.VOLUNTEER -> VolunteerScreen(
                            uiState = uiState,
                            onClaimDrop = { id ->
                                viewModel.claimDrop(id)
                                showMessage("Pickup claimed! Added to My Tasks")
                            },
                            onReleaseDrop = { id ->
                                viewModel.releaseDrop(id)
                                showMessage("Pickup released back to pool")
                            },
                            onAdvanceStatus = { id ->
                                val updated = viewModel.advanceDropStatus(id)
                                if (updated != null) {
                                    showMessage("Updated to ${updated.status.label}")
                                }
                            },
                            onOpenReliefManagement = { navController.navigate(Routes.RELIEF_MANAGE) },
                            onOpenReliefResources = { navController.navigate(Routes.RELIEF_RESOURCES) },
                            onOpenRoutePlanner = { navController.navigate(Routes.ROUTE_PLANNER) },
                            onOpenDropDetail = { id -> navController.navigate(Routes.detail(id)) },
                            modifier = Modifier.padding(top = innerPadding.calculateTopPadding())
                        )
                        UserRole.ADMIN -> AdminScreen(
                            uiState = uiState,
                            onAssignVolunteer = { id, volunteer ->
                                viewModel.assignVolunteer(id, volunteer)
                                showMessage(
                                    if (volunteer != null) "Assigned to $volunteer"
                                    else "Volunteer unassigned"
                                )
                            },
                            onAdvanceStatus = { id ->
                                val updated = viewModel.advanceDropStatus(id)
                                if (updated != null) {
                                    showMessage("Updated to ${updated.status.label}")
                                }
                            },
                            onToggleHubOpen = { hubId ->
                                viewModel.toggleHubOpen(hubId)
                                showMessage("Hub availability updated")
                            },
                            onAdjustHubLockers = viewModel::adjustHubLockers,
                            onAdvanceReliefStatus = { id ->
                                val updated = viewModel.advanceReliefStatus(id)
                                if (updated != null) {
                                    showMessage("Relief ${updated.requestCode} → ${updated.status.label}")
                                }
                            },
                            onOpenReliefManagement = { navController.navigate(Routes.RELIEF_MANAGE) },
                            onOpenReliefResources = { navController.navigate(Routes.RELIEF_RESOURCES) },
                            onOpenVolunteerManagement = { navController.navigate(Routes.VOLUNTEER_MANAGE) },
                            onOpenAllocations = { navController.navigate(Routes.ALLOCATIONS) },
                            onOpenReports = { navController.navigate(Routes.REPORTS) },
                            onSyncCloud = {
                                viewModel.syncAllToCloud { res ->
                                    res.onSuccess {
                                        showMessage("All 9 Dropora collections synced to Firebase!")
                                    }.onFailure { err ->
                                        showMessage(err.localizedMessage ?: "Firebase not configured yet")
                                    }
                                }
                            },
                            onOpenDropDetail = { id -> navController.navigate(Routes.detail(id)) },
                            modifier = Modifier.padding(top = innerPadding.calculateTopPadding())
                        )
                    }
                }

                composable(Routes.DROPS) {
                    DropsScreen(
                        uiState = uiState,
                        onSearchChange = viewModel::updateSearchQuery,
                        onFilterSelect = viewModel::selectFilter,
                        onSortSelect = viewModel::selectSort,
                        onOpenDropDetail = { id -> navController.navigate(Routes.detail(id)) },
                        onCreateDrop = {
                            viewModel.clearPrefill()
                            navController.navigate(Routes.CREATE)
                        },
                        modifier = Modifier.padding(top = innerPadding.calculateTopPadding())
                    )
                }

                composable(Routes.HUBS) {
                    HubsScreen(
                        uiState = uiState,
                        onUseAsPickup = { hub ->
                            viewModel.setPrefill(pickupAddress = hub.address)
                            navController.navigate(Routes.CREATE)
                        },
                        onUseAsDrop = { hub ->
                            viewModel.setPrefill(dropAddress = hub.address)
                            navController.navigate(Routes.CREATE)
                        },
                        onOpenMap = { navController.navigate(Routes.MAP) },
                        onOpenRoutePlanner = { navController.navigate(Routes.ROUTE_PLANNER) },
                        modifier = Modifier.padding(top = innerPadding.calculateTopPadding())
                    )
                }

                composable(Routes.MAP) {
                    DropMapScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onUseAsPickup = { hub ->
                            viewModel.setPrefill(pickupAddress = hub.address)
                            navController.navigate(Routes.CREATE)
                        },
                        onUseAsDrop = { hub ->
                            viewModel.setPrefill(dropAddress = hub.address)
                            navController.navigate(Routes.CREATE)
                        }
                    )
                }

                composable(Routes.ROUTE_PLANNER) {
                    RoutePlannerScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onAddStop = { label, address, lat, lng, type ->
                            viewModel.addRouteStop(label, address, lat, lng, type)
                            showMessage("Added stop: $label")
                        },
                        onRemoveStop = { id ->
                            viewModel.removeRouteStop(id)
                            showMessage("Stop removed from route")
                        },
                        onMoveStop = viewModel::moveRouteStop,
                        onToggleCompleted = viewModel::toggleRouteStopCompleted,
                        onOptimizeRoute = {
                            val savedKm = viewModel.optimizeRouteStops()
                            showMessage(
                                if (savedKm > 0.0) {
                                    "Route optimized! Saved ${String.format(java.util.Locale.US, "%.1f km", savedKm)}"
                                } else {
                                    "Route is already in optimal order!"
                                }
                            )
                        },
                        onOpenRouteSheet = { navController.navigate(Routes.ROUTE_SHEET) }
                    )
                }

                composable(Routes.ROUTE_SHEET) {
                    ReliefRouteSheetScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onToggleStopCompleted = viewModel::toggleRouteStopCompleted,
                        onShowMessage = ::showMessage
                    )
                }

                composable(Routes.PROFILE) {
                    ProfileScreen(
                        uiState = uiState,
                        onSelectTheme = viewModel::updateThemeMode,
                        onSelectRole = { role ->
                            viewModel.setRole(role)
                            showMessage("Switched to ${role.label} role")
                        },
                        onToggleNotifications = viewModel::toggleNotifications,
                        onEditProfile = { navController.navigate(Routes.EDIT_PROFILE) },
                        onResetDemoData = {
                            viewModel.resetSampleData()
                            showMessage("Sample shipments restored")
                        },
                        onOpenWelcome = onOpenWelcome,
                        onOpenReports = { navController.navigate(Routes.REPORTS) },
                        onSyncCloud = {
                            viewModel.syncAllToCloud { res ->
                                res.onSuccess {
                                    showMessage("All 9 Dropora collections synced to Firebase!")
                                }.onFailure { err ->
                                    showMessage(err.localizedMessage ?: "Firebase not configured yet")
                                }
                            }
                        },
                        onSignOut = onSignOut,
                        modifier = Modifier.padding(top = innerPadding.calculateTopPadding())
                    )
                }

                composable(Routes.EDIT_PROFILE) {
                    EditProfileScreen(
                        settings = uiState.settings,
                        onBack = { navController.popBackStack() },
                        onSave = { name, email, phone, address, bio, city, avatarColorIndex ->
                            viewModel.updateProfile(
                                userName = name,
                                userEmail = email,
                                userPhone = phone,
                                defaultPickupAddress = address,
                                bio = bio,
                                city = city,
                                avatarColorIndex = avatarColorIndex
                            )
                            navController.popBackStack()
                            showMessage("Profile updated!")
                        }
                    )
                }

                composable(Routes.RELIEF) {
                    ReliefRequestScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onSubmit = { name, phone, loc, cat, urg, ppl, items, notes ->
                            val created = viewModel.submitReliefRequest(
                                requesterName = name,
                                contactPhone = phone,
                                location = loc,
                                category = cat,
                                urgency = urg,
                                peopleAffected = ppl,
                                itemsNeeded = items,
                                notes = notes
                            )
                            showMessage("Relief request ${created.requestCode} submitted!")
                            created
                        },
                        onOpenSafetyGuides = { navController.navigate(Routes.SAFETY_GUIDES) }
                    )
                }

                composable(Routes.SAFETY_GUIDES) {
                    SafetyGuidesScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onAddPersonalContact = { name, number, rel ->
                            viewModel.addPersonalContact(name, number, rel)
                            showMessage("Saved $name to emergency contacts")
                        },
                        onDeletePersonalContact = { id ->
                            viewModel.deletePersonalContact(id)
                            showMessage("Emergency contact removed")
                        },
                        onShowMessage = ::showMessage
                    )
                }

                composable(Routes.REPORTS) {
                    DeliveryReportsScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onOpenDropDetail = { id -> navController.navigate(Routes.detail(id)) },
                        onShowMessage = ::showMessage,
                        onReportExported = viewModel::recordReportExport
                    )
                }

                composable(Routes.RELIEF_MANAGE) {
                    ReliefManagementScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onCreateNew = { navController.navigate(Routes.RELIEF) },
                        onAdvanceStatus = { id ->
                            val updated = viewModel.advanceReliefStatus(id)
                            if (updated != null) {
                                showMessage("${updated.requestCode} → ${updated.status.label}")
                            }
                        },
                        onAssignVolunteer = { id, volunteer ->
                            viewModel.assignReliefVolunteer(id, volunteer)
                            showMessage(
                                if (volunteer != null) "Assigned to $volunteer"
                                else "Volunteer unassigned"
                            )
                        },
                        onClaimRequest = { id ->
                            viewModel.claimReliefRequest(id)
                            showMessage("Relief request claimed!")
                        },
                        onReleaseRequest = { id ->
                            viewModel.releaseReliefRequest(id)
                            showMessage("Relief request released")
                        },
                        onDeleteRequest = { id ->
                            viewModel.deleteReliefRequest(id)
                            showMessage("Relief request removed")
                        },
                        onOpenAllocations = { navController.navigate(Routes.ALLOCATIONS) }
                    )
                }

                composable(Routes.RELIEF_RESOURCES) {
                    ReliefResourceScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onAdjustQuantity = { id, delta ->
                            viewModel.adjustResourceQuantity(id, delta)
                        },
                        onAddResource = { name, cat, qty, unit, threshold, maxCap, hub ->
                            val created = viewModel.addReliefResource(
                                name = name,
                                category = cat,
                                quantity = qty,
                                unit = unit,
                                reorderThreshold = threshold,
                                maxCapacity = maxCap,
                                hubName = hub
                            )
                            showMessage("Added ${created.name} (${created.sku})")
                            created
                        },
                        onDeleteResource = { id ->
                            viewModel.deleteReliefResource(id)
                            showMessage("Resource removed from inventory")
                        },
                        onOpenAllocations = { navController.navigate(Routes.ALLOCATIONS) }
                    )
                }

                composable(Routes.VOLUNTEER_MANAGE) {
                    VolunteerManagementScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onAddVolunteer = { name, phone, email, zone, vehicle ->
                            val created = viewModel.addVolunteer(name, phone, email, zone, vehicle)
                            showMessage("Added ${created.name} to volunteer roster")
                            created
                        },
                        onUpdateStatus = { id, status ->
                            viewModel.updateVolunteerStatus(id, status)
                            showMessage("Updated volunteer status to ${status.label}")
                        },
                        onToggleVerified = { id ->
                            viewModel.toggleVolunteerVerified(id)
                            showMessage("Volunteer verification updated")
                        },
                        onDeleteVolunteer = { id ->
                            viewModel.deleteVolunteer(id)
                            showMessage("Volunteer removed from roster")
                        }
                    )
                }

                composable(Routes.ALLOCATIONS) {
                    MaterialAllocationScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onAllocate = { reqId, resId, qty, vol ->
                            val result = viewModel.allocateMaterial(reqId, resId, qty, vol)
                            result.onSuccess { alc ->
                                showMessage("Allocated ${alc.quantity} ${alc.unit} (${alc.allocationCode})")
                            }
                            result
                        },
                        onAdvanceStatus = { id ->
                            val updated = viewModel.advanceAllocationStatus(id)
                            if (updated != null) {
                                showMessage("${updated.allocationCode} → ${updated.status.label}")
                            }
                        },
                        onDeleteAllocation = { id ->
                            val refunded = viewModel.deleteAllocation(id)
                            showMessage(
                                if (refunded) "Allocation removed & stock restored"
                                else "Allocation removed"
                            )
                        },
                        onOpenRouteSheet = { navController.navigate(Routes.ROUTE_SHEET) }
                    )
                }

                composable(Routes.CREATE) {
                    CreateDropScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onConfirmDrop = { title, sender, recipient, phone, pickup, drop, size, weight, speed, fragile, insured, notes ->
                            val created = viewModel.createDrop(
                                title = title,
                                senderName = sender,
                                recipientName = recipient,
                                recipientPhone = phone,
                                pickupAddress = pickup,
                                dropAddress = drop,
                                size = size,
                                weightKg = weight,
                                speed = speed,
                                isFragile = fragile,
                                isInsured = insured,
                                notes = notes
                            )
                            navController.popBackStack()
                            navController.navigate(Routes.detail(created.id))
                            showMessage("Drop ${created.trackingCode} scheduled!")
                            created
                        }
                    )
                }

                composable(
                    route = Routes.DETAIL,
                    arguments = listOf(navArgument("dropId") { type = NavType.StringType })
                ) { entry ->
                    val dropId = entry.arguments?.getString("dropId").orEmpty()
                    val drop = uiState.drops.firstOrNull { it.id == dropId }
                    DropDetailScreen(
                        drop = drop,
                        onBack = { navController.popBackStack() },
                        onAdvanceStatus = { id ->
                            val updated = viewModel.advanceDropStatus(id)
                            if (updated != null) {
                                showMessage("Updated to ${updated.status.label}")
                            }
                        },
                        onCancelDrop = { id ->
                            if (viewModel.cancelDrop(id)) {
                                showMessage("Drop cancelled")
                            }
                        },
                        onDeleteDrop = { id ->
                            viewModel.deleteDrop(id)
                            navController.popBackStack()
                            showMessage("Drop deleted")
                        },
                        onCopiedTrackingCode = { code ->
                            showMessage("Copied $code")
                        },
                        onOpenLiveTracking = { id ->
                            navController.navigate(Routes.liveTrack(id))
                        }
                    )
                }

                composable(
                    route = Routes.LIVE_TRACK,
                    arguments = listOf(navArgument("dropId") { type = NavType.StringType })
                ) { entry ->
                    val dropId = entry.arguments?.getString("dropId").orEmpty()
                    val drop = uiState.drops.firstOrNull { it.id == dropId }
                    LiveTrackingScreen(
                        uiState = uiState,
                        drop = drop,
                        onBack = { navController.popBackStack() },
                        onAdvanceStatus = { id ->
                            val updated = viewModel.advanceDropStatus(id)
                            if (updated != null) {
                                showMessage("${updated.trackingCode} → ${updated.status.label}")
                            }
                        }
                    )
                }
            }
        }
    }
}
