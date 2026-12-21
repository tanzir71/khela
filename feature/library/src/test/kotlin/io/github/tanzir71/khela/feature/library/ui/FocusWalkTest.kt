// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.library.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import io.github.tanzir71.khela.designsystem.KhelaTheme
import io.github.tanzir71.khela.designsystem.PreviewFakeData
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w960dp-h540dp-land")
class FocusWalkTest {

    @get:Rule
    val composeRule = createComposeRule()

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun homeLandscapeFocusWalkStartsAtResumeAndMovesRight() {
        composeRule.setContent {
            KhelaTheme {
                HomeLandscapeScreen(
                    state = HomeUiState(
                        heroGame = PreviewFakeData.rustmoss,
                        hasPlayHistory = true,
                        recentGames = PreviewFakeData.recentGames,
                        totalGameCount = 214,
                        systemCounts = PreviewFakeData.systemCounts,
                        padConnected = true,
                    ),
                    onSelectTab = {},
                    onResumeGame = {},
                    onOpenSaveStates = {},
                    onOpenDetails = {},
                    onOpenAllGames = {},
                    onSearchClick = {},
                    onControllersClick = {},
                    onChooseFolder = {},
                    clockOverride = "18:24",
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_resume_btn").assertIsFocused()

        composeRule.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_states_btn").assertIsFocused()

        composeRule.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_details_btn").assertIsFocused()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun libraryLandscapeFocusWalkStartsAtFirstCardAndMovesToSecond() {
        composeRule.setContent {
            KhelaTheme {
                LibraryLandscapeScreen(
                    state = LibraryUiState(
                        games = PreviewFakeData.games,
                        totalCount = 14,
                        systemCounts = PreviewFakeData.systemCounts,
                        padConnected = true,
                    ),
                    onSelectTab = {},
                    onSelectSystem = {},
                    onCycleSort = {},
                    onGameClick = {},
                    onSearchClick = {},
                    onControllersClick = {},
                    onChooseFolder = {},
                    clockOverride = "18:24",
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lib_card_0").assertIsFocused()

        composeRule.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lib_card_1").assertIsFocused()
    }
}
