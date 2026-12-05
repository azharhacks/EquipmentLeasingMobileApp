package com.example.equipmentleasing.users.renter

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.example.equipmentleasing.common.api.*
import com.example.equipmentleasing.common.components.*
import com.example.equipmentleasing.common.ml.EquipmentDefectClassifier
import com.example.equipmentleasing.common.ml.EquipmentDefectPrediction
import com.example.equipmentleasing.common.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

private val previewEquipment = listOf(
    EquipmentDto("EX-001", "CAT 320 Excavator", "Excavators", 18_000, "Nairobi", true),
    EquipmentDto("EX-002", "JCB 3CX Backhoe", "Loaders", 12_500, "Kiambu", true),
    EquipmentDto("GEN-003", "Generator 100KVA", "Generators", 8_000, "Nairobi", true),
    EquipmentDto("TRK-004", "Tipper Truck", "Trucks", 15_000, "Nairobi", false)
)

@Composable
fun RenterHome(tab: Int) {
    val api = remember { ApiProvider.equipmentApi }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var equipment by remember { mutableStateOf<List<EquipmentDto>>(emptyList()) }
    var rentals by remember { mutableStateOf<List<RentalRequestDto>>(emptyList()) }
    var selected by remember { mutableStateOf<EquipmentDto?>(null) }
    var rentalToReturn by remember { mutableStateOf<RentalRequestDto?>(null) }
    var returnPhotoBase64 by remember { mutableStateOf<String?>(null) }
    var returnPhotoError by remember { mutableStateOf<String?>(null) }
    var returnPrediction by remember { mutableStateOf<EquipmentDefectPrediction?>(null) }
    var returnPredictionError by remember { mutableStateOf<String?>(null) }
    var analyzingReturnPhoto by remember { mutableStateOf(false) }
    var cameraPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var showRequestForm by remember { mutableStateOf(false) }
    var showAllListings by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    fun analyzeReturnPhoto(photoBase64: String) {
        returnPrediction = null
        returnPredictionError = null
        analyzingReturnPhoto = true
        scope.launch {
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    val bytes = Base64.decode(photoBase64, Base64.NO_WRAP)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        ?: error("Could not prepare the return photo")
                }
                returnPrediction = try {
                    EquipmentDefectClassifier.classify(context, bitmap)
                } finally {
                    bitmap.recycle()
                }
            } catch (failure: Exception) {
                val detail = failure.message?.takeIf(String::isNotBlank)?.take(180)
                returnPredictionError = buildString {
                    append("Photo analysis is unavailable")
                    if (detail != null) append(": $detail")
                    append(". You can still submit your photo and condition note.")
                }
            } finally {
                analyzingReturnPhoto = false
            }
        }
    }

    val returnPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) runCatching { encodeImageFromUri(context, uri) }
            .onSuccess { returnPhotoBase64 = it; returnPhotoError = null; analyzeReturnPhoto(it) }
            .onFailure { failure ->
                val detail = failure.message?.takeIf(String::isNotBlank)?.let { " $it" }.orEmpty()
                returnPhotoError = "Could not read that picture.$detail Choose a different image."
            }
    }
    val returnCamera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { captured: Boolean ->
        val uri = cameraPhotoUri
        if (captured && uri != null) runCatching { encodeImageFromUri(context, uri) }
            .onSuccess { returnPhotoBase64 = it; returnPhotoError = null; analyzeReturnPhoto(it) }
            .onFailure { returnPhotoError = "Could not process the camera picture. Please try again." }
        uri?.let { runCatching { context.contentResolver.delete(it, null, null) } }
        cameraPhotoUri = null
    }

    suspend fun refreshEquipment() {
        loading = true
        runCatching { api.listEquipment() }.onSuccess { equipment = it; message = null }
            .onFailure { failure ->
                if (equipment.isEmpty()) equipment = previewEquipment
                val reason = failure.message?.substringBefore('\n')?.take(100) ?: failure::class.simpleName ?: "connection failed"
                message = "Showing preview equipment — live listings failed at $API_BASE_URL: $reason"
            }
        loading = false
    }
    fun loadEquipment() = scope.launch { refreshEquipment() }
    suspend fun refreshRentals() {
        runCatching { api.myRentals("RENTER", "renter-1") }
            .onSuccess { rentals = it }
            .onFailure { message = "Can't load rentals. Check that the backend is running." }
    }
    LaunchedEffect(Unit) {
        while (true) {
            refreshEquipment()
            delay(15_000)
        }
    }
    LaunchedEffect(tab) {
        if (tab == 2) {
            while (true) {
                refreshRentals()
                delay(5_000)
            }
        }
    }

    val pageTitle = if (tab == 0 && showAllListings) "All equipment" else listOf("Good morning, Daniel 👋", "Saved equipment", "My rentals", "Messages", "Your profile")[tab.coerceIn(0, 4)]
    Column(Modifier.padding(horizontal = 18.dp)) {
        if (selected != null) {
            EquipmentDetailContent(selected!!, onBack = { selected = null }, onRequest = { showRequestForm = true })
        } else if (tab == 0 && showAllListings) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { showAllListings = false }) { Text("Back to home", color = Forest) }
            }
            if (equipment.isEmpty()) Text("No equipment listings are available yet.", color = Muted)
            equipment.forEach { item -> EquipmentListRow(item) { selected = item } }
        } else {
            Text(pageTitle, fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Ink)
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 10.dp), color = Orange)
            message?.let { Row(verticalAlignment = Alignment.CenterVertically) { Text(it, Modifier.weight(1f), color = Orange, fontSize = 12.sp); TextButton(onClick = { loadEquipment() }) { Text("Retry") } } }
            when (tab) {
                0 -> HomeContent(equipment, onSelect = { selected = it }, onSeeAll = { showAllListings = true })
                1 -> Column { Spacer(Modifier.height(16.dp)); equipment.take(2).forEach { EquipmentListRow(it) { selected = it } } }
                2 -> RentalsContent(rentals, onReturn = { rentalToReturn = it })
                3 -> EmptyState("Your rental conversations will appear here.")
                else -> ProfileContent()
            }
        }
        Spacer(Modifier.height(20.dp))
    }

    selected?.takeIf { showRequestForm }?.let { item ->
        var startDate by remember(item.id) { mutableStateOf(defaultRentalDate(1)) }
        var endDate by remember(item.id) { mutableStateOf(defaultRentalDate(6)) }
        var location by remember(item.id) { mutableStateOf("Nairobi") }
        var phone by remember(item.id) { mutableStateOf("+254 700 000 000") }
        var submitting by remember(item.id) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!submitting) showRequestForm = false },
            title = { Text("Rental Request") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("KES ${item.dailyRateKes} per day · ${item.location}", color = Forest)
                    OutlinedTextField(startDate, { startDate = it }, label = { Text("Start date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(endDate, { endDate = it }, label = { Text("Return date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(location, { location = it }, label = { Text("Project location") }, singleLine = true)
                    OutlinedTextField(phone, { phone = it }, label = { Text("Phone number") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(enabled = !submitting && item.available, onClick = {
                    submitting = true
                    scope.launch {
                        runCatching { api.createRentalRequest(CreateRentalRequestDto(item.id, startDate, endDate, 1, location, phone), "RENTER", "renter-1") }
                            .onSuccess { request ->
                                message = "Request ${request.id} submitted"
                                showRequestForm = false
                                selected = null
                                refreshRentals()
                            }
                            .onFailure { message = it.message ?: "Request could not be submitted" }
                        submitting = false
                    }
                }) { Text(if (submitting) "Submitting…" else "Request to rent", color = Forest) }
            },
            dismissButton = { TextButton(onClick = { showRequestForm = false }, enabled = !submitting) { Text("Cancel") } }
        )
    }

    rentalToReturn?.let { rental ->
        var condition by remember(rental.id) { mutableStateOf("") }
        var submitting by remember(rental.id) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!submitting) { rentalToReturn = null; returnPhotoBase64 = null; returnPhotoError = null; returnPrediction = null; returnPredictionError = null } },
            title = { Text("Return ${rental.equipmentName}") },
            text = {
                Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Describe the equipment’s condition as you return it. The manager will review your note before confirming the return.", color = Muted, fontSize = 13.sp)
                    if (returnPhotoBase64 != null) {
                        EquipmentThumbnail("Return photo", "Inspection", Modifier.fillMaxWidth().height(150.dp), imageBase64 = returnPhotoBase64)
                    }
                    when {
                        analyzingReturnPhoto -> Text("Checking the photo on this device…", color = Forest, fontSize = 12.sp)
                        returnPrediction != null -> {
                            val prediction = returnPrediction!!
                            Text("${prediction.toReturnSummary()}", color = Forest, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("This model recognizes steel surface patterns. It does not assess overall machinery condition; the manager will inspect the return. Keep your condition note as your own report.", color = Muted, fontSize = 11.sp)
                        }
                        returnPredictionError != null -> Text(returnPredictionError!!, color = Muted, fontSize = 12.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            runCatching { createReturnPhotoUri(context) }
                                .onSuccess { uri -> cameraPhotoUri = uri; returnCamera.launch(uri) }
                                .onFailure { returnPhotoError = "Could not open the camera. Please upload a picture instead." }
                        }, modifier = Modifier.weight(1f)) { Text("Take a picture") }
                        OutlinedButton(onClick = { returnPhotoPicker.launch("image/*") }, modifier = Modifier.weight(1f)) { Text(if (returnPhotoBase64 == null) "Upload a picture" else "Change picture") }
                    }
                    if (returnPhotoBase64 == null) Text("Add a photo of the equipment to submit your return.", color = Muted, fontSize = 12.sp)
                    returnPhotoError?.let { Text(it, color = Orange, fontSize = 12.sp) }
                    OutlinedTextField(
                        value = condition,
                        onValueChange = { condition = it.take(1000) },
                        label = { Text("Condition at return") },
                        placeholder = { Text("For example: Good condition; all parts present") },
                        minLines = 3,
                        supportingText = { Text("${condition.length}/1000") }
                    )
                }
            },
            confirmButton = {
                TextButton(enabled = !submitting && !analyzingReturnPhoto && condition.isNotBlank() && returnPhotoBase64 != null, onClick = {
                    submitting = true
                    scope.launch {
                        runCatching { api.submitRentalReturn(rental.id, condition.trim(), returnPhotoBase64, returnPrediction?.toReturnSummary(), "RENTER", "renter-1") }
                            .onSuccess {
                                message = "Return photo and condition submitted. The manager will review them."
                                rentalToReturn = null
                                returnPhotoBase64 = null
                                returnPrediction = null
                                returnPredictionError = null
                                refreshRentals()
                            }
                            .onFailure { message = it.message ?: "Return could not be submitted" }
                        submitting = false
                    }
                }) { Text(if (submitting) "Submitting…" else "Submit return", color = Forest) }
            },
            dismissButton = { TextButton(enabled = !submitting, onClick = { rentalToReturn = null; returnPhotoBase64 = null; returnPhotoError = null; returnPrediction = null; returnPredictionError = null }) { Text("Cancel") } }
        )
    }
}

private fun EquipmentDefectPrediction.toReturnSummary(): String =
    if (!recognized) {
        "No recognized defect."
    } else {
        "Photo analysis suggestion: ${label.replace('_', ' ')} (${(rawTopScore * 100).roundToInt()}% raw model score)"
    }

private fun encodeImageFromUri(context: Context, uri: Uri): String {
    val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val sample = minOf(1f, 1600f / info.size.width, 1600f / info.size.height)
            if (sample < 1f) {
                decoder.setTargetSize(
                    (info.size.width * sample).toInt().coerceAtLeast(1),
                    (info.size.height * sample).toInt().coerceAtLeast(1)
                )
            }
        }
    } else {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            ?: error("Could not open selected picture")
        var sample = 1
        while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample.coerceAtLeast(1) }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: error("Selected picture could not be decoded")
    }
    return try {
        encodeImage(bitmap)
    } finally {
        bitmap.recycle()
    }
}

private fun createReturnPhotoUri(context: Context): Uri {
    val directory = java.io.File(context.cacheDir, "return-photos").apply { mkdirs() }
    val imageFile = java.io.File.createTempFile("return-", ".jpg", directory)
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", imageFile)
}

private fun encodeImage(source: Bitmap): String {
    val scale = minOf(1f, 800f / source.width, 600f / source.height)
    val resized = if (scale < 1f) Bitmap.createScaledBitmap(source, (source.width * scale).toInt().coerceAtLeast(1), (source.height * scale).toInt().coerceAtLeast(1), true) else source
    return java.io.ByteArrayOutputStream().use { output ->
        check(resized.compress(Bitmap.CompressFormat.JPEG, 72, output)) { "Picture compression failed" }
        Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
    }.also { if (resized !== source) resized.recycle() }
}

private fun defaultRentalDate(daysFromToday: Int): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(
    Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, daysFromToday) }.time
)

@Composable private fun HomeContent(equipment: List<EquipmentDto>, onSelect: (EquipmentDto) -> Unit, onSeeAll: () -> Unit) {
    Spacer(Modifier.height(16.dp))
    OutlinedTextField(value = "", onValueChange = {}, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Search equipment, e.g. excavator…") }, leadingIcon = { Text("⌕") }, shape = RoundedCornerShape(15.dp), singleLine = true)
    Spacer(Modifier.height(12.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(listOf("Near me", "Category", "Excavators", "Trucks", "Generators")) { label -> AssistChip(onClick = {}, label = { Text(label) }, shape = RoundedCornerShape(20.dp)) } }
    Spacer(Modifier.height(22.dp))
    Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(22.dp))) {
        Image(painterResource(com.example.equipmentleasing.R.drawable.equipment_excavator), "Excavator at a construction site", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(ForestDark.copy(alpha = .95f), ForestDark.copy(alpha = .54f), Color.Transparent))))
        Column(Modifier.align(Alignment.CenterStart).padding(18.dp)) { Text("BUILD WITH CONFIDENCE", color = Color(0xFFFFB477), fontSize = 10.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(6.dp)); Text("The right machine\nfor every job.", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(8.dp)); Text("Trusted equipment near you", color = Color.White.copy(alpha = .9f), fontSize = 11.sp) }
    }
    Spacer(Modifier.height(22.dp)); SectionTitle("Popular in Kenya", "See all", onSeeAll)
    if (equipment.isEmpty()) Text("No equipment available yet.", color = Muted)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(equipment) { item -> EquipmentCard(item.name, item.category, "KES ${item.dailyRateKes}/day", if (item.available) "Available" else "Unavailable", imageBase64 = item.imageBase64) { if (item.available) onSelect(item) } }
    }
}

@Composable private fun RentalsContent(rentals: List<RentalRequestDto>, onReturn: (RentalRequestDto) -> Unit) {
    Spacer(Modifier.height(12.dp)); SectionTitle("Your requests")
    if (rentals.isEmpty()) Text("No rental requests yet.", color = Muted)
    rentals.forEach { request ->
        Card(Modifier.fillMaxWidth().padding(vertical = 6.dp), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = CardSurface)) {
            Column(Modifier.padding(14.dp)) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) { Text(request.equipmentName, fontWeight = FontWeight.Bold); StatusPill(request.status.lowercase().replaceFirstChar { it.uppercase() }) }
                Text("${request.startDate} – ${request.endDate}", color = Muted, fontSize = 12.sp)
                Text("${request.location} · Qty ${request.quantity}", color = Muted, fontSize = 12.sp)
                if (request.status == "ACTIVE") {
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { onReturn(request) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Forest)) { Text("Return equipment") }
                } else if (request.status == "RETURN_REQUESTED") {
                    Text("Return condition: ${request.returnCondition.orEmpty()}", Modifier.padding(top = 8.dp), color = Muted, fontSize = 12.sp)
                    request.returnPrediction?.let { Text("Photo analysis suggestion: $it", Modifier.padding(top = 4.dp), color = Forest, fontSize = 12.sp) }
                    Text("Waiting for manager to confirm the return", Modifier.padding(top = 4.dp), color = Forest, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable private fun EquipmentListRow(item: EquipmentDto, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp), colors = CardDefaults.cardColors(containerColor = CardSurface)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { EquipmentThumbnail(item.name, item.category, Modifier.size(width = 76.dp, height = 58.dp), imageBase64 = item.imageBase64); Column(Modifier.weight(1f).padding(start = 12.dp)) { Text(item.name, fontWeight = FontWeight.Bold); Text("KES ${item.dailyRateKes}/day · ${item.location}", color = Muted, fontSize = 12.sp); if (item.description.isNotBlank()) Text(item.description, color = Muted, fontSize = 11.sp, maxLines = 2) }; StatusPill(if (item.available) "Available" else "Unavailable") }
    }
}

@Composable private fun EquipmentDetailContent(item: EquipmentDto, onBack: () -> Unit, onRequest: () -> Unit) {
    var section by remember(item.id) { mutableStateOf("Details") }
    Column {
        Box(Modifier.fillMaxWidth().height(205.dp).clip(RoundedCornerShape(22.dp))) {
            EquipmentThumbnail(item.name, item.category, Modifier.fillMaxSize(), imageBase64 = item.imageBase64)
            Surface(Modifier.align(Alignment.TopStart).padding(12.dp), shape = RoundedCornerShape(50), color = Color.White.copy(alpha = .93f)) { TextButton(onClick = onBack) { Text("‹  Back", color = Ink) } }
            Surface(Modifier.align(Alignment.TopEnd).padding(12.dp), shape = RoundedCornerShape(50), color = Color.White.copy(alpha = .93f)) { Text("♡", Modifier.padding(horizontal = 12.dp, vertical = 6.dp), color = Orange) }
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(item.name, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Ink); Text("${item.category}  ·  ${item.location}", color = Muted, fontSize = 12.sp) }; StatusPill(if (item.available) "Available" else "Unavailable") }
        Spacer(Modifier.height(8.dp)); Row(verticalAlignment = Alignment.CenterVertically) { Text("KES ${item.dailyRateKes}/day", color = Orange, fontWeight = FontWeight.Bold, fontSize = 18.sp); Spacer(Modifier.width(10.dp)); Text("★ 4.8 (24 reviews)", color = Muted, fontSize = 12.sp) }
        Spacer(Modifier.height(12.dp)); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) { listOf("Details", "Specifications", "Owner", "Reviews").forEach { label -> TextButton(onClick = { section = label }) { Text(label, color = if (section == label) Forest else Muted, fontWeight = if (section == label) FontWeight.Bold else FontWeight.Normal, fontSize = 11.sp) } } }
        HorizontalDivider(color = Mint)
        Spacer(Modifier.height(12.dp))
        when (section) {
            "Specifications" -> listOf("Operating weight" to "20,000 kg", "Engine power" to "122 kW", "Bucket capacity" to "1.2 m³", "Fuel type" to "Diesel").forEach { (k,v) -> DetailLine(k,v) }
            "Owner" -> { Text("Equipment owner", fontWeight = FontWeight.Bold, color = Ink); DetailLine("Provider", "Nairobi Plant Hire"); DetailLine("Response time", "Usually within 1 hour") }
            "Reviews" -> { Text("Renter reviews", fontWeight = FontWeight.Bold, color = Ink); Text("“Reliable equipment and a smooth rental.”", Modifier.padding(top = 10.dp), color = Muted, fontSize = 13.sp) }
            else -> { Text("Equipment details", fontWeight = FontWeight.Bold, color = Ink); Text(item.description.ifBlank { "No additional details provided." }, Modifier.padding(top = 8.dp), color = Muted, fontSize = 13.sp); DetailLine("Category", item.category); DetailLine("Location", item.location); DetailLine("Delivery", "Available in ${item.location}") }
        }
        Spacer(Modifier.height(16.dp)); Button(onClick = onRequest, enabled = item.available, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = Forest)) { Text("Request to Rent", fontWeight = FontWeight.Bold) }
    }
}

@Composable private fun DetailLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), horizontalArrangement = Arrangement.SpaceBetween) { Text(label, color = Muted, fontSize = 13.sp); Text(value, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium) }
}

@Composable private fun ProfileContent() {
    Spacer(Modifier.height(16.dp)); listOf("Personal information", "My documents", "Payment methods", "Notifications", "Help and support", "Sign out").forEach { label -> Card(Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = CardSurface)) { Text("›   $label", Modifier.padding(16.dp), color = Ink) } }
}

@Composable private fun EmptyState(message: String) { Spacer(Modifier.height(20.dp)); Text(message, color = Muted) }
