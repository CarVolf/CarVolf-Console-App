package com.carvolf.volfconsole.app.branding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.carvolf.volfconsole.app.ghostm.components.GmAlert
import com.carvolf.volfconsole.app.ghostm.components.GmCard
import com.carvolf.volfconsole.app.ghostm.components.GmKeyValue
import com.carvolf.volfconsole.app.ghostm.components.GmPage
import com.carvolf.volfconsole.app.ghostm.components.GmPageColumn
import com.carvolf.volfconsole.app.ghostm.components.GmTopBar
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ui.Loadable
import com.carvolf.volfconsole.app.ui.LoadedView
import com.carvolf.volfconsole.app.ui.formatDate
import com.carvolf.volfconsole.shared.api.ApiClient
import org.koin.compose.viewmodel.koinViewModel

class BrandingViewModel(api: ApiClient) : ViewModel() {
    val data = Loadable(viewModelScope) { api.branding() }

    init {
        data.load()
    }
}

/** The "Powered by CarVolf" seal on garages' documents and public pages. Read only. */
@Composable
fun BrandingScreen(onBack: () -> Unit, viewModel: BrandingViewModel = koinViewModel()) {
    val state by viewModel.data.state.collectAsStateWithLifecycle()
    GmPage(topBar = { GmTopBar("Branding", onBack = onBack) }) { padding ->
        LoadedView(viewModel.data, state, Modifier.padding(padding)) { b ->
            GmPageColumn {
                Column(verticalArrangement = Arrangement.spacedBy(GmSpacing.md)) {
                    GmCard(Modifier.fillMaxWidth(), title = "CarVolf Seal", description = "Shown on garages' documents and public pages.") {
                        Column(verticalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
                            GmKeyValue("Text", b.settings.text)
                            GmKeyValue("Style", b.settings.variant.replace('_', ' ').replaceFirstChar(Char::uppercase))
                            GmKeyValue("On Documents", if (b.settings.showOnDocuments) "Shown" else "Hidden")
                            GmKeyValue("On Public Pages", if (b.settings.showOnPublicPages) "Shown" else "Hidden")
                            GmKeyValue("Last Changed", formatDate(b.updatedAt) ?: "Never")
                        }
                    }
                    GmCard(Modifier.fillMaxWidth(), title = "Brand Images") {
                        GmKeyValue("Custom Images", if (b.assets.isEmpty()) "None: the built-in artwork shows" else "${b.assets.size} set")
                    }
                    GmAlert("Change branding in the CarVolf Console on the web.")
                }
            }
        }
    }
}
