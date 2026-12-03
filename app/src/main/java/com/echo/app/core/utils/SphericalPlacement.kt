package com.echo.app.core.utils

import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float, val y: Float, val z: Float)

/**
 * Deterministic spherical placement adjusted by importance (0.0 - 1.0).
 * High importance memories sit closer to the hologram center; low importance
 * memories settle along the outer shell.
 */
object SphericalPlacement {
    private const val GOLDEN_ANGLE = 2.39996323f // pi * (3 - sqrt(5))

    fun computePosition(seedKey: String, importance: Float): Vec3 {
        val clampedImportance = importance.coerceIn(0f, 1f)
        val hash = seedKey.hashCode().toUInt().toLong()
        val u = ((hash and 0xFFFFL).toFloat() / 65535f).coerceIn(0.02f, 0.98f)
        val v = (((hash ushr 16) and 0xFFFFL).toFloat() / 65535f).coerceIn(0f, 1f)

        val theta = (v * 2f * Math.PI.toFloat()) + (hash % 17L) * GOLDEN_ANGLE
        val phi = acos(1f - 2f * u)

        // High importance = near center (radius ~0.22..0.48); low importance = outer shell (~0.85..1.18)
        val radius = 1.15f - clampedImportance * 0.85f + (((hash % 13L) - 6f) * 0.01f)
        val r = radius.coerceIn(0.18f, 1.25f)

        val sinPhi = sin(phi)
        return Vec3(
            x = r * sinPhi * cos(theta),
            y = r * cos(phi),
            z = r * sinPhi * sin(theta),
        )
    }

    fun distance(a: Vec3, b: Vec3): Float {
        val dx = a.x - b.x
        val dy = a.y - b.y
        val dz = a.z - b.z
        return sqrt(dx * dx + dy * dy + dz * dz)
    }
}
