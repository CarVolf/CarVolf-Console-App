package com.carvolf.volfconsole.app.sections

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.carvolf.volfconsole.app.ghostm.components.GmEmptyState
import com.carvolf.volfconsole.app.ghostm.components.GmTopBar

/**
 * A console area without real screens here: one that has no mobile API yet, or any area in the debug demo (no
 * session). It says so plainly rather than showing sample data that could be mistaken for real garages or plans.
 * [onBack] is set when the area opens from Account rather than the bottom navigation.
 */
@Composable
fun SectionScreen(section: ConsoleSection, onBack: (() -> Unit)? = null) {
    Column(Modifier.fillMaxSize()) {
        if (onBack != null) GmTopBar(section.title, onBack = onBack)
        if (section.connected) {
            GmEmptyState(title = "Sign In to See ${section.title}", message = "${section.description} The demo has no session, so it shows no data.", icon = section.icon)
        } else {
            GmEmptyState(
                title = "Not Connected Yet",
                message = "${section.description} This needs the console's mobile API; until then use volfconsole.carvolf.com/admin/${section.webPath}.",
                icon = section.icon,
            )
        }
    }
}
