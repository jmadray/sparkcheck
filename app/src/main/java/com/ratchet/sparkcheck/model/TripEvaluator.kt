package com.ratchet.sparkcheck.model

/**
 * Evaluates trip offers against user-defined thresholds
 */
class TripEvaluator(
    private val minDollarsPerHour: Double,
    private val minDollarsPerMile: Double,
    private val vehicleMpg: Double,
    private val gasPricePerGallon: Double
) {
    
    /**
     * Verdict options for a trip offer
     */
    enum class TripVerdict {
        TAKE,      // Green - meets all thresholds
        SKIP,      // Red - fails critical thresholds
        MARGINAL   // Yellow - borderline, needs manual decision
    }
    
    /**
     * Comprehensive evaluation result
     */
    data class TripEvaluation(
        val offer: TripOffer,
        val dollarsPerHour: Double,
        val dollarsPerMile: Double,
        val gasCost: Double,
        val netPay: Double,
        val netDollarsPerHour: Double,
        val verdict: TripVerdict,
        val reasoning: String
    )
    
    /**
     * Evaluates a trip offer and returns comprehensive analysis
     */
    fun evaluate(offer: TripOffer): TripEvaluation {
        if (!offer.isValid()) {
            return TripEvaluation(
                offer = offer,
                dollarsPerHour = 0.0,
                dollarsPerMile = 0.0,
                gasCost = 0.0,
                netPay = 0.0,
                netDollarsPerHour = 0.0,
                verdict = TripVerdict.SKIP,
                reasoning = "Invalid offer data"
            )
        }
        
        // Calculate basic metrics
        val dollarsPerHour = offer.pay / offer.estimatedHours
        val dollarsPerMile = offer.pay / offer.miles
        
        // Calculate gas cost (round trip assumed)
        val gasCost = (offer.miles * 2) / vehicleMpg * gasPricePerGallon
        val netPay = offer.pay - gasCost
        val netDollarsPerHour = netPay / offer.estimatedHours
        
        // Determine verdict
        val verdict = when {
            // Skip if losing money after gas
            netPay <= 0 -> TripVerdict.SKIP
            
            // Skip if far below minimum thresholds
            netDollarsPerHour < (minDollarsPerHour * 0.8) -> TripVerdict.SKIP
            dollarsPerMile < (minDollarsPerMile * 0.8) -> TripVerdict.SKIP
            
            // Take if meets or exceeds both thresholds
            netDollarsPerHour >= minDollarsPerHour && dollarsPerMile >= minDollarsPerMile -> TripVerdict.TAKE
            
            // Marginal if close to thresholds or meets one but not the other
            else -> TripVerdict.MARGINAL
        }
        
        val reasoning = buildString {
            append("Pay: ${"$%.2f".format(offer.pay)} | ")
            append("Miles: ${"%.1f".format(offer.miles)} | ")
            append("Time: ${offer.estimatedMinutes}min | ")
            append("Gas: ${"$%.2f".format(gasCost)} | ")
            append("Net: ${"$%.2f".format(netPay)} | ")
            append("$/hr: ${"$%.2f".format(netDollarsPerHour)} | ")
            append("$/mi: ${"$%.2f".format(dollarsPerMile)}")
        }
        
        return TripEvaluation(
            offer = offer,
            dollarsPerHour = dollarsPerHour,
            dollarsPerMile = dollarsPerMile,
            gasCost = gasCost,
            netPay = netPay,
            netDollarsPerHour = netDollarsPerHour,
            verdict = verdict,
            reasoning = reasoning
        )
    }
}