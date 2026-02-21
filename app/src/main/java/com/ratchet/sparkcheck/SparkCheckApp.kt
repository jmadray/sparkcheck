package com.ratchet.sparkcheck

import android.app.Application
import android.util.Log

/**
 * SparkCheck Application class
 */
class SparkCheckApp : Application() {
    
    companion object {
        const val TAG = "SparkCheck"
        
        // Spark driver app package name - may need adjustment based on actual app
        const val SPARK_PACKAGE_NAME = "com.walmart.spark.driver"
        
        // Alternative package names to try
        val POSSIBLE_SPARK_PACKAGES = listOf(
            "com.walmart.spark.driver",
            "com.walmart.spark",
            "com.walmartlabs.spark.driver",
            "com.walmartlabs.spark"
        )
    }
    
    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "SparkCheck app initialized")
    }
}