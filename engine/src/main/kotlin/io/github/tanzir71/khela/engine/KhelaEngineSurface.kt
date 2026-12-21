// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.engine

import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.PixelCopy
import android.widget.FrameLayout
import androidx.lifecycle.LifecycleOwner
import com.swordfish.libretrodroid.GLRetroView
import com.swordfish.libretrodroid.GLRetroViewData
import io.github.tanzir71.khela.contracts.EngineSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.coroutines.resume

/**
 * Host view implementing [EngineSurface] backed by LibretroDroid's [GLRetroView].
 */
class KhelaEngineSurface @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr), EngineSurface {

    internal var retroView: GLRetroView? = null
        private set

    private var boundLifecycleOwner: LifecycleOwner? = null

    fun attachRetroView(
        data: GLRetroViewData,
        lifecycleOwner: LifecycleOwner,
    ): GLRetroView {
        detachRetroView()
        val view = GLRetroView(context, data)
        val params = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        addView(view, params)
        lifecycleOwner.lifecycle.addObserver(view)
        retroView = view
        boundLifecycleOwner = lifecycleOwner
        return view
    }

    fun detachRetroView() {
        val view = retroView ?: return
        boundLifecycleOwner?.lifecycle?.removeObserver(view)
        removeView(view)
        retroView = null
        boundLifecycleOwner = null
    }

    suspend fun captureFramePng(maxWidth: Int = 320): ByteArray? {
        val view = retroView ?: return null
        val w = view.width
        val h = view.height
        if (w <= 0 || h <= 0) return null

        val targetW = if (maxWidth in 1 until w) maxWidth else w
        val targetH = ((h.toLong() * targetW) / w).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)

        val success = suspendCancellableCoroutine { cont ->
            try {
                PixelCopy.request(
                    view,
                    bitmap,
                    { copyResult ->
                        if (cont.isActive) {
                            cont.resume(copyResult == PixelCopy.SUCCESS)
                        }
                    },
                    Handler(Looper.getMainLooper()),
                )
            } catch (_: IllegalArgumentException) {
                if (cont.isActive) cont.resume(false)
            }
        }

        if (!success) {
            bitmap.recycle()
            return null
        }

        return withContext(Dispatchers.IO) {
            try {
                ByteArrayOutputStream().use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
                    out.toByteArray()
                }
            } finally {
                bitmap.recycle()
            }
        }
    }
}
