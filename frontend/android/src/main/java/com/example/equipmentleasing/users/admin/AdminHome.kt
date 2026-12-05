package com.example.equipmentleasing.users.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.equipmentleasing.common.components.*
import com.example.equipmentleasing.common.theme.*
import com.example.equipmentleasing.common.api.*

@Composable
fun AdminHome(tab: Int) {
    val api = remember { ApiProvider.equipmentApi }
    var users by remember { mutableStateOf<List<AdminUserDto>>(emptyList()) }
    var apiError by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(tab) {
        if (tab == 0 || tab == 1) runCatching { api.adminUsers("ADMIN") }
            .onSuccess { users = it; apiError = null }
            .onFailure { apiError = "Can't load administrator data. Is the backend running?" }
    }
    val titles = listOf("A stronger platform for Kenya", "User management", "Platform reports", "System settings")
    Column(Modifier.padding(horizontal = 18.dp)) {
        Text(titles[tab.coerceIn(0, 3)], fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Ink)
        apiError?.let { Text(it, Modifier.padding(top = 8.dp), color = Orange, fontSize = 12.sp) }
        Spacer(Modifier.height(16.dp))
        when (tab) { 0 -> Dashboard(users.size); 1 -> Users(users); 2 -> Reports(); else -> Settings() }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable private fun Dashboard(userCount: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) { MetricCard(if (userCount == 0) "—" else userCount.toString(), "Total users", Modifier.weight(1f)); MetricCard("312", "Total rentals", Modifier.weight(1f)) }
    Spacer(Modifier.height(9.dp)); Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) { MetricCard("KES 4.8M", "Revenue", Modifier.weight(1f)); MetricCard("8", "Flagged reports", Modifier.weight(1f)) }
    Spacer(Modifier.height(20.dp)); SectionTitle("Platform growth", "Last 6 months")
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = CardSurface)) { Column(Modifier.padding(18.dp)) { Text("Users and rentals are growing steadily.", color = Muted); Spacer(Modifier.height(18.dp)); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { (1..6).forEach { i -> Column(Modifier.weight(1f)) { androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().height((35 + i * 15).dp).background(Forest.copy(alpha = .2f), RoundedCornerShape(5.dp))); Text(listOf("Oct", "Nov", "Dec", "Jan", "Feb", "Mar")[i - 1], fontSize = 9.sp, color = Muted) } } } } }
    Spacer(Modifier.height(18.dp)); SectionTitle("Needs attention"); listOf("Flagged return · Generator 100KVA", "New manager account awaiting review").forEach { SimpleRow(it,"Review") }
}

@Composable private fun Users(users: List<AdminUserDto>) { OutlinedTextField(value = "", onValueChange = {}, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Search users…") }, shape = RoundedCornerShape(14.dp), singleLine = true); Spacer(Modifier.height(8.dp)); users.forEach { user -> Card(Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = CardSurface)) { Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) { Column(Modifier.weight(1f)) { Text(user.fullName, fontWeight = FontWeight.Bold); Text(user.role.lowercase().replaceFirstChar { it.uppercase() }, fontSize = 12.sp, color = Muted) }; StatusPill(user.status.lowercase().replaceFirstChar { it.uppercase() }, if (user.status == "ACTIVE") Forest else Orange) } } }; if (users.isEmpty()) Text("No users returned by the API.", color = Muted); Spacer(Modifier.height(10.dp)); Button(onClick = {}, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Orange)) { Text("Create equipment manager") } }

@Composable private fun Reports() { Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) { MetricCard("KES 4.8M", "Revenue", Modifier.weight(1f)); MetricCard("312", "Rentals", Modifier.weight(1f)) }; Spacer(Modifier.height(14.dp)); listOf("Rental activity", "Platform growth", "Equipment utilisation").forEach { SimpleRow(it,"Open report") } }

@Composable private fun Settings() { listOf("Notification settings" to "Configure email and in-app notifications", "System parameters" to "Manage platform configuration", "M-Pesa settings" to "Payment integration status", "Activity log" to "View and export system activity", "Export logs" to "Download activity logs (CSV)").forEach { (title,subtitle) -> Card(Modifier.fillMaxWidth().padding(vertical = 5.dp), colors = CardDefaults.cardColors(containerColor = CardSurface)) { Column(Modifier.padding(15.dp)) { Text(title, fontWeight = FontWeight.Bold); Text(subtitle, fontSize = 12.sp, color = Muted) } } } }

@Composable private fun SimpleRow(title: String, action: String) { Card(Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = CardSurface)) { Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) { Text(title, Modifier.weight(1f), fontSize = 13.sp); Text(action, color = Forest, fontSize = 12.sp) } } }
