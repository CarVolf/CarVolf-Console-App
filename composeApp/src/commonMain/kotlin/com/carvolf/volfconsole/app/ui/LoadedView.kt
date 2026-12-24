package com.carvolf.volfconsole.app.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.carvolf.volfconsole.app.ghostm.components.GmErrorState
import com.carvolf.volfconsole.app.ghostm.components.GmLoadingState

/** A [Loadable] on screen: the loading logo, error with Try Again, or [content] with pull to refresh. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> LoadedView(loadable: Loadable<T>, state: Loaded<T>, modifier: Modifier = Modifier, content: @Composable (T) -> Unit) {
    when (state) {
        Loaded.Loading -> GmLoadingState(modifier)
        is Loaded.Failed -> GmErrorState(state.message, onRetry = loadable::load, modifier = modifier)
        is Loaded.Ready -> PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = loadable::load, modifier = modifier.fillMaxSize()) {
            content(state.data)
        }
    }
}
