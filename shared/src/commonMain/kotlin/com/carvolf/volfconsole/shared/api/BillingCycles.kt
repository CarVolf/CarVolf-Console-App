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

    /** What a plan can be sold on, in the form's order. */
    val all = listOf(MONTHLY, YEARLY, INFINITE)

    fun label(cycle: String) = cycle.replaceFirstChar(Char::uppercase)

    /** Whether a plan with this [billingCycle] is sold on [cycle]. */
    fun offers(billingCycle: String?, cycle: String) = if (billingCycle == null) cycle != INFINITE else billingCycle == cycle

    /** An infinite subscription's period end is stored as 9999-12-31: show it as no expiry. */
    fun neverEnds(periodEnd: String) = periodEnd.startsWith("9999-")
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
