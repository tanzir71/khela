// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import dagger.hilt.android.AndroidEntryPoint
import io.github.tanzir71.khela.engine.KhelaEngineSurface
import io.github.tanzir71.khela.feature.input.GamepadInputRouter
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var gamepadInputRouter: GamepadInputRouter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
        }
        val engineSurface = KhelaEngineSurface(this).apply {
            visibility = View.GONE
        }
        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                KhelaApp(hostSurfaceView = engineSurface)
            }
        }
        root.addView(
            engineSurface,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
                Gravity.CENTER,
            ),
        )
        root.addView(
            composeView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )
        setContentView(root)
    }

    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (gamepadInputRouter.dispatchKeyEvent(event)) return true
        val swapped = gamepadInputRouter.maybeSwapUiKeyEvent(event)
        return super.dispatchKeyEvent(swapped ?: event)
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        if (gamepadInputRouter.dispatchMotionEvent(event)) return true
        return super.dispatchGenericMotionEvent(event)
    }
}
