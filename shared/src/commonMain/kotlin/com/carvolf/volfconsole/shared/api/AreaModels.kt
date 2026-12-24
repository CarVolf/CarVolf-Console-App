package com.carvolf.volfconsole.shared.api

import kotlinx.serialization.Serializable

// Plans (GET /plans, POST /plans/subscriptions/search). Money is in paise; a null price is "contact sales" and a
// null limit is unlimited.

@Serializable
data class PlanItem(
    val id: String,
    val code: String,
    val name: String,
    val description: String? = null,
    /** The one cycle it is sold on ([BillingCycles]); null means monthly and yearly, or an older server. */
    val billingCycle: String? = null,
    val priceMonthly: Long? = null,
    val priceYearly: Long? = null,
    val maxBranches: Int? = null,
    val maxStaff: Int? = null,
    val maxVehiclesPerMonth: Int? = null,
    val trialDays: Int = 0,
    val isPopular: Boolean = false,
    val isPublic: Boolean = true,
    val isActive: Boolean = true,
    val liveGarages: Int = 0,
    /** For the edit form. Older servers leave these out. */
    val sortOrder: Int = 0,
    /** Garages have used the plan, so its code can't change. */
    val everUsed: Boolean = false,
    /** The add-ons the plan offers; null from an older server, and then an edit leaves them as they are. */
    val addonIds: List<String>? = null,
)

@Serializable
data class AddonItem(val id: String, val code: String, val name: String, val unit: String, val price: Long, val isActive: Boolean = true, val garages: Int = 0)

/**
 * A plan to create or save (POST /plans, PUT /plans/{id}), as the web's plan form sends it: prices in rupees and limits
 * as text, "" for contact sales (prices) or unlimited (limits); the server's schema parses and checks them. [addonIds]
 * null keeps a plan's add-ons (a new plan gets every active one). [billingCycle] null keeps a plan's cycle; a new plan
 * without one is refused.
 */
@Serializable
data class PlanInput(
    val code: String,
    val name: String,
    val description: String,
    val billingCycle: String? = null,
    val priceMonthly: String,
    val priceYearly: String,
    val maxBranches: String,
    val maxStaff: String,
    val maxVehiclesPerMonth: String,
    val trialDays: String,
    val sortOrder: String,
    val isPopular: Boolean,
    val isPublic: Boolean,
    val isActive: Boolean,
    val addonIds: List<String>? = null,
    /** True once the admin has confirmed moving the garages the server named ([MOVE_GARAGES]). Left out until then. */
    val moveGarages: Boolean? = null,
)

/** The field a plan edit is refused on when its new billing cycle would move garages: one entry per garage, its name. */
const val MOVE_GARAGES = "moveGarages"

/** An add-on to create or save (POST /plans/addons, PUT /plans/addons/{id}). [price] is rupees as text. */
@Serializable
data class AddonInput(val code: String, val name: String, val unit: String, val price: String, val isActive: Boolean)

/** Rupees for a form field from paise, as the web's paiseToInput: "2999", "2999.50", or "" for none. */
fun paiseToRupeeInput(paise: Long?): String {
    if (paise == null) return ""
    if (paise % 100 == 0L) return (paise / 100).toString()
    return "${paise / 100}.${(paise % 100).toString().padStart(2, '0')}"
}

@Serializable
data class SubscriptionTotals(val live: Int = 0, val trialing: Int = 0, val pastDue: Int = 0, val mrr: Long = 0, val unpriced: Int = 0)

@Serializable
data class PlansOverview(val plans: List<PlanItem> = emptyList(), val addons: List<AddonItem> = emptyList(), val totals: SubscriptionTotals = SubscriptionTotals())

/** [status]: live, trialing, active, past_due, cancelled, expired or all. [query] matches garage name or code. */
@Serializable
data class SubscriptionSearch(
    @kotlinx.serialization.SerialName("q") val query: String? = null,
    val status: String = "all",
    val page: Int = 1,
    val limit: Int = 25,
)

@Serializable
data class SubscriptionRow(
    val id: String,
    val garage: ApprovalGarage,
    val planName: String,
    val cycle: String,
    val status: String,
    val mrr: Long? = null,
    val periodEnd: String,
    val trialEndsAt: String? = null,
    val seatsUsed: Int = 0,
    val maxStaff: Int? = null,
    /** Live, but the trial or period end has passed and no renewal is recorded. */
    val lapsed: Boolean = false,
)

@Serializable
data class SubscriptionPage(val items: List<SubscriptionRow> = emptyList(), val page: Int = 1, val limit: Int = 25, val total: Int = 0)

// Features (GET /features, GET /features/garages/{id}).

/**
 * [group] and [groupLabel]: the module's side menu group (Operations, Service Operations, ...), as the web's Garage
 * Features page groups them. Null from a server older than groups.
 */
@Serializable
data class FeatureModule(
    val key: String,
    val label: String,
    val on: Int = 0,
    val overridden: Int = 0,
    val group: String? = null,
    val groupLabel: String? = null,
)

@Serializable
data class FeaturesOverview(val garages: Int = 0, val modules: List<FeatureModule> = emptyList())

@Serializable
data class FeatureOverride(val enabled: Boolean, val reason: String? = null, val updatedAt: String)

@Serializable
data class GarageFeatureModule(
    val key: String,
    val label: String,
    val alwaysOn: Boolean = false,
    val planDefault: Boolean = false,
    val override: FeatureOverride? = null,
    val effective: Boolean = false,
    val group: String? = null,
    val groupLabel: String? = null,
)

/** One category of feature modules; [label] is null when the server sent no groups (one untitled list). */
data class FeatureGroup<T>(val label: String?, val modules: List<T>)

/** Modules in their categories, in the order the server sends them; a category's modules stay together. */
fun <T> featureGroups(modules: List<T>, label: (T) -> String?): List<FeatureGroup<T>> =
    modules.groupBy(label).map { (name, list) -> FeatureGroup(name, list) }

@Serializable
data class FeatureGarage(val id: String, val name: String, val code: String, val status: String)

@Serializable
data class FeaturePlan(val id: String, val name: String)

@Serializable
data class GarageFeatures(val garage: FeatureGarage, val plan: FeaturePlan? = null, val modules: List<GarageFeatureModule> = emptyList())

// Console users (POST /admins/search). No contact or sign-in details: the server leaves them out.

@Serializable
data class AdminSearch(
    @kotlinx.serialization.SerialName("q") val query: String? = null,
    val page: Int = 1,
    val limit: Int = 25,
    val withSummary: Boolean = false,
)

@Serializable
data class AdminRow(
    val id: String,
    val name: String,
    /** super_admin or admin. */
    val role: String,
    val areas: List<String> = emptyList(),
    val department: String? = null,
    val status: String,
    val invitedByName: String? = null,
    val createdAt: String,
    /** The console role an Admin's areas follow; null when ticked one by one. Older servers leave it out. */
    val platformRoleId: String? = null,
    /** The signed-in admin's own row: their role and access can't change here. */
    val isSelf: Boolean = false,
)

/**
 * A change of console access (PATCH /admins/{id}): [role] super_admin or admin; an Admin follows [platformRoleId] (""
 * for none) or has the [areas] ticked. The person's name and personal details stay as they are.
 */
@Serializable
data class AdminAccessInput(val role: String, val areas: List<String>, val platformRoleId: String)

/** POST /admins/{id}/status: active or disabled. */
@Serializable
data class AdminStatusChange(val status: String)

/** POST /admins/{id}/reset-two-factor: why, 5 to 500 characters, logged. */
@Serializable
data class TwoFactorReset(val reason: String)

/** A console role (Console Settings → Roles): the areas an Admin on it opens. */
@Serializable
data class ConsoleRole(val id: String, val name: String, val areas: List<String> = emptyList())

@Serializable
data class AdminOptions(val roles: List<ConsoleRole> = emptyList())

@Serializable
data class AdminStats(val total: Int = 0, val superAdmins: Int = 0, val admins: Int = 0, val invited: Int = 0)

@Serializable
data class AdminPage(val items: List<AdminRow> = emptyList(), val page: Int = 1, val limit: Int = 25, val total: Int = 0, val stats: AdminStats? = null)

// Branding (GET /branding).

@Serializable
data class BrandingSettings(val showOnDocuments: Boolean = true, val showOnPublicPages: Boolean = true, val variant: String = "", val text: String = "")

@Serializable
data class Branding(val settings: BrandingSettings = BrandingSettings(), val updatedAt: String? = null, val assets: Map<String, String> = emptyMap())

// Master data (POST /master/{locations|vehicles|parts}/search, GET /master/services). Rows arrive ready to show.

@Serializable
data class MasterSearch(
    val kind: String,
    @kotlinx.serialization.SerialName("q") val query: String? = null,
    val page: Int = 1,
    val limit: Int = 25,
    val withSummary: Boolean = false,
)

/** [values]: the row's raw fields for an edit form, in the areas the app can edit (states, cities). */
@Serializable
data class MasterRow(
    val id: String,
    val name: String,
    val detail: String? = null,
    val meta: String? = null,
    val status: String? = null,
    val values: Map<String, kotlinx.serialization.json.JsonPrimitive>? = null,
)

// Locations writes (POST/PUT/DELETE /master/locations/{states,cities}[/{id}]). The server's schema checks every field.

@Serializable
data class StateInput(val name: String, val code: String, val gstCode: String, val isUnionTerritory: Boolean)

@Serializable
data class CityInput(val stateId: String, val name: String)

// Parts writes (POST/PUT/DELETE /master/parts/{categories,brands}[/{id}]). The server's schema checks every field.

/**
 * A part category. [hsnCode] is 4 to 8 digits or "" for none. [defaultTaxRate] is the GST rate in basis points as a
 * string ("1800" is 18%), or "" for none: the server's schema reads strings, and turns "" into no value.
 */
@Serializable
data class PartCategoryInput(val name: String, val hsnCode: String, val defaultTaxRate: String)

@Serializable
data class PartBrandInput(val name: String, val isOem: Boolean)

/** A state in the city form's picker (GET /master/locations/states). */
@Serializable
data class StateOption(val id: String, val name: String)

@Serializable
internal data class StateOptions(val items: List<StateOption> = emptyList())

@Serializable
data class MasterStat(val label: String, val value: Int)

@Serializable
data class MasterPage(val items: List<MasterRow> = emptyList(), val page: Int = 1, val limit: Int = 25, val total: Int = 0, val stats: List<MasterStat>? = null)

@Serializable
data class ServicesMaster(val categories: List<MasterRow> = emptyList(), val facilities: List<MasterRow> = emptyList())
