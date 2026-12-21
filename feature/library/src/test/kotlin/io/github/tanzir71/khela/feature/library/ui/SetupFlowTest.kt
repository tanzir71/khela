// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.library.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.designsystem.KhelaTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w960dp-h540dp-land")
class SetupFlowTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun setupFlowWalksFolderPickToScanToBiosAndCompletes() {
        var finished = false
        var biosImportTapped = false

        composeRule.setContent {
            var state by remember { mutableStateOf(SetupUiState(step = 1)) }
            KhelaTheme {
                SetupScreen(
                    state = state,
                    onChooseFolder = {
                        state = SetupUiState(
                            step = 2,
                            folderLabel = "Internal storage / Games",
                            filesSeen = 42,
                            progress = 1f,
                            isScanning = false,
                            systemsFound = listOf(
                                SetupSystemRow(SystemId.NES, 12),
                                SetupSystemRow(SystemId.PSX, 6, biosRecommended = true),
                            ),
                            biosRows = listOf(
                                SetupBiosRow(SystemId.PSX, "scph5501.bin", verified = false, required = false),
                            ),
                            unmatchedCount = 1,
                        )
                    },
                    onContinue = {
                        if (state.step == 2) {
                            state = state.copy(step = 3)
                        } else {
                            finished = true
                        }
                    },
                    onAddBios = { biosImportTapped = true },
                    onSkipBios = { finished = true },
                )
            }
        }

        // Step 1: Choose folder
        composeRule.onNodeWithText("Point khela at your games").assertIsDisplayed()
        composeRule.onNodeWithTag("setup_choose_folder_btn").performClick()
        composeRule.waitForIdle()

        // Step 2: Scan summary shown
        composeRule.onNodeWithText("Finding your games").assertIsDisplayed()
        composeRule.onNodeWithText("Internal storage / Games").assertIsDisplayed()
        composeRule.onNodeWithText("Nintendo Entertainment System").assertIsDisplayed()
        composeRule.onNodeWithText("Unmatched").assertIsDisplayed()
        composeRule.onNodeWithTag("setup_continue_btn").performClick()
        composeRule.waitForIdle()

        // Step 3: BIOS step shown with real BIOS row
        composeRule.onAllNodesWithText("Check BIOS files").onFirst().assertIsDisplayed()
        composeRule.onNodeWithText("PS1 · scph5501.bin").assertIsDisplayed()
        composeRule.onAllNodesWithText("Add BIOS file").onFirst().performClick()
        assertTrue(biosImportTapped)

        composeRule.onNodeWithTag("setup_finish_btn").performClick()
        assertTrue(finished)
    }
}
