package com.carvolf.volfconsole.app.ghostm.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription

/** Has a screen reader say [spoken] instead of the text drawn, for a symbol such as ∞. Null reads the text as it is. */
fun Modifier.spokenAs(spoken: String?): Modifier = if (spoken == null) this else clearAndSetSemantics { contentDescription = spoken }
