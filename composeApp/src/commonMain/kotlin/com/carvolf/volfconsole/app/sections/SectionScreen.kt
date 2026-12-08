package com.carvolf.volfconsole.app.sections

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.carvolf.volfconsole.app.ghostm.components.GmEmptyState
import com.carvolf.volfconsole.app.ghostm.components.GmTopBar

/**
 * A console area that has no mobile API yet. It says so plainly rather than showing sample data that could be
 * mistaken for real garages or plans. Each area gets a view model and real screens when its endpoint exists.
 * [onBack] is set when the area opens from Account rather than the bottom navigation.
 */
@Composable
fun SectionScreen(section: ConsoleSection, onBack: (() -> Unit)? = null) {
    Column(Modifier.fillMaxSize()) {
        if (onBack != null) GmTopBar(section.title, onBack = onBack)
        GmEmptyState(
            title = "Not Connected Yet",
            message = "${section.description} This needs the console's mobile API; until then use volfconsole.carvolf.com/admin/${section.webPath}.",
            icon = section.icon,
        )
    }
}
