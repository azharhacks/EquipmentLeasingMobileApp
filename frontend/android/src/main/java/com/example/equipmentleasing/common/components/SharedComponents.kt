package com.example.equipmentleasing.common.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.equipmentleasing.common.theme.*

@Composable
fun SectionTitle(title: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
        if (action != null) TextButton(onClick = onAction) { Text(action, color = Forest) }
    }
}

@Composable
fun EquipmentCard(name: String, category: String, price: String, tag: String, imageBase64: String? = null, onClick: () -> Unit = {}) {
    Card(onClick = onClick, modifier = Modifier.width(205.dp), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = CardSurface)) {
        Column {
            Box(Modifier.fillMaxWidth().height(112.dp).background(Mint), contentAlignment = Alignment.Center) {
                EquipmentThumbnail(name, category, Modifier.fillMaxSize(), imageBase64 = imageBase64)
                Surface(Modifier.align(Alignment.TopEnd).padding(9.dp), shape = RoundedCornerShape(20.dp), color = Color.White) {
                    Text("♥", Modifier.padding(horizontal = 9.dp, vertical = 5.dp), color = Orange, fontSize = 13.sp)
                }
            }
            Column(Modifier.padding(12.dp)) {
                Text(name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Ink)
                Text(category, fontSize = 12.sp, color = Muted)
                Spacer(Modifier.height(9.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(price, color = Forest, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Surface(shape = RoundedCornerShape(20.dp), color = Mint) { Text(tag, Modifier.padding(horizontal = 8.dp, vertical = 4.dp), color = Forest, fontSize = 10.sp) }
                }
            }
        }
    }
}

@Composable
fun EquipmentThumbnail(name: String, category: String, modifier: Modifier = Modifier, contentScale: ContentScale = ContentScale.Crop, imageBase64: String? = null) {
    val uploadedBitmap = androidx.compose.runtime.remember(imageBase64) {
        imageBase64?.let { encoded ->
            runCatching { Base64.decode(encoded, Base64.DEFAULT) }.getOrNull()?.let { bytes ->
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }
        }
    }
    val image = when {
        category.contains("backhoe", true) || category.contains("loader", true) || name.contains("backhoe", true) -> com.example.equipmentleasing.R.drawable.equipment_backhoe
        category.contains("excavator", true) || name.contains("excavator", true) -> com.example.equipmentleasing.R.drawable.equipment_excavator
        else -> null
    }
    if (uploadedBitmap != null) Image(uploadedBitmap, contentDescription = name, modifier = modifier, contentScale = contentScale)
    else if (image != null) Image(painterResource(image), contentDescription = name, modifier = modifier, contentScale = contentScale)
    else Box(modifier.background(Mint), contentAlignment = Alignment.Center) { Text(if (category.contains("generator", true)) "⚙" else "🚚", fontSize = 32.sp) }
}

@Composable
fun MetricCard(value: String, label: String, modifier: Modifier = Modifier) {
    Card(modifier, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = CardSurface)) {
        Column(Modifier.padding(16.dp)) { Text(value, color = Forest, fontWeight = FontWeight.Bold, fontSize = 22.sp); Text(label, color = Muted, fontSize = 12.sp) }
    }
}

@Composable
fun StatusPill(text: String, color: Color = Forest) {
    Surface(shape = RoundedCornerShape(30.dp), color = color.copy(alpha = .10f)) { Text(text, Modifier.padding(horizontal = 10.dp, vertical = 5.dp), color = color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
}
