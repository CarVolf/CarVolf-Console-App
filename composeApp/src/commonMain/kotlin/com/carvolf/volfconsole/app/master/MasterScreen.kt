package com.carvolf.volfconsole.app.master

import com.carvolf.volfconsole.app.ghostm.GmIcons
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.carvolf.volfconsole.app.ghostm.components.GmTab
import com.carvolf.volfconsole.app.ghostm.components.GmTabs
import com.carvolf.volfconsole.app.ghostm.components.TabStyle
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing

/**
 * The Master Data tab, laid out as the web's master pages: the groups the admin's areas open ([MasterGroup]) as the top
 * row of tabs, and that group's lists ([MasterList.tab]) as a second, segmented row, with the list under it. Lists the
 * app can add to ([MasterList.editable]) carry the Add FAB. Each group remembers its list, and each list its search and
 * scroll, while you switch.
 */
@Composable
fun MasterScreen(areas: List<String>?, superAdmin: Boolean = false) {
    val groups = MasterGroup.entries.associateWith { g -> MasterList.entries.filter { it.group == g && it.openTo(areas) } }.filterValues { it.isNotEmpty() }
    if (groups.isEmpty()) return
    var groupName by rememberSaveable { mutableStateOf(groups.keys.first().name) }
    val group = groups.keys.firstOrNull { it.name == groupName } ?: groups.keys.first()
    val states = rememberSaveableStateHolder()
    Column(Modifier.fillMaxSize()) {
        GmTabs(groups.keys.map { GmTab(it.title, icon = it.icon) }, groups.keys.indexOf(group), onSelect = { groupName = groups.keys.elementAt(it).name })
        states.SaveableStateProvider("group:${group.name}") {
            val lists = groups.getValue(group)
            var listName by rememberSaveable { mutableStateOf(lists.first().name) }
            val list = lists.firstOrNull { it.name == listName } ?: lists.first()
            if (lists.size > 1) {
                GmTabs(
                    lists.map { GmTab(it.tab) },
                    lists.indexOf(list),
                    onSelect = { listName = lists[it].name },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = GmSpacing.page).padding(top = GmSpacing.md),
                    style = TabStyle.Segmented,
                )
            }
            // Prefixed keys: a group and a list can share a name (Services).
            states.SaveableStateProvider("list:${list.name}") {
                when (list) {
                    MasterList.ServiceCategories, MasterList.Facilities -> ServicesMasterContent(list)
                    else -> MasterListContent(list, superAdmin = superAdmin)
                }
            }
        }
    }
}
