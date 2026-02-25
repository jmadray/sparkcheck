package com.ratchet.sparkcheck.util

import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import com.ratchet.sparkcheck.SparkCheckApp
import com.ratchet.sparkcheck.model.TripOffer
import java.util.regex.Pattern

/**
 * Parses Spark Driver offer screens via accessibility node tree.
 *
 * Real Spark UI text nodes (from screenshots):
 *   "$33.75  estimate"
 *   "2 stops • 24.2 miles • 1 hr, 3 mins"
 *   "ASAP • Shopping"  or  "ASAP • Pickup"
 *   "Walmart MONCKS CORNER #1146"
 *   "2 drop-offs"  or  "1 drop-off"
 *   "Express Shopping"
 *   "40-50 lb item"
 *   "Available in 0:52"
 *   "REJECT"
 */
class SparkScreenParser {

    companion object {
        private const val TAG = "${SparkCheckApp.TAG}_Parser"

        // ── Pay ──────────────────────────────────────────────
        // Matches "$33.75" with optional "estimate" suffix
        private val PAY_PATTERN =
            Pattern.compile("\\$([0-9]+\\.?[0-9]*)\\s*(?:estimate)?", Pattern.CASE_INSENSITIVE)

        // ── Summary line ─────────────────────────────────────
        // "2 stops • 24.2 miles • 1 hr, 3 mins"
        // "3 stops • 14.5 miles • 45 mins"
        private val SUMMARY_PATTERN = Pattern.compile(
            "(\\d+)\\s*stops?\\s*[•·]\\s*([\\d.]+)\\s*miles?\\s*[•·]\\s*(.*)",
            Pattern.CASE_INSENSITIVE
        )

        // ── Time sub-patterns (applied to the time portion of summary) ──
        // "1 hr, 3 mins"  "1 hr"  "45 mins"  "1 hr, 2 mins"
        private val TIME_HR_MIN = Pattern.compile("(\\d+)\\s*hr(?:s)?(?:[,\\s]+(\\d+)\\s*min)?", Pattern.CASE_INSENSITIVE)
        private val TIME_MIN_ONLY = Pattern.compile("(\\d+)\\s*min", Pattern.CASE_INSENSITIVE)

        // ── Trip type ────────────────────────────────────────
        private val TYPE_PATTERN = Pattern.compile("ASAP\\s*[•·]\\s*(Shopping|Pickup)", Pattern.CASE_INSENSITIVE)

        // ── Drop-offs ────────────────────────────────────────
        private val DROPOFF_PATTERN = Pattern.compile("(\\d+)\\s*drop-?offs?", Pattern.CASE_INSENSITIVE)

        // ── Tags we care about ───────────────────────────────
        private val TAG_PATTERNS = listOf(
            Pattern.compile("Express Shopping", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\d+-\\d+\\s*lb\\s*item", Pattern.CASE_INSENSITIVE)
        )

        // ── Store name ───────────────────────────────────────
        private val STORE_PATTERN = Pattern.compile("Walmart\\s+[A-Z\\s]+#\\d+", Pattern.CASE_INSENSITIVE)

        // ── Offer availability (sanity check that we're on an offer screen) ──
        private val AVAILABLE_PATTERN = Pattern.compile("Available in \\d+:\\d+", Pattern.CASE_INSENSITIVE)
        private val REJECT_PATTERN = Pattern.compile("^REJECT$", Pattern.CASE_INSENSITIVE)
    }

    /**
     * Parse the current Spark offer screen.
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
            Log.d(TAG, "Extracted ${allText.size} text nodes from screen")

            // Quick sanity check: is this actually an offer screen?
            if (!isOfferScreen(allText)) {
                Log.d(TAG, "Not an offer screen — skipping")
                return null
            }

            val pay = extractPay(allText)
            val summaryResult = extractSummary(allText)
            val tripType = extractTripType(allText)
            val dropOffs = extractDropOffs(allText)
            val tags = extractTags(allText)
            val storeName = extractStoreName(allText)

            val miles = summaryResult?.second
            val minutes = summaryResult?.third
            val stops = summaryResult?.first ?: 0

            Log.d(TAG, "Parsed — Pay: $pay, Miles: $miles, Minutes: $minutes, " +
                    "Stops: $stops, Type: $tripType, DropOffs: $dropOffs, Tags: $tags")

            return if (pay != null && miles != null && minutes != null) {
                TripOffer(
                    pay = pay,
                    miles = miles,
                    estimatedMinutes = minutes,
                    stops = stops,
                    dropOffs = dropOffs,
                    tripType = tripType,
                    tags = tags,
                    storeName = storeName
                )
            } else {
                Log.w(TAG, "Missing required fields — pay=$pay miles=$miles minutes=$minutes")
                null
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error parsing offer screen", e)
            return null
        }
    }

    // ── Text extraction ──────────────────────────────────────

    private fun extractAllText(node: AccessibilityNodeInfo): List<String> {
        val textList = mutableListOf<String>()

        node.text?.let { text ->
            if (text.isNotBlank()) textList.add(text.toString().trim())
        }
        node.contentDescription?.let { desc ->
            if (desc.isNotBlank()) textList.add(desc.toString().trim())
        }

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

    // ── Offer screen detection ───────────────────────────────

    private fun isOfferScreen(textList: List<String>): Boolean {
        val joined = textList.joinToString(" ")
        // Must have either "Available in X:XX" or a REJECT button + a dollar amount
        val hasAvailable = AVAILABLE_PATTERN.matcher(joined).find()
        val hasReject = textList.any { REJECT_PATTERN.matcher(it).matches() }
        val hasDollar = textList.any { it.contains("$") && it.contains("estimate", ignoreCase = true) }
        return (hasAvailable || hasReject) && hasDollar
    }

    // ── Pay extraction ───────────────────────────────────────

    private fun extractPay(textList: List<String>): Double? {
        // Look specifically for the "estimate" text node first (most reliable)
        for (text in textList) {
            if (text.contains("estimate", ignoreCase = true)) {
                val matcher = PAY_PATTERN.matcher(text)
                if (matcher.find()) {
                    val amount = matcher.group(1)?.toDoubleOrNull()
                    if (amount != null && amount > 5.0) {
                        Log.d(TAG, "Found pay (with estimate): $$amount from '$text'")
                        return amount
                    }
                }
            }
        }

        // Fallback: find the largest dollar amount on screen (likely the pay)
        var maxAmount = 0.0
        for (text in textList) {
            val matcher = PAY_PATTERN.matcher(text)
            while (matcher.find()) {
                val amount = matcher.group(1)?.toDoubleOrNull() ?: continue
                if (amount > maxAmount) maxAmount = amount
            }
        }

        return if (maxAmount > 5.0) {
            Log.d(TAG, "Found pay (fallback largest): $$maxAmount")
            maxAmount
        } else null
    }

    // ── Summary line extraction ──────────────────────────────

    /**
     * Returns Triple(stops, miles, minutes) or null
     */
    private fun extractSummary(textList: List<String>): Triple<Int, Double, Int>? {
        for (text in textList) {
            val matcher = SUMMARY_PATTERN.matcher(text)
            if (matcher.find()) {
                val stops = matcher.group(1)?.toIntOrNull() ?: continue
                val miles = matcher.group(2)?.toDoubleOrNull() ?: continue
                val timeStr = matcher.group(3) ?: continue
                val minutes = parseTimeString(timeStr) ?: continue

                Log.d(TAG, "Found summary: $stops stops, $miles mi, ${minutes}min from '$text'")
                return Triple(stops, miles, minutes)
            }
        }

        Log.w(TAG, "No summary line found")
        return null
    }

    private fun parseTimeString(timeStr: String): Int? {
        // Try "X hr, Y mins" first
        val hrMinMatcher = TIME_HR_MIN.matcher(timeStr)
        if (hrMinMatcher.find()) {
            val hours = hrMinMatcher.group(1)?.toIntOrNull() ?: 0
            val mins = hrMinMatcher.group(2)?.toIntOrNull() ?: 0
            return hours * 60 + mins
        }

        // Try "Y mins" only
        val minMatcher = TIME_MIN_ONLY.matcher(timeStr)
        if (minMatcher.find()) {
            return minMatcher.group(1)?.toIntOrNull()
        }

        return null
    }

    // ── Trip type ────────────────────────────────────────────

    private fun extractTripType(textList: List<String>): TripOffer.TripType {
        for (text in textList) {
            val matcher = TYPE_PATTERN.matcher(text)
            if (matcher.find()) {
                val type = matcher.group(1) ?: continue
                return when (type.lowercase()) {
                    "shopping" -> TripOffer.TripType.SHOPPING
                    "pickup" -> TripOffer.TripType.PICKUP
                    else -> TripOffer.TripType.UNKNOWN
                }
            }
        }
        return TripOffer.TripType.UNKNOWN
    }

    // ── Drop-offs ────────────────────────────────────────────

    private fun extractDropOffs(textList: List<String>): Int {
        for (text in textList) {
            val matcher = DROPOFF_PATTERN.matcher(text)
            if (matcher.find()) {
                return matcher.group(1)?.toIntOrNull() ?: 0
            }
        }
        return 0
    }

    // ── Tags ─────────────────────────────────────────────────

    private fun extractTags(textList: List<String>): List<String> {
        val found = mutableListOf<String>()
        for (text in textList) {
            for (pattern in TAG_PATTERNS) {
                val matcher = pattern.matcher(text)
                if (matcher.find()) {
                    found.add(matcher.group().trim())
                }
            }
        }
        return found.distinct()
    }

    // ── Store name ───────────────────────────────────────────

    private fun extractStoreName(textList: List<String>): String {
        for (text in textList) {
            val matcher = STORE_PATTERN.matcher(text)
            if (matcher.find()) {
                return matcher.group().trim()
            }
        }
        return ""
    }
}
