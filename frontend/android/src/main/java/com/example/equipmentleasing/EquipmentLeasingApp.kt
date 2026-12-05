package com.example.equipmentleasing

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.equipmentleasing.common.theme.*
import com.example.equipmentleasing.common.components.RoleEntryScreen
import com.example.equipmentleasing.users.admin.AdminHome
import com.example.equipmentleasing.users.equipmentmanager.ManagerHome
import com.example.equipmentleasing.users.renter.RenterHome

enum class AppRole(val label: String) { RENTER("Renter"), MANAGER("Equipment manager"), ADMIN("System admin") }

@Composable
fun EquipmentLeasingApp() {
    var role by remember { mutableStateOf(AppRole.RENTER) }
    var tab by remember(role) { mutableIntStateOf(0) }
    var signedInPreview by remember { mutableStateOf(false) }
    val rolePalette = when (role) { AppRole.RENTER -> RenterPalette; AppRole.MANAGER -> ManagerPalette; AppRole.ADMIN -> AdminPalette }
    CompositionLocalProvider(LocalRolePalette provides rolePalette) {
        val scheme = if (role == AppRole.MANAGER) darkColorScheme(primary = rolePalette.primary, secondary = rolePalette.accent, background = rolePalette.background, surface = rolePalette.card, onPrimary = Color.White, onBackground = rolePalette.text, onSurface = rolePalette.text) else lightColorScheme(primary = rolePalette.primary, secondary = rolePalette.accent, background = rolePalette.background, surface = rolePalette.card, onPrimary = Color.White, onBackground = rolePalette.text, onSurface = rolePalette.text)
        MaterialTheme(colorScheme = scheme) {
            if (!signedInPreview) {
                Column(Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState())) {
                    RoleSwitcher(role, onSelect = { role = it; tab = 0; signedInPreview = false })
                    RoleEntryScreen(role) { signedInPreview = true }
                }
            } else {
                Scaffold(containerColor = Canvas, bottomBar = {
                    val darkNavigation = role != AppRole.ADMIN
                    NavigationBar(containerColor = ForestDark, contentColor = if (darkNavigation) Color.White else Ink) {
                        val labels = when (role) {
                            AppRole.RENTER -> listOf("Home", "Saved", "Bookings", "Inbox", "Profile")
                            AppRole.MANAGER -> listOf("Dashboard", "Equipment", "Requests", "Returns", "More")
                            AppRole.ADMIN -> listOf("Dashboard", "Users", "Reports", "Settings")
                        }
                        labels.forEachIndexed { index, label -> NavigationBarItem(selected = tab == index, onClick = { tab = index }, icon = { Text(listOf("⌂", "♡", "▣", "✉", "●")[index % 5]) }, label = { Text(label, maxLines = 1) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Orange, selectedTextColor = if (darkNavigation) Color.White else Ink, unselectedIconColor = if (darkNavigation) Color.LightGray else Muted, unselectedTextColor = if (darkNavigation) Color.LightGray else Muted, indicatorColor = if (darkNavigation) Forest.copy(alpha = .3f) else Mint)) }
                    }
                }) { padding ->
                    Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())) {
                        RoleSwitcher(role = role, onSelect = { role = it; tab = 0; signedInPreview = false })
                        when (role) {
                            AppRole.RENTER -> RenterHome(tab)
                            AppRole.MANAGER -> ManagerHome(tab)
                            AppRole.ADMIN -> AdminHome(tab)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleSwitcher(role: AppRole, onSelect: (AppRole) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp), horizontalArrangement = Arrangement.End) {
        Box {
            TextButton(onClick = { expanded = true }) { Text("${role.label}  ▾", color = Forest) }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                AppRole.entries.forEach { item -> DropdownMenuItem(text = { Text(item.label) }, onClick = { onSelect(item); expanded = false }) }
            }
        }
    }
}
