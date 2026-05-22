package com.cipheroverlay.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cipheroverlay.overlay.OverlayService
import com.cipheroverlay.settings.SettingsStore
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var settings: SettingsStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = if (isSystemDark()) darkColorScheme() else lightColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    HomeScreen(
                        settings = settings,
                        onRequestOverlay = ::requestOverlay,
                        onRequestAccessibility = ::requestAccessibility,
                        onStart = { OverlayService.start(this) },
                        onStop = { OverlayService.stop(this) }
                    )
                }
            }
        }
    }

    @Composable
    private fun isSystemDark(): Boolean {
        val cfg = resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
        return cfg == android.content.res.Configuration.UI_MODE_NIGHT_YES
    }

    private fun requestOverlay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
    }

    private fun requestAccessibility() {
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    settings: SettingsStore,
    onRequestOverlay: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit
) {
    var idleMinutes by remember { mutableStateOf(settings.idleTimeoutMinutes.toFloat()) }
    var defaultCipher by remember { mutableStateOf(settings.defaultCipher) }
    var hapticsOn by remember { mutableStateOf(settings.hapticsEnabled) }
    var textSize by remember { mutableStateOf(settings.decodedTextSizeSp.toFloat()) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("S²", fontWeight = FontWeight.Bold, fontSize = 28.sp) }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            HeroCard()
            
            SectionTitle("Setup")
            ActionCard("1. Display over other apps", "Required to show the floating bubble", onRequestOverlay)
            ActionCard("2. Enable Accessibility Service", "Lets S² read text fields you point at", onRequestAccessibility)
            
            SectionTitle("Bubble")
            BubbleControlRow(onStart = onStart, onStop = onStop)
            
            SectionTitle("Cipher")
            SegmentedCipherSelector(
                selected = defaultCipher,
                onSelect = {
                    defaultCipher = it
                    settings.defaultCipher = it
                }
            )
            
            SectionTitle("Settings")
            SettingsCard(title = "Auto-hide after inactivity", subtitle = "${idleMinutes.toInt()} minute(s)") {
                Slider(
                    value = idleMinutes,
                    onValueChange = { idleMinutes = it },
                    onValueChangeFinished = { settings.idleTimeoutMinutes = idleMinutes.toInt() },
                    valueRange = 1f..30f, steps = 28
                )
            }
            
            SettingsCard(title = "Decoded text size", subtitle = "${textSize.toInt()} sp") {
                Slider(
                    value = textSize,
                    onValueChange = { textSize = it },
                    onValueChangeFinished = { settings.decodedTextSizeSp = textSize.toInt() },
                    valueRange = 10f..40f, steps = 29
                )
                Text(
                    "Sample text at this size",
                    fontSize = textSize.toInt().sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            // Haptics
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Haptic feedback", fontWeight = FontWeight.Bold)
                        Text("Subtle vibration on encode/decode", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = hapticsOn, onCheckedChange = { hapticsOn = it; settings.hapticsEnabled = it })
                }
            }
            
            SectionTitle("How to use")
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• Drag the bubble onto plain text ➜ it encrypts in place.")
                    Text("• Drag and HOLD over an encrypted message ➜ see decoded text in the center. Release to revert.")
                    Text("• Double-tap the bubble ➜ decode ALL messages on screen (plain + encrypted) and display as a chat transcript.")
                    Text("• Triple-tap the bubble ➜ close it.")
                    Text("• In the locked panel: tap outside or press Back to release.")
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun BubbleControlRow(onStart: () -> Unit, onStop: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF1F6FEB), Color(0xFF6EA8FF))
                    )
                )
                .clickable { onStart() },
            color = Color.Transparent
        ) {
            Row(
                Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                Spacer(Modifier.width(8.dp))
                Text("Start bubble", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
        OutlinedButton(
            onClick = onStop,
            modifier = Modifier.weight(1f).height(56.dp),
            shape = RoundedCornerShape(16.dp),
            border = ButtonDefaults.outlinedButtonBorder.copy(width = 1.5.dp)
        ) {
            Icon(Icons.Default.Close, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Stop", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SegmentedCipherSelector(selected: String, onSelect: (String) -> Unit) {
    val items = listOf("B64" to "Base64", "SYM" to "Symbols")
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth().height(52.dp)
    ) {
        Row(Modifier.fillMaxSize().padding(4.dp)) {
            items.forEach { (key, label) ->
                val isSel = selected == key
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelect(key) }
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            label,
                            color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(Modifier.padding(20.dp)) {
            Text("S² • Smart cipher overlay", fontWeight = FontWeight.Bold, fontSize = 20.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer)
            Spacer(Modifier.height(6.dp))
            Text("Encrypt and decrypt text in any app, fully on-device.",
                color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp))
}

@Composable
private fun ActionCard(title: String, subtitle: String, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)), onClick = onClick) {
        Column(Modifier.padding(16.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingsCard(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}
