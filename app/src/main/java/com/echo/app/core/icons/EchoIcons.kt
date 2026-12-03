package com.echo.app.core.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Consistent 1.5dp thin-stroke line icon set for Echo.
 * Monochrome only; no emojis or multi-color fills.
 */
object EchoIcons {
    private val StrokeBrush = SolidColor(Color.White)
    private const val StrokeW = 1.5f

    private inline fun lineIcon(
        name: String,
        block: ImageVector.Builder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply(block).build()

    private fun ImageVector.Builder.strokePath(block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit) {
        path(
            fill = null,
            stroke = StrokeBrush,
            strokeLineWidth = StrokeW,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block,
        )
    }

    val Home: ImageVector by lazy {
        lineIcon("EchoHome") {
            strokePath {
                moveTo(3.5f, 10.5f)
                lineTo(12f, 4f)
                lineTo(20.5f, 10.5f)
                moveTo(5.5f, 9.5f)
                verticalLineTo(19f)
                curveTo(5.5f, 19.8f, 6.2f, 20.5f, 7f, 20.5f)
                horizontalLineTo(17f)
                curveTo(17.8f, 20.5f, 18.5f, 19.8f, 18.5f, 19f)
                verticalLineTo(9.5f)
            }
        }
    }

    val Hologram: ImageVector by lazy {
        lineIcon("EchoHologram") {
            strokePath {
                moveTo(12f, 3.5f)
                lineTo(19.5f, 7.75f)
                verticalLineTo(16.25f)
                lineTo(12f, 20.5f)
                lineTo(4.5f, 16.25f)
                verticalLineTo(7.75f)
                close()
                moveTo(12f, 8.5f)
                curveTo(10.07f, 8.5f, 8.5f, 10.07f, 8.5f, 12f)
                curveTo(8.5f, 13.93f, 10.07f, 15.5f, 12f, 15.5f)
                curveTo(13.93f, 15.5f, 15.5f, 13.93f, 15.5f, 12f)
                curveTo(15.5f, 10.07f, 13.93f, 8.5f, 12f, 8.5f)
            }
        }
    }

    val Categories: ImageVector by lazy {
        lineIcon("EchoCategories") {
            strokePath {
                moveTo(4f, 4.5f)
                horizontalLineTo(10f)
                verticalLineTo(10.5f)
                horizontalLineTo(4f)
                close()
                moveTo(14f, 4.5f)
                horizontalLineTo(20f)
                verticalLineTo(10.5f)
                horizontalLineTo(14f)
                close()
                moveTo(4f, 14f)
                horizontalLineTo(10f)
                verticalLineTo(20f)
                horizontalLineTo(4f)
                close()
                moveTo(14f, 14f)
                horizontalLineTo(20f)
                verticalLineTo(20f)
                horizontalLineTo(14f)
                close()
            }
        }
    }

    val Completed: ImageVector by lazy {
        lineIcon("EchoCompleted") {
            strokePath {
                moveTo(12f, 3.5f)
                curveTo(7.3f, 3.5f, 3.5f, 7.3f, 3.5f, 12f)
                curveTo(3.5f, 16.7f, 7.3f, 20.5f, 12f, 20.5f)
                curveTo(16.7f, 20.5f, 20.5f, 16.7f, 20.5f, 12f)
                curveTo(20.5f, 7.3f, 16.7f, 3.5f, 12f, 3.5f)
                moveTo(8.5f, 12.2f)
                lineTo(10.8f, 14.5f)
                lineTo(15.6f, 9.6f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        lineIcon("EchoPlus") {
            strokePath {
                moveTo(12f, 5f)
                verticalLineTo(19f)
                moveTo(5f, 12f)
                horizontalLineTo(19f)
            }
        }
    }

    val Mic: ImageVector by lazy {
        lineIcon("EchoMic") {
            strokePath {
                moveTo(12f, 4f)
                curveTo(10.34f, 4f, 9f, 5.34f, 9f, 7f)
                verticalLineTo(12f)
                curveTo(9f, 13.66f, 10.34f, 15f, 12f, 15f)
                curveTo(13.66f, 15f, 15f, 13.66f, 15f, 12f)
                verticalLineTo(7f)
                curveTo(15f, 5.34f, 13.66f, 4f, 12f, 4f)
                moveTo(6f, 11.5f)
                curveTo(6f, 14.8f, 8.69f, 17.5f, 12f, 17.5f)
                curveTo(15.31f, 17.5f, 18f, 14.8f, 18f, 11.5f)
                moveTo(12f, 17.5f)
                verticalLineTo(20.5f)
                moveTo(9f, 20.5f)
                horizontalLineTo(15f)
            }
        }
    }

    val Send: ImageVector by lazy {
        lineIcon("EchoSend") {
            strokePath {
                moveTo(12f, 19f)
                verticalLineTo(5f)
                moveTo(6.5f, 10.5f)
                lineTo(12f, 5f)
                lineTo(17.5f, 10.5f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        lineIcon("EchoSettings") {
            strokePath {
                moveTo(4f, 7f)
                horizontalLineTo(20f)
                moveTo(4f, 12f)
                horizontalLineTo(20f)
                moveTo(4f, 17f)
                horizontalLineTo(20f)
                moveTo(9f, 5f)
                verticalLineTo(9f)
                moveTo(15f, 10f)
                verticalLineTo(14f)
                moveTo(10f, 15f)
                verticalLineTo(19f)
            }
        }
    }

    val Search: ImageVector by lazy {
        lineIcon("EchoSearch") {
            strokePath {
                moveTo(10.5f, 4.5f)
                curveTo(7.19f, 4.5f, 4.5f, 7.19f, 4.5f, 10.5f)
                curveTo(4.5f, 13.81f, 7.19f, 16.5f, 10.5f, 16.5f)
                curveTo(13.81f, 16.5f, 16.5f, 13.81f, 16.5f, 10.5f)
                curveTo(16.5f, 7.19f, 13.81f, 4.5f, 10.5f, 4.5f)
                moveTo(15f, 15f)
                lineTo(19.5f, 19.5f)
            }
        }
    }

    val Close: ImageVector by lazy {
        lineIcon("EchoClose") {
            strokePath {
                moveTo(6f, 6f)
                lineTo(18f, 18f)
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
        }
    }

    val Check: ImageVector by lazy {
        lineIcon("EchoCheck") {
            strokePath {
                moveTo(5.5f, 12.5f)
                lineTo(10f, 17f)
                lineTo(18.5f, 7.5f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        lineIcon("EchoChevronLeft") {
            strokePath {
                moveTo(15f, 5f)
                lineTo(8f, 12f)
                lineTo(15f, 19f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        lineIcon("EchoChevronDown") {
            strokePath {
                moveTo(6f, 9f)
                lineTo(12f, 15f)
                lineTo(18f, 9f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        lineIcon("EchoChevronRight") {
            strokePath {
                moveTo(9f, 5f)
                lineTo(16f, 12f)
                lineTo(9f, 19f)
            }
        }
    }

    val WaterDrop: ImageVector by lazy {
        lineIcon("EchoWaterDrop") {
            strokePath {
                moveTo(12f, 3.5f)
                curveTo(12f, 3.5f, 6f, 10.2f, 6f, 14.5f)
                curveTo(6f, 17.81f, 8.69f, 20.5f, 12f, 20.5f)
                curveTo(15.31f, 20.5f, 18f, 17.81f, 18f, 14.5f)
                curveTo(18f, 10.2f, 12f, 3.5f, 12f, 3.5f)
            }
        }
    }

    val Calendar: ImageVector by lazy {
        lineIcon("EchoCalendar") {
            strokePath {
                moveTo(4f, 6.5f)
                horizontalLineTo(20f)
                verticalLineTo(19.5f)
                horizontalLineTo(4f)
                close()
                moveTo(4f, 10.5f)
                horizontalLineTo(20f)
                moveTo(8f, 4f)
                verticalLineTo(7f)
                moveTo(16f, 4f)
                verticalLineTo(7f)
            }
        }
    }

    val Bulb: ImageVector by lazy {
        lineIcon("EchoBulb") {
            strokePath {
                moveTo(9f, 17.5f)
                horizontalLineTo(15f)
                moveTo(9.5f, 20f)
                horizontalLineTo(14.5f)
                moveTo(8.5f, 14.5f)
                curveTo(7.2f, 13.3f, 6.5f, 11.7f, 6.5f, 9.8f)
                curveTo(6.5f, 6.76f, 8.96f, 4.3f, 12f, 4.3f)
                curveTo(15.04f, 4.3f, 17.5f, 6.76f, 17.5f, 9.8f)
                curveTo(17.5f, 11.7f, 16.8f, 13.3f, 15.5f, 14.5f)
                verticalLineTo(16f)
                horizontalLineTo(8.5f)
                close()
            }
        }
    }

    val Briefcase: ImageVector by lazy {
        lineIcon("EchoBriefcase") {
            strokePath {
                moveTo(4f, 8f)
                horizontalLineTo(20f)
                verticalLineTo(19f)
                horizontalLineTo(4f)
                close()
                moveTo(9f, 8f)
                verticalLineTo(5.5f)
                horizontalLineTo(15f)
                verticalLineTo(8f)
                moveTo(4f, 12.5f)
                horizontalLineTo(20f)
            }
        }
    }

    val Heart: ImageVector by lazy {
        lineIcon("EchoHeart") {
            strokePath {
                moveTo(12f, 19.5f)
                curveTo(12f, 19.5f, 4.5f, 14.4f, 4.5f, 9.2f)
                curveTo(4.5f, 6.6f, 6.6f, 4.8f, 9f, 4.8f)
                curveTo(10.5f, 4.8f, 11.5f, 5.6f, 12f, 6.6f)
                curveTo(12.5f, 5.6f, 13.5f, 4.8f, 15f, 4.8f)
                curveTo(17.4f, 4.8f, 19.5f, 6.6f, 19.5f, 9.2f)
                curveTo(19.5f, 14.4f, 12f, 19.5f, 12f, 19.5f)
            }
        }
    }

    val Folder: ImageVector by lazy {
        lineIcon("EchoFolder") {
            strokePath {
                moveTo(3.5f, 6f)
                horizontalLineTo(9.5f)
                lineTo(11.5f, 8.5f)
                horizontalLineTo(20.5f)
                verticalLineTo(18.5f)
                horizontalLineTo(3.5f)
                close()
            }
        }
    }

    val Spark: ImageVector by lazy {
        lineIcon("EchoSpark") {
            strokePath {
                moveTo(12f, 3.5f)
                lineTo(13.8f, 10.2f)
                lineTo(20.5f, 12f)
                lineTo(13.8f, 13.8f)
                lineTo(12f, 20.5f)
                lineTo(10.2f, 13.8f)
                lineTo(3.5f, 12f)
                lineTo(10.2f, 10.2f)
                close()
            }
        }
    }

    val Compass: ImageVector by lazy {
        lineIcon("EchoCompass") {
            strokePath {
                moveTo(12f, 3.5f)
                curveTo(7.3f, 3.5f, 3.5f, 7.3f, 3.5f, 12f)
                curveTo(3.5f, 16.7f, 7.3f, 20.5f, 12f, 20.5f)
                curveTo(16.7f, 20.5f, 20.5f, 16.7f, 20.5f, 12f)
                curveTo(20.5f, 7.3f, 16.7f, 3.5f, 12f, 3.5f)
                moveTo(14.8f, 9.2f)
                lineTo(13.2f, 13.2f)
                lineTo(9.2f, 14.8f)
                lineTo(10.8f, 10.8f)
                close()
            }
        }
    }

    val Book: ImageVector by lazy {
        lineIcon("EchoBook") {
            strokePath {
                moveTo(4.5f, 5f)
                horizontalLineTo(10.5f)
                curveTo(11.3f, 5f, 12f, 5.7f, 12f, 6.5f)
                verticalLineTo(19f)
                curveTo(12f, 18.2f, 11.3f, 17.5f, 10.5f, 17.5f)
                horizontalLineTo(4.5f)
                close()
                moveTo(19.5f, 5f)
                horizontalLineTo(13.5f)
                curveTo(12.7f, 5f, 12f, 5.7f, 12f, 6.5f)
                verticalLineTo(19f)
                curveTo(12f, 18.2f, 12.7f, 17.5f, 13.5f, 17.5f)
                horizontalLineTo(19.5f)
                close()
            }
        }
    }

    val More: ImageVector by lazy {
        lineIcon("EchoMore") {
            strokePath {
                moveTo(6f, 12f)
                horizontalLineTo(6.1f)
                moveTo(12f, 12f)
                horizontalLineTo(12.1f)
                moveTo(18f, 12f)
                horizontalLineTo(18.1f)
            }
        }
    }

    val Edit: ImageVector by lazy {
        lineIcon("EchoEdit") {
            strokePath {
                moveTo(4.5f, 19.5f)
                lineTo(5.5f, 15.5f)
                lineTo(15.8f, 5.2f)
                lineTo(18.8f, 8.2f)
                lineTo(8.5f, 18.5f)
                close()
            }
        }
    }

    val Trash: ImageVector by lazy {
        lineIcon("EchoTrash") {
            strokePath {
                moveTo(5f, 7f)
                horizontalLineTo(19f)
                moveTo(9.5f, 7f)
                verticalLineTo(4.5f)
                horizontalLineTo(14.5f)
                verticalLineTo(7f)
                moveTo(7f, 7f)
                verticalLineTo(19.5f)
                horizontalLineTo(17f)
                verticalLineTo(7f)
                moveTo(10f, 10.5f)
                verticalLineTo(16f)
                moveTo(14f, 10.5f)
                verticalLineTo(16f)
            }
        }
    }

    val Restore: ImageVector by lazy {
        lineIcon("EchoRestore") {
            strokePath {
                moveTo(5f, 9f)
                verticalLineTo(4.5f)
                moveTo(5f, 9f)
                horizontalLineTo(9.5f)
                moveTo(5.5f, 9f)
                curveTo(6.9f, 6.4f, 9.6f, 4.8f, 12.6f, 5f)
                curveTo(16.4f, 5.3f, 19.3f, 8.5f, 19.3f, 12.3f)
                curveTo(19.3f, 16.3f, 16f, 19.5f, 12f, 19.5f)
                curveTo(8.7f, 19.5f, 6f, 17.3f, 5.1f, 14.3f)
            }
        }
    }

    val Image: ImageVector by lazy {
        lineIcon("EchoImage") {
            strokePath {
                moveTo(4f, 5.5f)
                horizontalLineTo(20f)
                verticalLineTo(18.5f)
                horizontalLineTo(4f)
                close()
                moveTo(7f, 15.5f)
                lineTo(10.5f, 12f)
                lineTo(13.5f, 14.8f)
                lineTo(16f, 12.5f)
                lineTo(19f, 15.5f)
                moveTo(8.5f, 9.2f)
                horizontalLineTo(8.6f)
            }
        }
    }

    val Bell: ImageVector by lazy {
        lineIcon("EchoBell") {
            strokePath {
                moveTo(6.5f, 16f)
                horizontalLineTo(17.5f)
                lineTo(16.2f, 13.5f)
                verticalLineTo(10f)
                curveTo(16.2f, 7.6f, 14.3f, 5.6f, 12f, 5.6f)
                curveTo(9.7f, 5.6f, 7.8f, 7.6f, 7.8f, 10f)
                verticalLineTo(13.5f)
                close()
                moveTo(10.5f, 18.5f)
                curveTo(10.9f, 19.1f, 11.4f, 19.5f, 12f, 19.5f)
                curveTo(12.6f, 19.5f, 13.1f, 19.1f, 13.5f, 18.5f)
            }
        }
    }

    val Play: ImageVector by lazy {
        lineIcon("EchoPlay") {
            strokePath {
                moveTo(7.5f, 5.5f)
                lineTo(18.5f, 12f)
                lineTo(7.5f, 18.5f)
                close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        lineIcon("EchoPause") {
            strokePath {
                moveTo(8f, 5.5f)
                verticalLineTo(18.5f)
                moveTo(16f, 5.5f)
                verticalLineTo(18.5f)
            }
        }
    }

    val Retry: ImageVector by lazy {
        lineIcon("EchoRetry") {
            strokePath {
                moveTo(19f, 9f)
                verticalLineTo(4.5f)
                moveTo(19f, 9f)
                horizontalLineTo(14.5f)
                moveTo(18.5f, 9f)
                curveTo(17.1f, 6.4f, 14.4f, 4.8f, 11.4f, 5f)
                curveTo(7.6f, 5.3f, 4.7f, 8.5f, 4.7f, 12.3f)
                curveTo(4.7f, 16.3f, 8f, 19.5f, 12f, 19.5f)
                curveTo(15.3f, 19.5f, 18f, 17.3f, 18.9f, 14.3f)
            }
        }
    }

    val AudioWave: ImageVector by lazy {
        lineIcon("EchoAudioWave") {
            strokePath {
                moveTo(4f, 10f)
                verticalLineTo(14f)
                moveTo(8f, 7f)
                verticalLineTo(17f)
                moveTo(12f, 4.5f)
                verticalLineTo(19.5f)
                moveTo(16f, 7.5f)
                verticalLineTo(16.5f)
                moveTo(20f, 10f)
                verticalLineTo(14f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        lineIcon("EchoLock") {
            strokePath {
                moveTo(6f, 10.5f)
                horizontalLineTo(18f)
                verticalLineTo(19.5f)
                horizontalLineTo(6f)
                close()
                moveTo(8.5f, 10.5f)
                verticalLineTo(7.8f)
                curveTo(8.5f, 5.9f, 10.1f, 4.3f, 12f, 4.3f)
                curveTo(13.9f, 4.3f, 15.5f, 5.9f, 15.5f, 7.8f)
                verticalLineTo(10.5f)
            }
        }
    }

    val Chat: ImageVector by lazy {
        lineIcon("EchoChat") {
            strokePath {
                moveTo(4.5f, 6.5f)
                curveTo(4.5f, 5.4f, 5.4f, 4.5f, 6.5f, 4.5f)
                horizontalLineTo(17.5f)
                curveTo(18.6f, 4.5f, 19.5f, 5.4f, 19.5f, 6.5f)
                verticalLineTo(14.5f)
                curveTo(19.5f, 15.6f, 18.6f, 16.5f, 17.5f, 16.5f)
                horizontalLineTo(9.5f)
                lineTo(5.5f, 19.8f)
                verticalLineTo(16.5f)
                curveTo(4.9f, 16.2f, 4.5f, 15.4f, 4.5f, 14.5f)
                close()
                moveTo(8.5f, 9.5f)
                horizontalLineTo(15.5f)
                moveTo(8.5f, 12.5f)
                horizontalLineTo(13f)
            }
        }
    }

    val Pin: ImageVector by lazy {
        lineIcon("EchoPin") {
            strokePath {
                moveTo(9f, 4.5f)
                horizontalLineTo(15f)
                lineTo(14f, 10.5f)
                lineTo(17f, 13.5f)
                verticalLineTo(15f)
                horizontalLineTo(7f)
                verticalLineTo(13.5f)
                lineTo(10f, 10.5f)
                close()
                moveTo(12f, 15f)
                verticalLineTo(20.5f)
            }
        }
    }

    val Share: ImageVector by lazy {
        lineIcon("EchoShare") {
            strokePath {
                moveTo(12f, 14.5f)
                verticalLineTo(4.5f)
                moveTo(8.5f, 8f)
                lineTo(12f, 4.5f)
                lineTo(15.5f, 8f)
                moveTo(6f, 12.5f)
                verticalLineTo(18.5f)
                curveTo(6f, 19.3f, 6.7f, 20f, 7.5f, 20f)
                horizontalLineTo(16.5f)
                curveTo(17.3f, 20f, 18f, 19.3f, 18f, 18.5f)
                verticalLineTo(12.5f)
            }
        }
    }

    val Copy: ImageVector by lazy {
        lineIcon("EchoCopy") {
            strokePath {
                moveTo(8.5f, 8.5f)
                horizontalLineTo(18.5f)
                verticalLineTo(19.5f)
                horizontalLineTo(8.5f)
                close()
                moveTo(5.5f, 15.5f)
                verticalLineTo(5.5f)
                horizontalLineTo(15.5f)
            }
        }
    }

    val CategoryIconOptions: List<Pair<String, ImageVector>> by lazy {
        listOf(
            "calendar" to Calendar,
            "bulb" to Bulb,
            "briefcase" to Briefcase,
            "heart" to Heart,
            "folder" to Folder,
            "spark" to Spark,
            "compass" to Compass,
            "book" to Book,
        )
    }

    fun forCategoryKey(key: String): ImageVector = when (key) {
        "calendar" -> Calendar
        "bulb" -> Bulb
        "briefcase" -> Briefcase
        "heart" -> Heart
        "spark" -> Spark
        "compass" -> Compass
        "book" -> Book
        else -> Folder
    }
}
