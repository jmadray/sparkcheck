package com.ratchet.sparkcheck.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ratchet.sparkcheck.ui.theme.SparkCheckTheme
import com.ratchet.sparkcheck.util.PreferencesManager

/**
 * Settings activity for configuring trip evaluation thresholds
 */
class SettingsActivity : ComponentActivity() {
    
    private lateinit var preferencesManager: PreferencesManager
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        preferencesManager = PreferencesManager(this)
        
        setContent {
            SparkCheckTheme {
                SettingsScreen(
                    preferencesManager = preferencesManager,
                    onNavigateBack = { finish() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    preferencesManager: PreferencesManager,
    onNavigateBack: () -> Unit
) {
    // State for form fields
    var minDollarsPerHour by remember { mutableDoubleStateOf(preferencesManager.minDollarsPerHour) }
    var minDollarsPerMile by remember { mutableDoubleStateOf(preferencesManager.minDollarsPerMile) }
    var vehicleMpg by remember { mutableDoubleStateOf(preferencesManager.vehicleMpg) }
    var gasPricePerGallon by remember { mutableDoubleStateOf(preferencesManager.gasPricePerGallon) }
    
    // String state for text fields to handle editing
    var minDollarsPerHourText by remember { mutableStateOf(String.format("%.2f", minDollarsPerHour)) }
    var minDollarsPerMileText by remember { mutableStateOf(String.format("%.2f", minDollarsPerMile)) }
    var vehicleMpgText by remember { mutableStateOf(String.format("%.1f", vehicleMpg)) }
    var gasPricePerGallonText by remember { mutableStateOf(String.format("%.2f", gasPricePerGallon)) }
    
    // Validation states
    val isMinDollarsPerHourValid = minDollarsPerHourText.toDoubleOrNull()?.let { it > 0 } ?: false
    val isMinDollarsPerMileValid = minDollarsPerMileText.toDoubleOrNull()?.let { it > 0 } ?: false
    val isVehicleMpgValid = vehicleMpgText.toDoubleOrNull()?.let { it > 0 } ?: false
    val isGasPriceValid = gasPricePerGallonText.toDoubleOrNull()?.let { it > 0 } ?: false
    
    val allFieldsValid = isMinDollarsPerHourValid && isMinDollarsPerMileValid && isVehicleMpgValid && isGasPriceValid
    
    // Save function
    fun saveSettings() {
        if (allFieldsValid) {
            preferencesManager.minDollarsPerHour = minDollarsPerHourText.toDouble()
            preferencesManager.minDollarsPerMile = minDollarsPerMileText.toDouble()
            preferencesManager.vehicleMpg = vehicleMpgText.toDouble()
            preferencesManager.gasPricePerGallon = gasPricePerGallonText.toDouble()
        }
    }
    
    // Auto-save when fields change and are valid
    LaunchedEffect(minDollarsPerHourText, minDollarsPerMileText, vehicleMpgText, gasPricePerGallonText) {
        if (allFieldsValid) {
            saveSettings()
        }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            // Reset to defaults
                            preferencesManager.resetToDefaults()
                            minDollarsPerHourText = String.format("%.2f", preferencesManager.minDollarsPerHour)
                            minDollarsPerMileText = String.format("%.2f", preferencesManager.minDollarsPerMile)
                            vehicleMpgText = String.format("%.1f", preferencesManager.vehicleMpg)
                            gasPricePerGallonText = String.format("%.2f", preferencesManager.gasPricePerGallon)
                        }
                    ) {
                        Text("Reset")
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            
            // Description
            Text(
                text = "Configure your minimum thresholds for accepting delivery offers. SparkCheck will evaluate offers against these criteria.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Earnings thresholds section
            ElevatedCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Earning Thresholds",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    
                    // Min dollars per hour
                    OutlinedTextField(
                        value = minDollarsPerHourText,
                        onValueChange = { minDollarsPerHourText = it },
                        label = { Text("Minimum $/hour (after gas)") },
                        leadingIcon = { Text("$") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = !isMinDollarsPerHourValid,
                        supportingText = {
                            if (!isMinDollarsPerHourValid) {
                                Text("Enter a valid amount greater than 0", color = MaterialTheme.colorScheme.error)
                            } else {
                                Text("Trips earning less than this per hour will be marked as SKIP")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    // Min dollars per mile
                    OutlinedTextField(
                        value = minDollarsPerMileText,
                        onValueChange = { minDollarsPerMileText = it },
                        label = { Text("Minimum $/mile") },
                        leadingIcon = { Text("$") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = !isMinDollarsPerMileValid,
                        supportingText = {
                            if (!isMinDollarsPerMileValid) {
                                Text("Enter a valid amount greater than 0", color = MaterialTheme.colorScheme.error)
                            } else {
                                Text("Trips paying less per mile will be marked as SKIP")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            
            // Vehicle info section
            ElevatedCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Vehicle Information",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    
                    // Vehicle MPG
                    OutlinedTextField(
                        value = vehicleMpgText,
                        onValueChange = { vehicleMpgText = it },
                        label = { Text("Vehicle MPG") },
                        trailingIcon = { Text("MPG") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = !isVehicleMpgValid,
                        supportingText = {
                            if (!isVehicleMpgValid) {
                                Text("Enter a valid MPG greater than 0", color = MaterialTheme.colorScheme.error)
                            } else {
                                Text("Used to calculate gas costs for round trips")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    // Gas price per gallon
                    OutlinedTextField(
                        value = gasPricePerGallonText,
                        onValueChange = { gasPricePerGallonText = it },
                        label = { Text("Gas price per gallon") },
                        leadingIcon = { Text("$") },
                        trailingIcon = { Text("/gal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = !isGasPriceValid,
                        supportingText = {
                            if (!isGasPriceValid) {
                                Text("Enter a valid price greater than 0", color = MaterialTheme.colorScheme.error)
                            } else {
                                Text("Current gas price in your area")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            
            // Example calculation
            if (allFieldsValid) {
                ExampleCalculationCard(
                    minDollarsPerHour = minDollarsPerHourText.toDouble(),
                    minDollarsPerMile = minDollarsPerMileText.toDouble(),
                    vehicleMpg = vehicleMpgText.toDouble(),
                    gasPricePerGallon = gasPricePerGallonText.toDouble()
                )
            }
            
            // Status
            if (allFieldsValid) {
                Text(
                    text = "✅ Settings saved automatically",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            } else {
                Text(
                    text = "⚠️ Please fix validation errors above",
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}

@Composable
fun ExampleCalculationCard(
    minDollarsPerHour: Double,
    minDollarsPerMile: Double,
    vehicleMpg: Double,
    gasPricePerGallon: Double
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Example Calculation",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            
            Text(
                text = "For a $12.50 offer, 5 miles, 30 minutes:",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            
            val gasCost = (5.0 * 2) / vehicleMpg * gasPricePerGallon
            val netPay = 12.50 - gasCost
            val dollarsPerHour = netPay / 0.5
            val dollarsPerMile = 12.50 / 5.0
            
            Text(
                text = "• Gas cost (round trip): ${"$%.2f".format(gasCost)}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "• Net pay after gas: ${"$%.2f".format(netPay)}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "• Dollars per hour: ${"$%.2f".format(dollarsPerHour)}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "• Dollars per mile: ${"$%.2f".format(dollarsPerMile)}",
                style = MaterialTheme.typography.bodySmall
            )
            
            val verdict = when {
                dollarsPerHour >= minDollarsPerHour && dollarsPerMile >= minDollarsPerMile -> "🟢 TAKE"
                dollarsPerHour < minDollarsPerHour * 0.8 || dollarsPerMile < minDollarsPerMile * 0.8 -> "🔴 SKIP"
                else -> "🟡 MAYBE"
            }
            
            Text(
                text = "Verdict: $verdict",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}