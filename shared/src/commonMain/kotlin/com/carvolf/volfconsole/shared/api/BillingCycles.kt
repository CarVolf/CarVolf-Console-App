package com.carvolf.volfconsole.shared.api

/*
 * Billing cycles, as the web's features/subscription/rules.ts. A plan is sold on one cycle; null means monthly and
 * yearly, which only plans made before 24 Dec 2026 have. Infinite is for CarVolf's own use: free, no trial, no expiry,
 * and garages never see it.
 */
object BillingCycles {
    const val MONTHLY = "monthly"
    const val YEARLY = "yearly"
    const val INFINITE = "infinite"

    /** What a plan can be sold on. */
    val all = listOf(MONTHLY, YEARLY, INFINITE)

    /**
     * The form's choices, infinite always last. [both] adds monthly and yearly together (null), which a plan made before
     * 24 Dec 2026 keeps until one cycle is chosen.
     */
    fun choices(both: Boolean): List<String?> = listOf(MONTHLY, YEARLY) + (if (both) listOf(null) else emptyList()) + INFINITE

    /** Infinite is the symbol ∞ in lists, badges and facts; say [spoken] to a screen reader. Sentences use the word. */
    fun label(cycle: String?) = when (cycle) {
        null -> "Monthly and Yearly"
        INFINITE -> "∞"
        else -> cycle.replaceFirstChar(Char::uppercase)
    }

    /** What a screen reader says for a [label] that is a symbol; null when the label reads as it is. */
    fun spoken(cycle: String?) = if (cycle == INFINITE) "Infinite" else null

    /** Whether a plan with this [billingCycle] is sold on [cycle]. */
    fun offers(billingCycle: String?, cycle: String) = if (billingCycle == null) cycle != INFINITE else billingCycle == cycle

    /** An infinite subscription's period end is stored as 9999-12-31: show it as no expiry. */
    fun neverEnds(periodEnd: String) = periodEnd.startsWith("9999-")

    /** Asks before a plan's new cycle moves [garages] garages on it, in the web's words (plan-dialog.tsx). */
    fun moveTitle(garages: Int, to: String?) =
        "Move $garages ${if (garages == 1) "garage" else "garages"} to ${spoken(to) ?: label(to)} billing?"

    /** What the move does to them, then who they are: the first five by name. */
    fun moveDescription(garages: List<String>, from: String?, to: String?): String {
        val effect = when {
            to == INFINITE -> "They keep this plan free, with no expiry. Any trial, agreed price or renewal date no longer applies."
            from == INFINITE -> "They stay on this plan. A paid period starts today at the new price."
            else -> "They stay on this plan and keep their current end date. The new price replaces any agreed price."
        }
        val more = if (garages.size > 5) " and ${garages.size - 5} more" else ""
        return "$effect\n\n${garages.take(5).joinToString(", ")}$more"
    }
}

/**
 * The form without what its cycle has no use for, as the server saves it: the price of a cycle the plan isn't sold on,
 * and an infinite plan's trial and visibility. A value typed before the cycle was changed is not sent.
 */
fun PlanInput.forItsCycle(): PlanInput {
    val infinite = billingCycle == BillingCycles.INFINITE
    return copy(
        priceMonthly = if (BillingCycles.offers(billingCycle, BillingCycles.MONTHLY)) priceMonthly else "",
        priceYearly = if (BillingCycles.offers(billingCycle, BillingCycles.YEARLY)) priceYearly else "",
        trialDays = if (infinite) "0" else trialDays,
        isPopular = isPopular && !infinite,
        isPublic = isPublic && !infinite,
    )
}
