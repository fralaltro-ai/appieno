package io.github.fralaltro_ai.appieno.ui.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/**
 * Goes back to the first item when [key] changes. Lazy lists with stable item keys otherwise follow
 * the first visible item to its new position. The request runs before the next measure pass, so the
 * list never shows the old position. The applied key is saved: coming back to a tab keeps the scroll.
 */
@Composable
fun ScrollToTopOnChange(key: String, listState: LazyListState) {
    var appliedKey by rememberSaveable { mutableStateOf(key) }
    if (appliedKey != key) {
        SideEffect {
            listState.requestScrollToItem(0)
            appliedKey = key
        }
    }
}
