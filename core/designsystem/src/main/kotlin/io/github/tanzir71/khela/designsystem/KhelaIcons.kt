// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lucide-style outline vector icons (24 dp viewBox, stroke 1.75, round caps/joins).
 */
object KhelaIcons {

    private fun outline(
        name: String,
        block: ImageVector.Builder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply(block).build()

    private fun ImageVector.Builder.strokePath(block: PathBuilder.() -> Unit) {
        path(
            fill = null,
            fillAlpha = 1f,
            stroke = SolidColor(Color.White),
            strokeAlpha = 1f,
            strokeLineWidth = 1.75f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathFillType = PathFillType.NonZero,
            pathBuilder = block,
        )
    }

    val Home: ImageVector by lazy {
        outline("Home") {
            strokePath {
                moveTo(3f, 10f); lineTo(12f, 3f); lineTo(21f, 10f)
                moveTo(5f, 9f); lineTo(5f, 20f); lineTo(19f, 20f); lineTo(19f, 9f)
                moveTo(9f, 20f); lineTo(9f, 14f); lineTo(15f, 14f); lineTo(15f, 20f)
            }
        }
    }

    val LayoutGrid: ImageVector by lazy {
        outline("LayoutGrid") {
            strokePath {
                moveTo(4f, 4f); lineTo(10f, 4f); lineTo(10f, 10f); lineTo(4f, 10f); close()
                moveTo(14f, 4f); lineTo(20f, 4f); lineTo(20f, 10f); lineTo(14f, 10f); close()
                moveTo(4f, 14f); lineTo(10f, 14f); lineTo(10f, 20f); lineTo(4f, 20f); close()
                moveTo(14f, 14f); lineTo(20f, 14f); lineTo(20f, 20f); lineTo(14f, 20f); close()
            }
        }
    }

    val Cpu: ImageVector by lazy {
        outline("Cpu") {
            strokePath {
                moveTo(7f, 7f); lineTo(17f, 7f); lineTo(17f, 17f); lineTo(7f, 17f); close()
                moveTo(10f, 10f); lineTo(14f, 10f); lineTo(14f, 14f); lineTo(10f, 14f); close()
                moveTo(9f, 4f); lineTo(9f, 7f); moveTo(15f, 4f); lineTo(15f, 7f)
                moveTo(9f, 17f); lineTo(9f, 20f); moveTo(15f, 17f); lineTo(15f, 20f)
                moveTo(4f, 9f); lineTo(7f, 9f); moveTo(4f, 15f); lineTo(7f, 15f)
                moveTo(17f, 9f); lineTo(20f, 9f); moveTo(17f, 15f); lineTo(20f, 15f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        outline("Settings") {
            strokePath {
                moveTo(12f, 15f)
                arcTo(3f, 3f, 0f, true, true, 12f, 9f)
                arcTo(3f, 3f, 0f, true, true, 12f, 15f)
                moveTo(12f, 3f); lineTo(12f, 5.5f)
                moveTo(12f, 18.5f); lineTo(12f, 21f)
                moveTo(3f, 12f); lineTo(5.5f, 12f)
                moveTo(18.5f, 12f); lineTo(21f, 12f)
                moveTo(5.6f, 5.6f); lineTo(7.4f, 7.4f)
                moveTo(16.6f, 16.6f); lineTo(18.4f, 18.4f)
                moveTo(18.4f, 5.6f); lineTo(16.6f, 7.4f)
                moveTo(7.4f, 16.6f); lineTo(5.6f, 18.4f)
            }
        }
    }

    val Search: ImageVector by lazy {
        outline("Search") {
            strokePath {
                moveTo(11f, 18f)
                arcTo(7f, 7f, 0f, true, true, 11f, 4f)
                arcTo(7f, 7f, 0f, true, true, 11f, 18f)
                moveTo(20f, 20f); lineTo(16.2f, 16.2f)
            }
        }
    }

    val SlidersHorizontal: ImageVector by lazy {
        outline("SlidersHorizontal") {
            strokePath {
                moveTo(4f, 7f); lineTo(10f, 7f); moveTo(14f, 7f); lineTo(20f, 7f)
                moveTo(10f, 5f); lineTo(10f, 9f)
                moveTo(4f, 12f); lineTo(14f, 12f); moveTo(18f, 12f); lineTo(20f, 12f)
                moveTo(14f, 10f); lineTo(14f, 14f)
                moveTo(4f, 17f); lineTo(8f, 17f); moveTo(12f, 17f); lineTo(20f, 17f)
                moveTo(8f, 15f); lineTo(8f, 19f)
            }
        }
    }

    val Gamepad2: ImageVector by lazy {
        outline("Gamepad2") {
            strokePath {
                moveTo(6f, 11f); lineTo(10f, 11f)
                moveTo(8f, 9f); lineTo(8f, 13f)
                moveTo(15f, 12f); lineTo(15.05f, 12f)
                moveTo(18f, 10f); lineTo(18.05f, 10f)
                moveTo(7f, 6f); lineTo(17f, 6f)
                curveTo(19.5f, 6f, 21f, 8f, 21.3f, 10.5f)
                lineTo(22f, 15.5f)
                curveTo(22.2f, 17.4f, 20.8f, 19f, 19f, 19f)
                curveTo(17.7f, 19f, 16.6f, 18.2f, 16f, 17f)
                lineTo(15f, 15f); lineTo(9f, 15f); lineTo(8f, 17f)
                curveTo(7.4f, 18.2f, 6.3f, 19f, 5f, 19f)
                curveTo(3.2f, 19f, 1.8f, 17.4f, 2f, 15.5f)
                lineTo(2.7f, 10.5f)
                curveTo(3f, 8f, 4.5f, 6f, 7f, 6f)
                close()
            }
        }
    }

    val Play: ImageVector by lazy {
        outline("Play") {
            strokePath {
                moveTo(7f, 5f); lineTo(19f, 12f); lineTo(7f, 19f); close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        outline("Pause") {
            strokePath {
                moveTo(7f, 5f); lineTo(10f, 5f); lineTo(10f, 19f); lineTo(7f, 19f); close()
                moveTo(14f, 5f); lineTo(17f, 5f); lineTo(17f, 19f); lineTo(14f, 19f); close()
            }
        }
    }

    val Save: ImageVector by lazy {
        outline("Save") {
            strokePath {
                moveTo(5f, 4f); lineTo(16f, 4f); lineTo(20f, 8f); lineTo(20f, 20f); lineTo(5f, 20f); close()
                moveTo(8f, 4f); lineTo(8f, 9f); lineTo(15f, 9f); lineTo(15f, 4f)
                moveTo(8f, 20f); lineTo(8f, 14f); lineTo(17f, 14f); lineTo(17f, 20f)
            }
        }
    }

    val Folder: ImageVector by lazy {
        outline("Folder") {
            strokePath {
                moveTo(3f, 7f); lineTo(3f, 18f)
                curveTo(3f, 19.1f, 3.9f, 20f, 5f, 20f); lineTo(19f, 20f)
                curveTo(20.1f, 20f, 21f, 19.1f, 21f, 18f); lineTo(21f, 9f)
                curveTo(21f, 7.9f, 20.1f, 7f, 19f, 7f); lineTo(12f, 7f)
                lineTo(10f, 5f); lineTo(5f, 5f)
                curveTo(3.9f, 5f, 3f, 5.9f, 3f, 7f); close()
            }
        }
    }

    val FastForward: ImageVector by lazy {
        outline("FastForward") {
            strokePath {
                moveTo(4f, 6f); lineTo(12f, 12f); lineTo(4f, 18f); close()
                moveTo(13f, 6f); lineTo(21f, 12f); lineTo(13f, 18f); close()
            }
        }
    }

    val Check: ImageVector by lazy {
        outline("Check") {
            strokePath {
                moveTo(5f, 12.5f); lineTo(9.5f, 17f); lineTo(19f, 7.5f)
            }
        }
    }

    val Close: ImageVector by lazy {
        outline("Close") {
            strokePath {
                moveTo(6f, 6f); lineTo(18f, 18f)
                moveTo(18f, 6f); lineTo(6f, 18f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        outline("ChevronRight") {
            strokePath {
                moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        outline("ChevronLeft") {
            strokePath {
                moveTo(15f, 6f); lineTo(9f, 12f); lineTo(15f, 18f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        outline("Plus") {
            strokePath {
                moveTo(12f, 5f); lineTo(12f, 19f)
                moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }
    }

    val Cloud: ImageVector by lazy {
        outline("Cloud") {
            strokePath {
                moveTo(7f, 18f); lineTo(17.5f, 18f)
                curveTo(19.9f, 18f, 21.5f, 16.3f, 21.5f, 14f)
                curveTo(21.5f, 11.9f, 20f, 10.2f, 18f, 10f)
                curveTo(17.3f, 7.1f, 14.8f, 5f, 11.8f, 5f)
                curveTo(8.3f, 5f, 5.5f, 7.8f, 5.5f, 11.2f)
                curveTo(3.8f, 11.7f, 2.5f, 13.2f, 2.5f, 15f)
                curveTo(2.5f, 16.7f, 4.3f, 18f, 7f, 18f); close()
            }
        }
    }

    val Monitor: ImageVector by lazy {
        outline("Monitor") {
            strokePath {
                moveTo(3f, 5f); lineTo(21f, 5f); lineTo(21f, 16f); lineTo(3f, 16f); close()
                moveTo(8f, 20f); lineTo(16f, 20f)
                moveTo(12f, 16f); lineTo(12f, 20f)
            }
        }
    }

    val Volume2: ImageVector by lazy {
        outline("Volume2") {
            strokePath {
                moveTo(4f, 10f); lineTo(8f, 10f); lineTo(13f, 6f); lineTo(13f, 18f); lineTo(8f, 14f); lineTo(4f, 14f); close()
                moveTo(16.5f, 9f); curveTo(17.8f, 10.5f, 17.8f, 13.5f, 16.5f, 15f)
                moveTo(19f, 6.5f); curveTo(21.2f, 9.5f, 21.2f, 14.5f, 19f, 17.5f)
            }
        }
    }

    val History: ImageVector by lazy {
        outline("History") {
            strokePath {
                moveTo(4f, 12f)
                arcTo(8f, 8f, 0f, true, true, 6.3f, 17.7f)
                moveTo(4f, 7f); lineTo(4f, 12f); lineTo(9f, 12f)
                moveTo(12f, 8f); lineTo(12f, 12f); lineTo(15f, 14f)
            }
        }
    }

    val Download: ImageVector by lazy {
        outline("Download") {
            strokePath {
                moveTo(12f, 4f); lineTo(12f, 15f)
                moveTo(7.5f, 10.5f); lineTo(12f, 15f); lineTo(16.5f, 10.5f)
                moveTo(4f, 19f); lineTo(20f, 19f)
            }
        }
    }

    val RefreshCw: ImageVector by lazy {
        outline("RefreshCw") {
            strokePath {
                moveTo(20f, 11f)
                arcTo(8f, 8f, 0f, true, false, 18.2f, 17f)
                moveTo(20f, 5f); lineTo(20f, 11f); lineTo(14f, 11f)
            }
        }
    }

    val Image: ImageVector by lazy {
        outline("Image") {
            strokePath {
                moveTo(4f, 5f); lineTo(20f, 5f); lineTo(20f, 19f); lineTo(4f, 19f); close()
                moveTo(9f, 10f)
                arcTo(1.5f, 1.5f, 0f, true, true, 9f, 7f)
                arcTo(1.5f, 1.5f, 0f, true, true, 9f, 10f)
                moveTo(5f, 17f); lineTo(10f, 12f); lineTo(14f, 16f); lineTo(16.5f, 13.5f); lineTo(20f, 17f)
            }
        }
    }

    val ShieldCheck: ImageVector by lazy {
        outline("ShieldCheck") {
            strokePath {
                moveTo(12f, 3f); lineTo(19f, 6f); lineTo(19f, 12f)
                curveTo(19f, 16.5f, 16f, 19.5f, 12f, 21f)
                curveTo(8f, 19.5f, 5f, 16.5f, 5f, 12f); lineTo(5f, 6f); close()
                moveTo(9f, 12f); lineTo(11f, 14f); lineTo(15f, 10f)
            }
        }
    }

    val LogOut: ImageVector by lazy {
        outline("LogOut") {
            strokePath {
                moveTo(9f, 20f); lineTo(5f, 20f); lineTo(5f, 4f); lineTo(9f, 4f)
                moveTo(15f, 16f); lineTo(20f, 12f); lineTo(15f, 8f)
                moveTo(20f, 12f); lineTo(9f, 12f)
            }
        }
    }

    val Trophy: ImageVector by lazy {
        outline("Trophy") {
            strokePath {
                moveTo(7f, 4f); lineTo(17f, 4f); lineTo(16f, 11f)
                curveTo(15.6f, 13.5f, 14f, 15f, 12f, 15f)
                curveTo(10f, 15f, 8.4f, 13.5f, 8f, 11f); close()
                moveTo(7f, 6f); lineTo(4f, 6f); lineTo(4f, 9f); curveTo(4f, 11f, 5.5f, 12f, 7.5f, 12f)
                moveTo(17f, 6f); lineTo(20f, 6f); lineTo(20f, 9f); curveTo(20f, 11f, 18.5f, 12f, 16.5f, 12f)
                moveTo(12f, 15f); lineTo(12f, 20f); moveTo(8f, 20f); lineTo(16f, 20f)
            }
        }
    }

    val Star: ImageVector by lazy {
        outline("Star") {
            strokePath {
                moveTo(12f, 3f); lineTo(14.8f, 8.7f); lineTo(21f, 9.6f)
                lineTo(16.5f, 14f); lineTo(17.6f, 20.2f); lineTo(12f, 17.2f)
                lineTo(6.4f, 20.2f); lineTo(7.5f, 14f); lineTo(3f, 9.6f)
                lineTo(9.2f, 8.7f); close()
            }
        }
    }

    val AlertCircle: ImageVector by lazy {
        outline("AlertCircle") {
            strokePath {
                moveTo(12f, 21f)
                arcTo(9f, 9f, 0f, true, true, 12f, 3f)
                arcTo(9f, 9f, 0f, true, true, 12f, 21f)
                moveTo(12f, 8f); lineTo(12f, 12.5f)
                moveTo(12f, 16f); lineTo(12.05f, 16f)
            }
        }
    }

    val Ellipsis: ImageVector by lazy {
        outline("Ellipsis") {
            strokePath {
                moveTo(6f, 12f); lineTo(6.05f, 12f)
                moveTo(12f, 12f); lineTo(12.05f, 12f)
                moveTo(18f, 12f); lineTo(18.05f, 12f)
            }
        }
    }

    val Layers: ImageVector by lazy {
        outline("Layers") {
            strokePath {
                moveTo(12f, 3f); lineTo(21f, 8f); lineTo(12f, 13f); lineTo(3f, 8f); close()
                moveTo(3f, 12.5f); lineTo(12f, 17.5f); lineTo(21f, 12.5f)
                moveTo(3f, 16.5f); lineTo(12f, 21.5f); lineTo(21f, 16.5f)
            }
        }
    }
}
