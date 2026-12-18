package com.carvolf.volfconsole.app.master

import androidx.compose.ui.graphics.vector.ImageVector
import com.carvolf.volfconsole.app.ghostm.GmIcons

/** The web's master groups, the top row of tabs on Master Data. */
enum class MasterGroup(val title: String, val icon: ImageVector) {
    Vehicles("Vehicles", GmIcons.Car),
    Services("Services", GmIcons.Wrench),
    Parts("Parts", GmIcons.Package),
    Locations("Locations", GmIcons.MapPin),
}

/**
 * The master lists the app shows, as the web's /admin/master pages, each under its [group] with a short [tab] label for
 * the second row of tabs. [path] is the API route group (/master/{path}/search) and [kind] the list within it; [area] is
 * the console area that opens it. Service categories and facilities come together from /master/services; single
 * services have no console endpoint yet ([connected] false).
 */
enum class MasterList(
    val title: String,
    val tab: String,
    val description: String,
    val group: MasterGroup,
    val area: String,
    val path: String,
    val kind: String,
    val icon: ImageVector,
    val connected: Boolean = true,
) {
    Makes("Makes", "Makes", "Vehicle makes and their segment.", MasterGroup.Vehicles, "vehicle_master", "vehicles", "makes", GmIcons.Car),
    Models("Models", "Models", "Models under each make.", MasterGroup.Vehicles, "vehicle_master", "vehicles", "models", GmIcons.Car),
    Variants("Variants", "Variants", "Fuel, transmission and engine for each model.", MasterGroup.Vehicles, "vehicle_master", "vehicles", "variants", GmIcons.Car),
    ServiceCategories("Service Categories", "Categories", "Service categories, with the services under each.", MasterGroup.Services, "service_master", "services", "categories", GmIcons.Wrench),
    Services("Services", "Services", "Services offered across garages, with their default price and time.", MasterGroup.Services, "service_master", "services", "services", GmIcons.Wrench, connected = false),
    Facilities("Facilities", "Facilities", "Facilities garages can list on their branches.", MasterGroup.Services, "service_master", "services", "facilities", GmIcons.Wrench),
    PartCategories("Part Categories", "Categories", "HSN code and GST rate for each category.", MasterGroup.Parts, "parts_master", "parts", "categories", GmIcons.Package),
    PartBrands("Part Brands", "Brands", "OEM and aftermarket brands.", MasterGroup.Parts, "parts_master", "parts", "brands", GmIcons.Package),
    Inventory("Inventory Master", "Inventory", "Parts garages can add from CarVolf's catalogue.", MasterGroup.Parts, "parts_master", "parts", "inventory", GmIcons.Package),
    States("States", "States", "States and union territories, with GST codes.", MasterGroup.Locations, "locations", "locations", "states", GmIcons.MapPin),
    Cities("Cities", "Cities", "Cities under each state.", MasterGroup.Locations, "locations", "locations", "cities", GmIcons.MapPin),
    ;

    fun openTo(granted: List<String>?) = granted == null || area in granted

    /**
     * States, cities, part categories and part brands can be added and edited in the app; deleting them is Super Admin
     * only (the server checks). The other lists are read only for now.
     */
    val editable get() = this == States || this == Cities || this == PartCategories || this == PartBrands

    /** What one row is, for the Add button (the FAB) and Delete. */
    val noun: String
        get() = when (this) {
            Makes -> "Make"
            Models -> "Model"
            Variants -> "Variant"
            ServiceCategories -> "Category"
            Services -> "Service"
            Facilities -> "Facility"
            PartCategories -> "Category"
            PartBrands -> "Brand"
            Inventory -> "Item"
            States -> "State"
            Cities -> "City"
        }
}
