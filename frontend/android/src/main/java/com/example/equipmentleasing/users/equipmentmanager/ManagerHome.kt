package com.example.equipmentleasing.users.equipmentmanager

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.example.equipmentleasing.common.api.*
import com.example.equipmentleasing.common.components.*
import com.example.equipmentleasing.common.theme.*
import kotlinx.coroutines.launch

private val previewInventory = listOf(
    EquipmentDto("EX-001", "CAT 320 Excavator", "Excavators", 18_000, "Nairobi", true),
    EquipmentDto("EX-002", "JCB 3CX Backhoe", "Loaders", 12_500, "Kiambu", true),
    EquipmentDto("GEN-003", "Generator 100KVA", "Generators", 8_000, "Nairobi", true),
    EquipmentDto("TRK-004", "Tipper Truck", "Trucks", 15_000, "Nairobi", false)
)

@Composable
fun ManagerHome(tab: Int) {
    val api = remember { ApiProvider.equipmentApi }
    val scope = rememberCoroutineScope()
    var requests by remember { mutableStateOf<List<RentalRequestDto>>(emptyList()) }
    var inventory by remember { mutableStateOf<List<EquipmentDto>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var showAddEquipment by remember { mutableStateOf(false) }
    val refreshRequests: suspend () -> Unit = {
        runCatching { api.managerRequests("MANAGER") }.onSuccess { requests = it; error = null }.onFailure { error = "Can't load manager data. Is the backend running?" }
    }
    LaunchedEffect(tab) {
        if (tab == 0 || tab == 2 || tab == 3) {
            while (true) {
                refreshRequests()
                kotlinx.coroutines.delay(5_000)
            }
        }
    }
    LaunchedEffect(tab) {
        if (tab == 0 || tab == 1) {
            runCatching { api.listEquipment() }
                .onSuccess { inventory = it; if (error?.startsWith("API unavailable") == true) error = null }
                .onFailure { inventory = previewInventory; error = "API unavailable — showing preview inventory. Start the backend for live data." }
        }
    }
    fun updateRequest(id: String, status: String) {
        scope.launch {
            runCatching { api.updateRentalStatus(id, status, "MANAGER") }
                .onSuccess { updated ->
                    requests = requests.map { if (it.id == id) updated else it }
                    error = null
                    refreshRequests()
                }
                .onFailure { error = it.message ?: "Request could not be updated" }
            runCatching { api.listEquipment() }.onSuccess { inventory = it }
        }
    }
    fun createEquipment(request: CreateEquipmentRequestDto) {
        scope.launch {
            runCatching { api.createEquipment(request, "MANAGER") }
                .onSuccess { created ->
                    inventory = runCatching { api.listEquipment() }.getOrElse { inventory + created }
                    error = null
                    showAddEquipment = false
                }
                .onFailure { error = it.message ?: "Equipment could not be saved" }
        }
    }

    val titles = listOf("Keep equipment moving", "Equipment inventory", "Rental requests", "Return reports", "Manager reports")
    Column(Modifier.padding(horizontal = 18.dp)) {
        Text(titles[tab.coerceIn(0, 4)], fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Ink)
        error?.let { Text(it, Modifier.padding(top = 8.dp), color = Orange, fontSize = 12.sp) }
        Spacer(Modifier.height(16.dp))
        when (tab) {
            0 -> Dashboard(requests, inventory, ::updateRequest)
            1 -> Inventory(inventory, onAdd = { showAddEquipment = true })
            2 -> Requests(requests, ::updateRequest)
            3 -> Returns(requests.filter { it.status == "RETURN_REQUESTED" }, ::updateRequest)
            else -> Reports()
        }
        Spacer(Modifier.height(20.dp))
    }
    if (showAddEquipment) AddEquipmentDialog(onDismiss = { showAddEquipment = false }, onSave = ::createEquipment)
}

@Composable private fun Dashboard(requests: List<RentalRequestDto>, equipment: List<EquipmentDto>, onUpdate: (String, String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { MetricCard(equipment.size.toString(), "Total equipment", Modifier.weight(1f)); MetricCard(requests.count { it.status == "ACTIVE" }.toString(), "On rent", Modifier.weight(1f)) }
    Spacer(Modifier.height(10.dp)); Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { MetricCard(equipment.count { it.available }.toString(), "Available", Modifier.weight(1f)); MetricCard(requests.count { it.status == "PENDING" }.toString(), "Pending requests", Modifier.weight(1f)) }
    Spacer(Modifier.height(22.dp)); SectionTitle("Recent requests", "View all")
    requests.filter { it.status == "PENDING" || it.status == "APPROVED" }.take(3).forEach { RequestCard(it, onUpdate) }
    if (requests.isEmpty()) Text("No rental requests yet.", color = Muted)
}

@Composable private fun Inventory(equipment: List<EquipmentDto>, onAdd: () -> Unit) {
    OutlinedTextField(value = "", onValueChange = {}, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Search equipment…") }, shape = RoundedCornerShape(14.dp), singleLine = true)
    Spacer(Modifier.height(8.dp)); Button(onClick = onAdd, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Orange)) { Text("+  Add Equipment") }
    Spacer(Modifier.height(10.dp))
    equipment.forEach { item -> Card(Modifier.fillMaxWidth().padding(vertical = 5.dp), colors = CardDefaults.cardColors(containerColor = CardSurface)) { Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { EquipmentThumbnail(item.name, item.category, Modifier.size(width = 76.dp, height = 58.dp), imageBase64 = item.imageBase64); Column(Modifier.weight(1f).padding(start = 12.dp)) { Text("${item.name} · ${item.id}", fontWeight = FontWeight.Bold); Text("${item.location} · KES ${item.dailyRateKes}/day", color = Muted, fontSize = 12.sp); if (item.description.isNotBlank()) Text(item.description, color = Muted, fontSize = 11.sp, maxLines = 2) }; StatusPill(if (item.available) "Available" else "Unavailable") } } }
    if (equipment.isEmpty()) Text("No equipment returned by the API.", color = Muted)
}

@Composable private fun AddEquipmentDialog(onDismiss: () -> Unit, onSave: (CreateEquipmentRequestDto) -> Unit) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Excavators") }
    var dailyRate by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var imageBase64 by remember { mutableStateOf<String?>(null) }
    var imageError by remember { mutableStateOf<String?>(null) }
    var validation by remember { mutableStateOf<String?>(null) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val source = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 2 }) }
                    ?: error("Could not read the selected photo")
                val scale = minOf(1f, 800f / source.width, 600f / source.height)
                val resized = if (scale < 1f) Bitmap.createScaledBitmap(source, (source.width * scale).toInt(), (source.height * scale).toInt(), true) else source
                java.io.ByteArrayOutputStream().use { output ->
                    resized.compress(Bitmap.CompressFormat.JPEG, 72, output)
                    Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
                }
            }.onSuccess { imageBase64 = it; imageError = null }
                .onFailure { imageError = "Could not load this photo. Choose a different image." }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Equipment") },
        text = {
            Column(Modifier.heightIn(max = 480.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("New listings will appear in the renter catalog.", color = Muted, fontSize = 12.sp)
                if (imageBase64 != null) EquipmentThumbnail(name.ifBlank { "Equipment photo" }, category, Modifier.fillMaxWidth().height(150.dp), imageBase64 = imageBase64)
                OutlinedButton(onClick = { photoPicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Text(if (imageBase64 == null) "Add equipment photo" else "Change photo") }
                imageError?.let { Text(it, color = Orange, fontSize = 12.sp) }
                OutlinedTextField(name, { name = it }, label = { Text("Equipment name") }, singleLine = true)
                OutlinedTextField(category, { category = it }, label = { Text("Category") }, singleLine = true)
                OutlinedTextField(dailyRate, { dailyRate = it.filter { character -> character.isDigit() } }, label = { Text("Daily rate (KES)") }, singleLine = true)
                OutlinedTextField(location, { location = it }, label = { Text("Location") }, singleLine = true)
                OutlinedTextField(description, { description = it }, label = { Text("Equipment details") }, minLines = 2)
                validation?.let { Text(it, color = Orange, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amount = dailyRate.toLongOrNull()
                if (name.isBlank() || category.isBlank() || location.isBlank() || amount == null || amount <= 0) validation = "Enter a name, category, location, and valid daily rate."
                else onSave(CreateEquipmentRequestDto(name.trim(), category.trim(), amount, location.trim(), description = description.trim(), imageBase64 = imageBase64))
            }) { Text("Save listing", color = Forest) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable private fun Requests(requests: List<RentalRequestDto>, onUpdate: (String, String) -> Unit) {
    requests.filter { it.status == "PENDING" || it.status == "APPROVED" || it.status == "ACTIVE" }.forEach { RequestCard(it, onUpdate) }
    if (requests.isEmpty()) Text("No rental requests to review.", color = Muted)
}

@Composable private fun RequestCard(request: RentalRequestDto, onUpdate: (String, String) -> Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical = 5.dp), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = CardSurface)) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Text("●", color = Orange); Column(Modifier.weight(1f).padding(start = 8.dp)) { Text(request.renterName, fontWeight = FontWeight.Bold); Text(request.equipmentName, fontSize = 12.sp, color = Muted) }; StatusPill(request.status.lowercase().replaceFirstChar { it.uppercase() }, if (request.status == "PENDING") Orange else Forest) }
            Text("${request.startDate} – ${request.endDate} · ${request.location}", Modifier.padding(top = 8.dp), fontSize = 11.sp, color = Muted)
            when (request.status) {
                "PENDING" -> { Spacer(Modifier.height(9.dp)); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedButton(onClick = { onUpdate(request.id, "REJECTED") }, modifier = Modifier.weight(1f)) { Text("Reject") }; Button(onClick = { onUpdate(request.id, "APPROVED") }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Orange)) { Text("Approve") } } }
                "APPROVED" -> { Spacer(Modifier.height(8.dp)); Button(onClick = { onUpdate(request.id, "ACTIVE") }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Orange)) { Text("Mark as rented") } }
            }
        }
    }
}

@Composable private fun Returns(returnRequests: List<RentalRequestDto>, onUpdate: (String, String) -> Unit) {
    SectionTitle("Returns awaiting confirmation")
    if (returnRequests.isEmpty()) Text("No renter returns are waiting for confirmation.", color = Muted)
    returnRequests.forEach { rental ->
        Card(Modifier.fillMaxWidth().padding(vertical = 6.dp), colors = CardDefaults.cardColors(containerColor = CardSurface)) {
            Column(Modifier.padding(14.dp)) {
                Text(rental.equipmentName, fontWeight = FontWeight.Bold)
                Text("Renter: ${rental.renterName}", color = Muted, fontSize = 12.sp)
                Text("${rental.startDate} – ${rental.endDate} · ${rental.location}", color = Muted, fontSize = 12.sp)
                rental.returnPhotoBase64?.let { photo ->
                    Spacer(Modifier.height(10.dp))
                    Text("Return photo", fontWeight = FontWeight.SemiBold, color = Ink, fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    EquipmentThumbnail(rental.equipmentName, "Inspection", Modifier.fillMaxWidth().height(180.dp), imageBase64 = photo)
                }
                Spacer(Modifier.height(8.dp))
                Text("Condition reported by renter", fontWeight = FontWeight.SemiBold, color = Ink, fontSize = 13.sp)
                Text(rental.returnCondition.orEmpty(), color = Muted, fontSize = 13.sp)
                rental.returnPrediction?.let { prediction ->
                    Spacer(Modifier.height(8.dp))
                    Text("On-device photo analysis suggestion", fontWeight = FontWeight.SemiBold, color = Ink, fontSize = 13.sp)
                    Text(prediction, color = Forest, fontSize = 13.sp)
                    Text("This model recognizes steel surface patterns; it does not assess overall machinery condition. Inspect the equipment before confirming.", color = Muted, fontSize = 11.sp)
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = { onUpdate(rental.id, "COMPLETED") }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Orange)) { Text("Confirm Return") }
            }
        }
    }
}

@Composable private fun Reports() { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { MetricCard("KES 4.2M", "This month", Modifier.weight(1f)); MetricCard("92%", "Utilisation", Modifier.weight(1f)) }; Spacer(Modifier.height(18.dp)); Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = CardSurface)) { Column(Modifier.padding(18.dp)) { Text("Rental activity", fontWeight = FontWeight.Bold); Spacer(Modifier.height(16.dp)); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) { listOf(70,45,85,58,95,60,78).forEachIndexed { i, height -> Column(horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.width(20.dp).height(height.dp).background(Orange, RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))); Text(listOf("M","T","W","T","F","S","S")[i], color = Muted, fontSize = 10.sp) } } } } } }
