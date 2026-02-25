package com.ratchet.sparkcheck.model

/**
 * Evaluates trip offers against user-defined thresholds.
 *
 * Factors in:
 * - Gas cost (one-way miles — Spark estimates already include return context)
 * - Shopping vs Pickup (shopping trips get a time penalty since Spark's estimate
 *   often doesn't fully account for in-store shopping time)
 * - Heavy item warnings
 * - $/hour and $/mile thresholds
 */
class TripEvaluator(
    private val minDollarsPerHour: Double,
    private val minDollarsPerMile: Double,
    private val vehicleMpg: Double,
    private val gasPricePerGallon: Double
) {

    enum class TripVerdict {
        TAKE,      // Green — meets all thresholds
        SKIP,      // Red — fails thresholds
        MARGINAL   // Yellow — borderline
    }

    data class TripEvaluation(
        val offer: TripOffer,
        val dollarsPerHour: Double,
        val dollarsPerMile: Double,
        val gasCost: Double,
        val netPay: Double,
        val netDollarsPerHour: Double,
        val verdict: TripVerdict,
        val reasoning: String,
        val warnings: List<String> = emptyList()
    )

    companion object {
        // Shopping trips: add 15 min buffer for in-store time Spark underestimates
        private const val SHOPPING_TIME_BUFFER_MINUTES = 15
        // Marginal threshold multiplier (within 80% of target = marginal, below = skip)
        private const val MARGINAL_THRESHOLD = 0.8
    }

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

        val warnings = mutableListOf<String>()

        // Adjust time for shopping trips
        val adjustedMinutes = if (offer.tripType == TripOffer.TripType.SHOPPING) {
            warnings.add("Shopping trip — added ${SHOPPING_TIME_BUFFER_MINUTES}min buffer")
            offer.estimatedMinutes + SHOPPING_TIME_BUFFER_MINUTES
        } else {
            offer.estimatedMinutes
        }
        val adjustedHours = adjustedMinutes / 60.0

        // Gas cost — use the listed miles (one-way trip cost)
        val gasCost = offer.miles / vehicleMpg * gasPricePerGallon
        val netPay = offer.pay - gasCost

        // Metrics
        val dollarsPerHour = offer.pay / adjustedHours
        val dollarsPerMile = offer.pay / offer.miles
        val netDollarsPerHour = netPay / adjustedHours

        // Heavy item warning
        if (offer.hasHeavyItems) {
            warnings.add("⚠️ Heavy items (${offer.tags.filter { it.contains("lb", true) }.joinToString()})")
        }

        // Express shopping warning (time pressure)
        if (offer.isExpressShopping) {
            warnings.add("⚡ Express Shopping — tight timeline")
        }

        // Multi-dropoff note
        if (offer.dropOffs > 1) {
            warnings.add("${offer.dropOffs} drop-offs")
        }

        // Determine verdict
        val verdict = when {
            netPay <= 0 -> TripVerdict.SKIP

            netDollarsPerHour < (minDollarsPerHour * MARGINAL_THRESHOLD) -> TripVerdict.SKIP
            dollarsPerMile < (minDollarsPerMile * MARGINAL_THRESHOLD) -> TripVerdict.SKIP

            netDollarsPerHour >= minDollarsPerHour && dollarsPerMile >= minDollarsPerMile -> TripVerdict.TAKE

            else -> TripVerdict.MARGINAL
        }

        val reasoning = buildString {
            append("${"$%.2f".format(netDollarsPerHour)}/hr")
            append(" • ${"$%.2f".format(dollarsPerMile)}/mi")
            append(" • Net ${"$%.2f".format(netPay)}")
            append(" • Gas ${"$%.2f".format(gasCost)}")
            if (adjustedMinutes != offer.estimatedMinutes) {
                append(" • ~${adjustedMinutes}min (adj)")
            }
        }

        return TripEvaluation(
            offer = offer,
            dollarsPerHour = dollarsPerHour,
            dollarsPerMile = dollarsPerMile,
            gasCost = gasCost,
            netPay = netPay,
            netDollarsPerHour = netDollarsPerHour,
            verdict = verdict,
            reasoning = reasoning,
            warnings = warnings
        )
    }
}
