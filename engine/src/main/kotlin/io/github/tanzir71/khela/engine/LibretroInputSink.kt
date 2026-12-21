// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.engine

import android.view.KeyEvent
import com.swordfish.libretrodroid.GLRetroView
import io.github.tanzir71.khela.contracts.AxisSource
import io.github.tanzir71.khela.contracts.InputSink

internal class LibretroInputSink(
    private val retroViewProvider: () -> GLRetroView?,
) : InputSink {

    override fun key(port: Int, keyCode: Int, pressed: Boolean) {
        val action = if (pressed) KeyEvent.ACTION_DOWN else KeyEvent.ACTION_UP
        retroViewProvider()?.sendKeyEvent(action, keyCode, port)
    }

    override fun axis(port: Int, source: AxisSource, x: Float, y: Float) {
        val motionSource = when (source) {
            AxisSource.DPAD -> GLRetroView.MOTION_SOURCE_DPAD
            AxisSource.LEFT_STICK -> GLRetroView.MOTION_SOURCE_ANALOG_LEFT
            AxisSource.RIGHT_STICK -> GLRetroView.MOTION_SOURCE_ANALOG_RIGHT
        }
        retroViewProvider()?.sendMotionEvent(motionSource, x, y, port)
    }
}
