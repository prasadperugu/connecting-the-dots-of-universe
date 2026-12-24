package dev.prasad.ctdou.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import dev.prasad.ctdou.ui.author.AuthorRoute
import dev.prasad.ctdou.ui.component.FloatingBottomNav
import dev.prasad.ctdou.ui.component.HubTab
import dev.prasad.ctdou.ui.studio.CanvasStudioRoute
import dev.prasad.ctdou.ui.studio.CanvasStudioViewModel
import dev.prasad.ctdou.ui.studio.UnsavedDraftDialog
import dev.prasad.ctdou.ui.theme.ObsidianBg
import dev.prasad.ctdou.ui.universe.UniverseRoute

/**
 * 3-tab root shell with a floating cosmic bottom nav and unified Predictive Back handling:
 * - Studio with unsaved changes -> prompts Save / Discard / Keep Editing (for both Back & tab switch)
 * - Prasad or Studio (no unsaved draft) -> switches back to Cosmos tab
 * - Cosmos -> lets the system exit the app normally
 */
@Composable
fun MainHubScreen(
    selectedTab: HubTab,
    onTabSelected: (HubTab) -> Unit,
    onPostSelected: (String) -> Unit,
    onAuthorArticleSelected: (String) -> Unit,
    onCreatePostClicked: () -> Unit,
    onFavoritesClicked: () -> Unit,
    studioViewModel: CanvasStudioViewModel = hiltViewModel()
) {
    val studioState by studioViewModel.uiState.collectAsStateWithLifecycle()
    var pendingTargetTab by rememberSaveable { mutableStateOf<HubTab?>(null) }

    val handleTabChange: (HubTab) -> Unit = { target ->
        if (selectedTab == HubTab.STUDIO && target != HubTab.STUDIO && studioState.hasUnsavedChanges) {
            pendingTargetTab = target
        } else {
            onTabSelected(target)
        }
    }

    // Single unified NavigationBackHandler (1:1 with NavigationEventState)
    val navigationState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    NavigationBackHandler(
        state = navigationState,
        isBackEnabled = selectedTab != HubTab.COSMOS,
        onBackCompleted = {
            if (selectedTab == HubTab.STUDIO && studioState.hasUnsavedChanges) {
                pendingTargetTab = HubTab.COSMOS
            } else {
                onTabSelected(HubTab.COSMOS)
            }
        }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        when (selectedTab) {
            HubTab.COSMOS -> UniverseRoute(
                onPostSelected = onPostSelected,
                onCreatePostClicked = onCreatePostClicked,
                onFavoritesClicked = onFavoritesClicked
            )

            HubTab.AUTHOR -> AuthorRoute(
                onArticleSelected = onAuthorArticleSelected,
                onFavoritesClicked = onFavoritesClicked
            )

            HubTab.STUDIO -> CanvasStudioRoute(
                onFavoritesClicked = onFavoritesClicked,
                viewModel = studioViewModel
            )
        }

        FloatingBottomNav(
            selectedTab = selectedTab,
            onTabSelected = handleTabChange,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    val target = pendingTargetTab
    if (target != null) {
        UnsavedDraftDialog(
            onSaveAndLeave = {
                studioViewModel.saveCurrent {
                    pendingTargetTab = null
                    onTabSelected(target)
                }
            },
            onDiscardAndLeave = {
                studioViewModel.discardChanges()
                pendingTargetTab = null
                onTabSelected(target)
            },
            onKeepEditing = {
                pendingTargetTab = null
            }
        )
    }
}
