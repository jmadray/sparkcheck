package com.ratchet.sparkcheck.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.ratchet.sparkcheck.SparkCheckApp
import com.ratchet.sparkcheck.model.TripEvaluator
import com.ratchet.sparkcheck.util.PreferencesManager
import com.ratchet.sparkcheck.util.SparkScreenParser

/**
 * Accessibility service that monitors Spark app for trip offers
 */
class SparkAccessibilityService : AccessibilityService() {
    
    companion object {
        private const val TAG = "${SparkCheckApp.TAG}_AccessibilityService"
        
        // Singleton reference for checking if service is running
        @Volatile
        private var instance: SparkAccessibilityService? = null
        
        fun isRunning(): Boolean = instance != null
    }
    
    private lateinit var screenParser: SparkScreenParser
    private lateinit var preferencesManager: PreferencesManager
    private var overlayService: Intent? = null
    private var lastProcessedEventTime: Long = 0
    
    // Rate limiting to avoid processing events too frequently
    private val processingInterval = 2000L // 2 seconds
    
    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        
        screenParser = SparkScreenParser()
        preferencesManager = PreferencesManager(this)
        
        Log.i(TAG, "SparkCheck Accessibility Service connected")
        Log.i(TAG, "Monitoring package(s): ${SparkCheckApp.POSSIBLE_SPARK_PACKAGES}")
        Log.i(TAG, "Current thresholds: ${preferencesManager.getSummary()}")
    }
    
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        
        try {
            // Only process window content change events
            if (event.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
                return
            }
            
            // Check if this event is from the Spark app
            val packageName = event.packageName?.toString()
            if (packageName == null || !SparkCheckApp.POSSIBLE_SPARK_PACKAGES.contains(packageName)) {
                return
            }
            
            // Rate limiting - don't process events too frequently
            val currentTime = System.currentTimeMillis()
            if (currentTime - lastProcessedEventTime < processingInterval) {
                return
            }
            lastProcessedEventTime = currentTime
            
            Log.d(TAG, "Processing accessibility event from Spark app: $packageName")
            
            // Try to parse the current screen for trip offer data
            val rootNode = event.source ?: rootInActiveWindow
            val tripOffer = screenParser.parseOfferScreen(rootNode)
            
            if (tripOffer != null && tripOffer.isValid()) {
                Log.i(TAG, "Found valid trip offer: $tripOffer")
                
                // Evaluate the trip offer
                val evaluator = TripEvaluator(
                    minDollarsPerHour = preferencesManager.minDollarsPerHour,
                    minDollarsPerMile = preferencesManager.minDollarsPerMile,
                    vehicleMpg = preferencesManager.vehicleMpg,
                    gasPricePerGallon = preferencesManager.gasPricePerGallon
                )
                
                val evaluation = evaluator.evaluate(tripOffer)
                Log.i(TAG, "Trip evaluation: ${evaluation.verdict} - ${evaluation.reasoning}")
                
                // Show overlay with verdict
                showOverlay(evaluation)
                
            } else {
                Log.d(TAG, "No valid trip offer found on current screen")
            }
            
            // Clean up
            if (event.source != null && event.source != rootInActiveWindow) {
                event.source.recycle()
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error processing accessibility event", e)
        }
    }
    
    /**
     * Show the overlay with trip evaluation results
     */
    private fun showOverlay(evaluation: TripEvaluator.TripEvaluation) {
        try {
            // Stop any existing overlay service
            overlayService?.let { stopService(it) }
            
            // Start new overlay service with evaluation data
            val intent = Intent(this, OverlayService::class.java).apply {
                putExtra("verdict", evaluation.verdict.name)
                putExtra("dollars_per_hour", evaluation.netDollarsPerHour)
                putExtra("dollars_per_mile", evaluation.dollarsPerMile)
                putExtra("reasoning", evaluation.reasoning)
                putExtra("net_pay", evaluation.netPay)
                putExtra("gas_cost", evaluation.gasCost)
                putStringArrayListExtra("warnings", ArrayList(evaluation.warnings))
            }
            
            startService(intent)
            overlayService = intent
            
        } catch (e: Exception) {
            Log.e(TAG, "Error showing overlay", e)
        }
    }
    
    override fun onInterrupt() {
        Log.w(TAG, "SparkCheck Accessibility Service interrupted")
    }
    
    override fun onDestroy() {
        super.onDestroy()
        instance = null
        
        // Stop overlay service if running
        overlayService?.let { stopService(it) }
        
        Log.i(TAG, "SparkCheck Accessibility Service destroyed")
    }
    
    /**
     * Get current service status for UI
     */
    fun getStatusSummary(): String {
        return buildString {
            appendLine("Service Status: ${if (isRunning()) "Running" else "Stopped"}")
            if (isRunning()) {
                appendLine("Monitoring: ${SparkCheckApp.POSSIBLE_SPARK_PACKAGES.joinToString(", ")}")
                appendLine("Settings: ${preferencesManager.getSummary()}")
            }
        }.trimEnd()
    }
}