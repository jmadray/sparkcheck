package com.ratchet.sparkcheck.service

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.ratchet.sparkcheck.R
import com.ratchet.sparkcheck.SparkCheckApp
import com.ratchet.sparkcheck.model.TripEvaluator
import kotlin.math.abs

/**
 * Service that displays a floating overlay bubble with trip verdict
 */
class OverlayService : Service() {
    
    companion object {
        private const val TAG = "${SparkCheckApp.TAG}_OverlayService"
        private const val AUTO_HIDE_DELAY_MS = 30000L // 30 seconds
    }
    
    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private val autoHideHandler = Handler(Looper.getMainLooper())
    private var autoHideRunnable: Runnable? = null
    
    // Touch handling for dragging
    private var initialX = 0
    private var initialY = 0
    private var initialTouchX = 0f
    private var initialTouchY = 0f
    
    override fun onBind(intent: Intent?): IBinder? = null
    
    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        Log.d(TAG, "Overlay service created")
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            Log.w(TAG, "Overlay service started with null intent")
            stopSelf()
            return START_NOT_STICKY
        }
        
        try {
            // Extract evaluation data from intent
            val verdictName = intent.getStringExtra("verdict") ?: "SKIP"
            val dollarsPerHour = intent.getDoubleExtra("dollars_per_hour", 0.0)
            val dollarsPerMile = intent.getDoubleExtra("dollars_per_mile", 0.0)
            val reasoning = intent.getStringExtra("reasoning") ?: ""
            val netPay = intent.getDoubleExtra("net_pay", 0.0)
            val gasCost = intent.getDoubleExtra("gas_cost", 0.0)
            val warnings = intent.getStringArrayListExtra("warnings") ?: arrayListOf()
            
            val verdict = try {
                TripEvaluator.TripVerdict.valueOf(verdictName)
            } catch (e: IllegalArgumentException) {
                Log.w(TAG, "Unknown verdict: $verdictName, defaulting to SKIP")
                TripEvaluator.TripVerdict.SKIP
            }
            
            showOverlay(verdict, dollarsPerHour, dollarsPerMile, netPay, gasCost, reasoning, warnings)
            
        } catch (e: Exception) {
            Log.e(TAG, "Error starting overlay service", e)
            stopSelf()
        }
        
        return START_NOT_STICKY
    }
    
    /**
     * Create and show the overlay bubble
     */
    private fun showOverlay(
        verdict: TripEvaluator.TripVerdict,
        dollarsPerHour: Double,
        dollarsPerMile: Double,
        netPay: Double,
        gasCost: Double,
        reasoning: String,
        warnings: List<String> = emptyList()
    ) {
        try {
            // Remove existing overlay if present
            hideOverlay()
            
            // Inflate the overlay layout
            val inflater = LayoutInflater.from(this)
            overlayView = inflater.inflate(R.layout.overlay_bubble, null)
            
            // Configure the overlay content
            setupOverlayContent(overlayView!!, verdict, dollarsPerHour, dollarsPerMile, netPay, gasCost, warnings)
            
            // Configure window parameters
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            )
            
            params.gravity = Gravity.TOP or Gravity.START
            params.x = 100 // Initial position
            params.y = 200
            
            // Add touch handling for dragging and dismissing
            setupTouchHandling(overlayView!!, params)
            
            // Add the overlay to the window manager
            windowManager?.addView(overlayView, params)
            
            Log.i(TAG, "Overlay shown with verdict: $verdict")
            
            // Set up auto-hide
            scheduleAutoHide()
            
        } catch (e: Exception) {
            Log.e(TAG, "Error showing overlay", e)
            stopSelf()
        }
    }
    
    /**
     * Configure the overlay content based on the trip evaluation
     */
    private fun setupOverlayContent(
        view: View,
        verdict: TripEvaluator.TripVerdict,
        dollarsPerHour: Double,
        dollarsPerMile: Double,
        netPay: Double,
        gasCost: Double,
        warnings: List<String> = emptyList()
    ) {
        // Set verdict text and colors
        val verdictText = view.findViewById<TextView>(R.id.verdict_text)
        val dollarsPerHourText = view.findViewById<TextView>(R.id.dollars_per_hour_text)
        val dollarsPerMileText = view.findViewById<TextView>(R.id.dollars_per_mile_text)
        val detailsText = view.findViewById<TextView>(R.id.details_text)
        
        // Configure based on verdict
        when (verdict) {
            TripEvaluator.TripVerdict.TAKE -> {
                verdictText.text = "TAKE"
                verdictText.setTextColor(ContextCompat.getColor(this, R.color.verdict_take))
                view.setBackgroundResource(R.drawable.bubble_background_take)
            }
            TripEvaluator.TripVerdict.SKIP -> {
                verdictText.text = "SKIP"
                verdictText.setTextColor(ContextCompat.getColor(this, R.color.verdict_skip))
                view.setBackgroundResource(R.drawable.bubble_background_skip)
            }
            TripEvaluator.TripVerdict.MARGINAL -> {
                verdictText.text = "MAYBE"
                verdictText.setTextColor(ContextCompat.getColor(this, R.color.verdict_marginal))
                view.setBackgroundResource(R.drawable.bubble_background_marginal)
            }
        }
        
        // Set metrics
        dollarsPerHourText.text = "${"$%.2f".format(dollarsPerHour)}/hr"
        dollarsPerMileText.text = "${"$%.2f".format(dollarsPerMile)}/mi"
        
        // Set details (net pay, gas cost, and any warnings)
        val detailStr = buildString {
            append("Net: ${"$%.2f".format(netPay)} | Gas: ${"$%.2f".format(gasCost)}")
            if (warnings.isNotEmpty()) {
                append("\n")
                append(warnings.joinToString(" | "))
            }
        }
        detailsText.text = detailStr
    }
    
    /**
     * Set up touch handling for dragging and dismissing the overlay
     */
    private fun setupTouchHandling(view: View, params: WindowManager.LayoutParams) {
        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    windowManager?.updateViewLayout(view, params)
                    true
                }
                
                MotionEvent.ACTION_UP -> {
                    // Check if it's a tap (small movement) vs drag
                    val deltaX = abs(event.rawX - initialTouchX)
                    val deltaY = abs(event.rawY - initialTouchY)
                    
                    if (deltaX < 10 && deltaY < 10) {
                        // It's a tap - dismiss the overlay
                        Log.d(TAG, "Overlay tapped, dismissing")
                        hideOverlay()
                        stopSelf()
                    }
                    true
                }
                
                else -> false
            }
        }
    }
    
    /**
     * Schedule automatic hiding of the overlay
     */
    private fun scheduleAutoHide() {
        cancelAutoHide()
        
        autoHideRunnable = Runnable {
            Log.d(TAG, "Auto-hiding overlay after timeout")
            hideOverlay()
            stopSelf()
        }
        
        autoHideHandler.postDelayed(autoHideRunnable!!, AUTO_HIDE_DELAY_MS)
    }
    
    /**
     * Cancel the auto-hide timer
     */
    private fun cancelAutoHide() {
        autoHideRunnable?.let { autoHideHandler.removeCallbacks(it) }
        autoHideRunnable = null
    }
    
    /**
     * Hide the overlay view
     */
    private fun hideOverlay() {
        try {
            overlayView?.let { view ->
                windowManager?.removeView(view)
                overlayView = null
                Log.d(TAG, "Overlay hidden")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error hiding overlay", e)
        }
        
        cancelAutoHide()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        hideOverlay()
        Log.d(TAG, "Overlay service destroyed")
    }
}