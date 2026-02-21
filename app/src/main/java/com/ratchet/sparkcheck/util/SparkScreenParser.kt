package com.ratchet.sparkcheck.util

import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import com.ratchet.sparkcheck.SparkCheckApp
import com.ratchet.sparkcheck.model.TripOffer
import java.util.regex.Pattern

/**
 * Parses Spark offer screens via accessibility node tree
 */
class SparkScreenParser {
    
    companion object {
        private const val TAG = "${SparkCheckApp.TAG}_Parser"
        
        // Regex patterns for extracting offer data
        private val DOLLAR_PATTERN = Pattern.compile("\\$([0-9]+\\.?[0-9]*)")
        private val MILES_PATTERN = Pattern.compile("([0-9]+\\.?[0-9]*)\\s*mi")
        private val TIME_PATTERN = Pattern.compile("([0-9]+)\\s*min")
        
        // Alternative time patterns
        private val HOUR_MIN_PATTERN = Pattern.compile("([0-9]+)\\s*hr?\\s*([0-9]+)?\\s*min?")
    }
    
    /**
     * Parse the current Spark offer screen
     * 
     * @param rootNode The root AccessibilityNodeInfo for the screen
     * @return TripOffer if successfully parsed, null otherwise
     */
    fun parseOfferScreen(rootNode: AccessibilityNodeInfo?): TripOffer? {
        if (rootNode == null) {
            Log.w(TAG, "Root node is null")
            return null
        }
        
        try {
            val allText = extractAllText(rootNode)
            Log.d(TAG, "Extracted text from screen: $allText")
            
            val pay = extractPay(allText)
            val miles = extractMiles(allText)
            val minutes = extractMinutes(allText)
            
            Log.d(TAG, "Parsed values - Pay: $pay, Miles: $miles, Minutes: $minutes")
            
            return if (pay != null && miles != null && minutes != null) {
                TripOffer(pay, miles, minutes)
            } else {
                Log.w(TAG, "Could not extract all required values from screen")
                null
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing offer screen", e)
            return null
        }
    }
    
    /**
     * Recursively extract all text content from the accessibility tree
     */
    private fun extractAllText(node: AccessibilityNodeInfo): List<String> {
        val textList = mutableListOf<String>()
        
        // Add current node's text if it exists
        node.text?.let { text ->
            if (text.isNotBlank()) {
                textList.add(text.toString().trim())
            }
        }
        
        // Add content description if it exists
        node.contentDescription?.let { desc ->
            if (desc.isNotBlank()) {
                textList.add(desc.toString().trim())
            }
        }
        
        // Recursively process child nodes
        for (i in 0 until node.childCount) {
            try {
                val child = node.getChild(i)
                if (child != null) {
                    textList.addAll(extractAllText(child))
                    child.recycle()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error processing child node $i", e)
            }
        }
        
        return textList
    }
    
    /**
     * Extract payment amount from text
     */
    private fun extractPay(textList: List<String>): Double? {
        for (text in textList) {
            val matcher = DOLLAR_PATTERN.matcher(text)
            if (matcher.find()) {
                try {
                    val amount = matcher.group(1)?.toDouble()
                    if (amount != null && amount > 0) {
                        Log.d(TAG, "Found pay amount: $$amount from text: '$text'")
                        return amount
                    }
                } catch (e: NumberFormatException) {
                    Log.w(TAG, "Could not parse dollar amount from: ${matcher.group(1)}")
                }
            }
        }
        
        // TODO: Add more specific parsing logic once we know the exact screen layout
        // For example, look for specific UI element IDs or patterns unique to pay amounts
        Log.w(TAG, "No valid payment amount found in text")
        return null
    }
    
    /**
     * Extract miles from text
     */
    private fun extractMiles(textList: List<String>): Double? {
        for (text in textList) {
            val matcher = MILES_PATTERN.matcher(text)
            if (matcher.find()) {
                try {
                    val miles = matcher.group(1)?.toDouble()
                    if (miles != null && miles > 0) {
                        Log.d(TAG, "Found miles: $miles from text: '$text'")
                        return miles
                    }
                } catch (e: NumberFormatException) {
                    Log.w(TAG, "Could not parse miles from: ${matcher.group(1)}")
                }
            }
        }
        
        // TODO: Add more specific parsing logic for miles
        Log.w(TAG, "No valid miles found in text")
        return null
    }
    
    /**
     * Extract estimated minutes from text
     */
    private fun extractMinutes(textList: List<String>): Int? {
        for (text in textList) {
            // Try simple minutes pattern first
            val minuteMatcher = TIME_PATTERN.matcher(text)
            if (minuteMatcher.find()) {
                try {
                    val minutes = minuteMatcher.group(1)?.toInt()
                    if (minutes != null && minutes > 0) {
                        Log.d(TAG, "Found minutes: $minutes from text: '$text'")
                        return minutes
                    }
                } catch (e: NumberFormatException) {
                    Log.w(TAG, "Could not parse minutes from: ${minuteMatcher.group(1)}")
                }
            }
            
            // Try hour + minutes pattern
            val hourMinMatcher = HOUR_MIN_PATTERN.matcher(text)
            if (hourMinMatcher.find()) {
                try {
                    val hours = hourMinMatcher.group(1)?.toInt() ?: 0
                    val minutes = hourMinMatcher.group(2)?.toInt() ?: 0
                    val totalMinutes = hours * 60 + minutes
                    if (totalMinutes > 0) {
                        Log.d(TAG, "Found time: ${hours}h ${minutes}m = $totalMinutes minutes from text: '$text'")
                        return totalMinutes
                    }
                } catch (e: NumberFormatException) {
                    Log.w(TAG, "Could not parse time from hour/minute pattern")
                }
            }
        }
        
        // TODO: Add more specific parsing logic for time estimates
        Log.w(TAG, "No valid time estimate found in text")
        return null
    }
}