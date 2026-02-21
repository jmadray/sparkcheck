package com.ratchet.sparkcheck.util

import android.content.Context
import android.content.SharedPreferences

/**
 * Manages user preferences/thresholds for trip evaluation
 */
class PreferencesManager(private val context: Context) {
    
    companion object {
        private const val PREFS_NAME = "sparkcheck_prefs"
        
        // Preference keys
        private const val KEY_MIN_DOLLARS_PER_HOUR = "min_dollars_per_hour"
        private const val KEY_MIN_DOLLARS_PER_MILE = "min_dollars_per_mile"
        private const val KEY_VEHICLE_MPG = "vehicle_mpg"
        private const val KEY_GAS_PRICE_PER_GALLON = "gas_price_per_gallon"
        
        // Default values - user-friendly defaults
        private const val DEFAULT_MIN_DOLLARS_PER_HOUR = 15.0
        private const val DEFAULT_MIN_DOLLARS_PER_MILE = 0.50
        private const val DEFAULT_VEHICLE_MPG = 25.0
        private const val DEFAULT_GAS_PRICE_PER_GALLON = 3.00
    }
    
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    
    var minDollarsPerHour: Double
        get() = prefs.getFloat(KEY_MIN_DOLLARS_PER_HOUR, DEFAULT_MIN_DOLLARS_PER_HOUR.toFloat()).toDouble()
        set(value) = prefs.edit().putFloat(KEY_MIN_DOLLARS_PER_HOUR, value.toFloat()).apply()
    
    var minDollarsPerMile: Double
        get() = prefs.getFloat(KEY_MIN_DOLLARS_PER_MILE, DEFAULT_MIN_DOLLARS_PER_MILE.toFloat()).toDouble()
        set(value) = prefs.edit().putFloat(KEY_MIN_DOLLARS_PER_MILE, value.toFloat()).apply()
    
    var vehicleMpg: Double
        get() = prefs.getFloat(KEY_VEHICLE_MPG, DEFAULT_VEHICLE_MPG.toFloat()).toDouble()
        set(value) = prefs.edit().putFloat(KEY_VEHICLE_MPG, value.toFloat()).apply()
    
    var gasPricePerGallon: Double
        get() = prefs.getFloat(KEY_GAS_PRICE_PER_GALLON, DEFAULT_GAS_PRICE_PER_GALLON.toFloat()).toDouble()
        set(value) = prefs.edit().putFloat(KEY_GAS_PRICE_PER_GALLON, value.toFloat()).apply()
    
    /**
     * Reset all settings to defaults
     */
    fun resetToDefaults() {
        prefs.edit().clear().apply()
    }
    
    /**
     * Get summary of current settings
     */
    fun getSummary(): String {
        return buildString {
            appendLine("Minimum $/hour: ${"$%.2f".format(minDollarsPerHour)}")
            appendLine("Minimum $/mile: ${"$%.2f".format(minDollarsPerMile)}")
            appendLine("Vehicle MPG: ${"%.1f".format(vehicleMpg)}")
            appendLine("Gas price/gallon: ${"$%.2f".format(gasPricePerGallon)}")
        }.trimEnd()
    }
}