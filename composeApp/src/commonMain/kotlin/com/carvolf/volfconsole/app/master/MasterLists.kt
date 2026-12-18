package com.carvolf.volfconsole.app.master

import androidx.compose.ui.graphics.vector.ImageVector
import com.carvolf.volfconsole.app.ghostm.GmIcons

/**
 * The master lists the app shows, as the web's /admin/master pages. [path] is the API route group
 * (/master/{path}/search) and [kind] the list within it; [area] is the console area that opens it. Services are one
 * screen of their own ([MasterList.Services]).
 */
enum class MasterList(val title: String, val description: String, val group: String, val area: String, val path: String, val kind: String, val icon: ImageVector) {
    Makes("Makes", "Vehicle makes and their segment.", "Vehicles", "vehicle_master", "vehicles", "makes", GmIcons.Car),
    Models("Models", "Models under each make.", "Vehicles", "vehicle_master", "vehicles", "models", GmIcons.Car),
    Variants("Variants", "Fuel, transmission and engine for each model.", "Vehicles", "vehicle_master", "vehicles", "variants", GmIcons.Car),
    Services("Services & Facilities", "Service categories and branch facilities.", "Services", "service_master", "services", "", GmIcons.Wrench),
    PartCategories("Part Categories", "HSN code and GST rate for each category.", "Parts", "parts_master", "parts", "categories", GmIcons.Package),
    PartBrands("Part Brands", "OEM and aftermarket brands.", "Parts", "parts_master", "parts", "brands", GmIcons.Package),
    Inventory("Inventory Master", "Parts garages can add from CarVolf's catalogue.", "Parts", "parts_master", "parts", "inventory", GmIcons.Package),
    States("States", "States and union territories, with GST codes.", "Locations", "locations", "locations", "states", GmIcons.MapPin),
    Cities("Cities", "Cities under each state.", "Locations", "locations", "locations", "cities", GmIcons.MapPin),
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
            Services -> "Service"
            PartCategories -> "Category"
            PartBrands -> "Brand"
            Inventory -> "Item"
            States -> "State"
            Cities -> "City"
        }

    companion object {
        fun byName(name: String) = entries.firstOrNull { it.name == name }
    }
}
