package com.ratchet.sparkcheck.model

/**
 * Represents a Spark delivery trip offer with essential details
 */
data class TripOffer(
    val pay: Double,           // Total pay in dollars
    val miles: Double,         // Total miles for the trip
    val estimatedMinutes: Int  // Estimated time in minutes
) {
    /**
     * Calculate estimated hours for convenience
     */
    val estimatedHours: Double
        get() = estimatedMinutes / 60.0
    
    /**
     * Basic validation to ensure the offer data makes sense
     */
    fun isValid(): Boolean {
        return pay > 0 && miles > 0 && estimatedMinutes > 0
    }
    
    override fun toString(): String {
        return "TripOffer(pay=$${"%.2f".format(pay)}, miles=${"%.1f".format(miles)}, estimatedMinutes=${estimatedMinutes})"
    }
}