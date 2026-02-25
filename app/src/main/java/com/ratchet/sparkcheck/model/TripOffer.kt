package com.ratchet.sparkcheck.model

/**
 * Represents a Spark delivery trip offer with essential details
 * 
 * Based on actual Spark UI which shows:
 * - "$33.75  estimate"
 * - "2 stops • 24.2 miles • 1 hr, 3 mins"
 * - "ASAP • Shopping" or "ASAP • Pickup"
 * - "2 drop-offs"
 * - Tags like "Express Shopping", "40-50 lb item"
 */
data class TripOffer(
    val pay: Double,            // Total pay estimate in dollars
    val miles: Double,          // Total miles for the trip
    val estimatedMinutes: Int,  // Estimated time in minutes
    val stops: Int = 0,         // Number of stops (0 = unknown)
    val dropOffs: Int = 0,      // Number of drop-offs
    val tripType: TripType = TripType.UNKNOWN,
    val tags: List<String> = emptyList(),  // e.g. "Express Shopping", "40-50 lb item"
    val storeName: String = ""  // e.g. "Walmart MONCKS CORNER #1146"
) {
    enum class TripType {
        SHOPPING,   // "ASAP • Shopping" — you shop + deliver
        PICKUP,     // "ASAP • Pickup" — just pickup and deliver
        UNKNOWN
    }

    val estimatedHours: Double
        get() = estimatedMinutes / 60.0

    val hasHeavyItems: Boolean
        get() = tags.any { it.contains("lb", ignoreCase = true) }

    val isExpressShopping: Boolean
        get() = tags.any { it.contains("express", ignoreCase = true) }

    fun isValid(): Boolean {
        return pay > 0 && miles > 0 && estimatedMinutes > 0
    }

    override fun toString(): String {
        return "TripOffer(pay=${"$%.2f".format(pay)}, miles=${"%.1f".format(miles)}, " +
                "time=${estimatedMinutes}min, stops=$stops, type=$tripType, tags=$tags)"
    }
}
