package com.ratchet.sparkcheck.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ratchet.sparkcheck.service.SparkAccessibilityService
import com.ratchet.sparkcheck.ui.theme.SparkCheckTheme
import com.ratchet.sparkcheck.util.PreferencesManager

/**
 * Main activity - Simple setup screen with permission requests and status
 */
class MainActivity : ComponentActivity() {
    
    companion object {
        private const val TAG = "MainActivity"
    }
    
    private lateinit var preferencesManager: PreferencesManager
    
    // Activity result launcher for overlay permission
    private val overlayPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        Log.d(TAG, "Overlay permission result: ${result.resultCode}")
        // Refresh UI state after permission request
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        preferencesManager = PreferencesManager(this)
        
        setContent {
            SparkCheckTheme {
                MainScreen(
                    onRequestOverlayPermission = ::requestOverlayPermission,
                    onOpenAccessibilitySettings = ::openAccessibilitySettings,
                    onOpenSettings = ::openSettings,
                    preferencesManager = preferencesManager
                )
            }
        }
    }
    
    /**
     * Request overlay permission
     */
    private fun requestOverlayPermission() {
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            overlayPermissionLauncher.launch(intent)
        }
    }
    
    /**
     * Open accessibility settings for user to enable our service
     */
    private fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        startActivity(intent)
    }
    
    /**
     * Open settings activity
     */
    private fun openSettings() {
        val intent = Intent(this, SettingsActivity::class.java)
        startActivity(intent)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    onRequestOverlayPermission: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenSettings: () -> Unit,
    preferencesManager: PreferencesManager
) {
    val context = LocalContext.current
    
    // State for permissions and service status
    val hasOverlayPermission by remember {
        derivedStateOf { Settings.canDrawOverlays(context) }
    }
    
    val isAccessibilityServiceRunning by remember {
        derivedStateOf { SparkAccessibilityService.isRunning() }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("SparkCheck") },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            
            // App title and description
            Text(
                text = "SparkCheck",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )
            
            Text(
                text = "Automatically evaluate Spark delivery offers and show you whether to take them or skip them.",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Current status
            StatusCard(
                hasOverlayPermission = hasOverlayPermission,
                isAccessibilityServiceRunning = isAccessibilityServiceRunning
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Setup steps
            SetupStepsCard(
                hasOverlayPermission = hasOverlayPermission,
                isAccessibilityServiceRunning = isAccessibilityServiceRunning,
                onRequestOverlayPermission = onRequestOverlayPermission,
                onOpenAccessibilitySettings = onOpenAccessibilitySettings
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Settings summary
            SettingsSummaryCard(
                preferencesManager = preferencesManager,
                onOpenSettings = onOpenSettings
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // How it works
            HowItWorksCard()
        }
    }
}

@Composable
fun StatusCard(
    hasOverlayPermission: Boolean,
    isAccessibilityServiceRunning: Boolean
) {
    val allReady = hasOverlayPermission && isAccessibilityServiceRunning
    
    ElevatedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Status",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            
            if (allReady) {
                Text(
                    text = "✅ Ready! SparkCheck is monitoring for offers.",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            } else {
                Text(
                    text = "⚠️ Setup required. Follow the steps below.",
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Medium
                )
            }
            
            Text(
                text = "Overlay Permission: ${if (hasOverlayPermission) "✅ Granted" else "❌ Required"}",
                style = MaterialTheme.typography.bodyMedium
            )
            
            Text(
                text = "Accessibility Service: ${if (isAccessibilityServiceRunning) "✅ Running" else "❌ Not Running"}",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
fun SetupStepsCard(
    hasOverlayPermission: Boolean,
    isAccessibilityServiceRunning: Boolean,
    onRequestOverlayPermission: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Setup Steps",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            
            // Step 1: Overlay permission
            if (!hasOverlayPermission) {
                Button(
                    onClick = onRequestOverlayPermission,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("1. Grant Overlay Permission")
                }
                Text(
                    text = "Allows SparkCheck to show floating verdict bubbles over other apps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            // Step 2: Accessibility service
            if (!isAccessibilityServiceRunning) {
                Button(
                    onClick = onOpenAccessibilitySettings,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("${if (hasOverlayPermission) "2" else "1"}. Enable Accessibility Service")
                }
                Text(
                    text = "Find 'SparkCheck' in Accessibility settings and turn it on. This allows the app to read Spark's offer screens.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            if (hasOverlayPermission && isAccessibilityServiceRunning) {
                Text(
                    text = "✅ All setup complete! Open the Spark app and SparkCheck will automatically analyze offers for you.",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun SettingsSummaryCard(
    preferencesManager: PreferencesManager,
    onOpenSettings: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Current Thresholds",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onOpenSettings) {
                    Text("Edit")
                }
            }
            
            Text(
                text = "Min $/hour: ${"$%.2f".format(preferencesManager.minDollarsPerHour)}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Min $/mile: ${"$%.2f".format(preferencesManager.minDollarsPerMile)}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Vehicle: ${"%.1f".format(preferencesManager.vehicleMpg)} MPG",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Gas price: ${"$%.2f".format(preferencesManager.gasPricePerGallon)}/gal",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
fun HowItWorksCard() {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "How It Works",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            
            Text(
                text = "1. SparkCheck monitors the Spark app for delivery offers\n" +
                        "2. When an offer appears, it extracts the pay, miles, and time\n" +
                        "3. It calculates your $/hour and $/mile (after gas costs)\n" +
                        "4. A floating bubble shows the verdict:\n" +
                        "   • 🟢 TAKE - Meets your thresholds\n" +
                        "   • 🟡 MAYBE - Borderline, your call\n" +
                        "   • 🔴 SKIP - Below your standards\n" +
                        "5. Tap the bubble to dismiss it",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}