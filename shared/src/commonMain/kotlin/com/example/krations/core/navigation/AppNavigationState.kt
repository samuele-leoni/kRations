package com.example.krations.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList

/**
 * the navigation of the app as one back stack per section: every tab keeps its own history, so
 * leaving a section and coming back finds the routes that were opened on it
 * @param sectionRoots the first route of every section
 * @param selectedSectionState the section the user is looking at, held by the caller because that is
 * what survives a recreation of the screen
 */
class AppNavigationState(
    sectionRoots: Map<NavSection, AppRoute>,
    selectedSectionState: MutableState<NavSection>,
) {
    // one stack per section, each one starting from the root route of that section
    private val stacks: Map<NavSection, SnapshotStateList<AppRoute>> =
        sectionRoots.mapValues { (_, root) -> mutableStateListOf(root) }

    private var selectedSection by selectedSectionState

    /**
     * the stack of the section that is selected right now, the one that is drawn and the one
     * [push] and [pop] work on
     */
    val backStack: SnapshotStateList<AppRoute>
        get() = stacks.getValue(selectedSection)

    /**
     * shows another section, leaving the history of both sections untouched
     * @param section the section the user picked
     */
    fun select(section: NavSection) {
        selectedSection = section
    }

    /**
     * opens a route on top of the stack of the selected section
     * @param route the route to show
     */
    fun push(route: AppRoute) {
        backStack.add(route)
    }

    /**
     * closes the route on top of the stack of the selected section, and does nothing when that
     * stack is already at its root
     */
    fun pop() {
        backStack.removeLastOrNull()
    }
}

/**
 * the navigation state, remembered for this composition: the section the user is on is kept across
 * recreations of the screen, the stacks are not, so a route opened on top of a section is closed
 * when the screen is recreated
 */
@Composable
fun rememberAppNavigationState(): AppNavigationState {
    val selectedSection = rememberSaveable { mutableStateOf(NavSection.Home) }

    return remember {
        AppNavigationState(
            sectionRoots = NavSection.entries.associateWith { section -> section.rootRoute },
            selectedSectionState = selectedSection,
        )
    }
}
