package com.carvolf.volfconsole.app.master

import com.carvolf.volfconsole.app.ghostm.components.LocalGmBottomBarClearance
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.carvolf.volfconsole.app.ghostm.components.GmCard
import com.carvolf.volfconsole.app.ghostm.components.GmDivider
import com.carvolf.volfconsole.app.ghostm.components.GmIconTile
import com.carvolf.volfconsole.app.ghostm.components.GmListRow
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing

/** The Master Data tab: the lists the admin's areas open, grouped as on the web. */
@Composable
fun MasterScreen(areas: List<String>?, onOpen: (MasterList) -> Unit) {
    val groups = MasterList.entries.filter { it.openTo(areas) }.groupBy { it.group }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = GmSpacing.page), contentPadding = PaddingValues(bottom = LocalGmBottomBarClearance.current)) {
        groups.forEach { (group, lists) ->
            item(key = group) {
                GmCard(Modifier.fillMaxWidth().padding(top = GmSpacing.md), title = group, contentPadding = false) {
                    lists.forEachIndexed { i, list ->
                        if (i > 0) GmDivider(inset = true)
                        GmListRow(title = list.title, description = list.description, leading = { GmIconTile(list.icon) }, showChevron = true, onClick = { onOpen(list) })
                    }
                }
            }
        }
        item(key = "end") { Spacer(Modifier.height(GmSpacing.lg)) }
    }
}
