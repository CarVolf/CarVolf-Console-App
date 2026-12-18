package com.carvolf.volfconsole.app.master

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.carvolf.volfconsole.app.ghostm.components.GmTab
import com.carvolf.volfconsole.app.ghostm.components.GmTabs

/**
 * The Master Data tab: one tab per list the admin's areas open, in the web's order, the list itself under it. Lists the
 * app can add to ([MasterList.editable]) carry a FAB; the rest are read only here.
 */
@Composable
fun MasterScreen(areas: List<String>?, superAdmin: Boolean = false) {
    val lists = MasterList.entries.filter { it.openTo(areas) }
    if (lists.isEmpty()) return
    var selectedName by rememberSaveable { mutableStateOf(lists.first().name) }
    val selected = lists.firstOrNull { it.name == selectedName } ?: lists.first()
    Column(Modifier.fillMaxSize()) {
        GmTabs(lists.map { GmTab(it.title) }, lists.indexOf(selected), onSelect = { selectedName = lists[it].name })
        // key: each list keeps its own search, scroll and open form.
        key(selected) {
            when (selected) {
                MasterList.Services -> ServicesMasterContent()
                else -> MasterListContent(selected, superAdmin = superAdmin)
            }
        }
    }
}
