package com.example.equipmentleasing.common.components

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.equipmentleasing.AppRole
import com.example.equipmentleasing.common.theme.*

@Composable
fun RoleEntryScreen(role: AppRole, onContinue: () -> Unit) {
    when (role) {
        AppRole.RENTER -> RenterEntry(onContinue)
        AppRole.MANAGER -> ManagerEntry(onContinue)
        AppRole.ADMIN -> AdminEntry(onContinue)
    }
}

@Composable private fun RenterEntry(onContinue: () -> Unit) {
    Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
        Box(Modifier.fillMaxWidth().height(215.dp).background(ForestDark, RoundedCornerShape(26.dp)).padding(22.dp)) {
            Column(Modifier.align(Alignment.TopStart)) { Text("◆  RENTAL", color = Color(0xFFB9D7C4), fontSize = 11.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(18.dp)); Text("Equip\nBuild\nAchieve", color = Color.White, fontSize = 29.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold); Spacer(Modifier.height(8.dp)); Text("Quality equipment. Bigger possibilities.", color = Color(0xFFC7D8CD), fontSize = 12.sp) }
            Image(painterResource(com.example.equipmentleasing.R.drawable.equipment_excavator), "Construction excavator", Modifier.align(Alignment.BottomEnd).size(width = 150.dp, height = 142.dp), contentScale = ContentScale.Crop)
        }
        Spacer(Modifier.height(20.dp))
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = CardSurface)) {
            Column(Modifier.padding(20.dp)) {
                Text("Create Account", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text("Join and start building today.", Modifier.padding(top = 3.dp, bottom = 12.dp), color = Muted, fontSize = 12.sp)
                EntryField("Full name"); EntryField("Email address"); EntryField("Phone number"); EntryField("Password")
                Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(50.dp), shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = Orange)) { Text("Create Account", fontWeight = FontWeight.Bold) }
                Text("or continue with", Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp), color = Muted, fontSize = 11.sp)
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { OutlinedButton(onClick = onContinue, modifier = Modifier.weight(1f)) { Text("G   Google") }; OutlinedButton(onClick = onContinue, modifier = Modifier.weight(1f)) { Text("●   Apple") } }
                TextButton(onClick = onContinue, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Already have an account? Sign in", color = Forest, fontSize = 12.sp) }
            }
        }
    }
}

@Composable private fun ManagerEntry(onContinue: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
        Box(Modifier.fillMaxWidth().height(250.dp).background(Color(0xFF171D19), RoundedCornerShape(25.dp)).padding(22.dp)) {
            Column(Modifier.align(Alignment.TopStart)) {
                Text("◢  EQUIPMENT\n     MANAGER", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, lineHeight = 16.sp)
                Spacer(Modifier.height(18.dp)); Text("Keep\nEquipment\nMoving", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 31.sp)
                Spacer(Modifier.height(12.dp)); listOf("Manage inventory", "Review requests", "Track returns", "Maximise utilisation").forEach { Text("✓  $it", color = Color(0xFFD3D7D3), fontSize = 11.sp) }
            }
            Image(painterResource(com.example.equipmentleasing.R.drawable.equipment_excavator), "Construction equipment", Modifier.align(Alignment.BottomEnd).size(width = 150.dp, height = 100.dp), contentScale = ContentScale.Crop)
        }
        Spacer(Modifier.height(16.dp))
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = CardSurface)) { Column(Modifier.padding(20.dp)) { Text("Welcome Back", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Ink); Text("Sign in to your manager account.", color = Muted, fontSize = 12.sp); Spacer(Modifier.height(10.dp)); EntryField("Email address"); EntryField("Password"); Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = true, onCheckedChange = {}); Text("Remember me", color = Muted, fontSize = 11.sp); Spacer(Modifier.weight(1f)); Text("Forgot password?", color = Orange, fontSize = 11.sp) }; Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().height(49.dp), colors = ButtonDefaults.buttonColors(containerColor = Orange), shape = RoundedCornerShape(13.dp)) { Text("Sign In", fontWeight = FontWeight.Bold) } } }
    }
}

@Composable private fun AdminEntry(onContinue: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Box(Modifier.fillMaxWidth().height(222.dp).background(Color(0xFFECE7FF), RoundedCornerShape(26.dp)).padding(22.dp)) {
            Column(Modifier.align(Alignment.TopStart)) { Text("♛  SYSTEM ADMINISTRATOR", color = Forest, fontSize = 11.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(16.dp)); Text("A Stronger\nPlatform for a\nStronger Kenya", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 28.sp); Spacer(Modifier.height(12.dp)); listOf("Manage users", "Monitor activity", "Ensure compliance", "Grow the ecosystem").forEach { Text("●  $it", color = Forest, fontSize = 10.sp) } }
            Text("▲", Modifier.align(Alignment.TopEnd), color = Color(0xFFB9A8F0), fontSize = 56.sp)
        }
        Spacer(Modifier.height(16.dp)); Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = CardSurface)) { Column(Modifier.padding(20.dp)) { Text("Admin Login", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Ink); Text("Access the administration portal.", color = Muted, fontSize = 12.sp); Spacer(Modifier.height(12.dp)); EntryField("Email address"); EntryField("Password"); Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().height(49.dp), colors = ButtonDefaults.buttonColors(containerColor = Forest), shape = RoundedCornerShape(13.dp)) { Text("Sign In", fontWeight = FontWeight.Bold) } } }
    }
}

@Composable private fun EntryField(label: String) {
    var value by remember(label) { mutableStateOf("") }
    OutlinedTextField(value, { value = it }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), placeholder = { Text(label, fontSize = 12.sp) }, singleLine = true, shape = RoundedCornerShape(12.dp))
}
