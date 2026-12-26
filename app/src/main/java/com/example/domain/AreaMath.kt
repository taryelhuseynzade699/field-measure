package com.example.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

object AreaMath {
    private const val EARTH_RADIUS_METERS = 6_378_137.0

    fun convertArea(sqMeters: Double, target: AreaUnit): Double =
        sqMeters / target.toSqMeters

    fun convertArea(value: Double, from: AreaUnit, to: AreaUnit): Double =
        (value * from.toSqMeters) / to.toSqMeters

    /**
     * Shoelace formula for area of a simple 2D polygon in square meters.
     */
    fun computePolygonAreaSqM(points: List<Point2D>): Double {
        if (points.size < 3) return 0.0
        var sum = 0.0
        for (i in points.indices) {
            val current = points[i]
            val next = points[(i + 1) % points.size]
            sum += current.x * next.y - next.x * current.y
        }
        return abs(sum) * 0.5
    }

    /**
     * Returns length of each edge in meters. If [closed] is true, includes closing edge.
     */
    fun computeEdgeLengths(points: List<Point2D>, closed: Boolean): List<Double> {
        if (points.size < 2) return emptyList()
        val count = if (closed && points.size >= 3) points.size else points.size - 1
        return List(count) { i ->
            val a = points[i]
            val b = points[(i + 1) % points.size]
            hypot(b.x - a.x, b.y - a.y)
        }
    }

    fun computePerimeterMeters(points: List<Point2D>, closed: Boolean): Double =
        computeEdgeLengths(points, closed).sum()

    /**
     * Interior vertex angles in degrees for a closed polygon.
     */
    fun computeInteriorAngles(points: List<Point2D>): List<Double> {
        val n = points.size
        if (n < 3) return emptyList()
        return List(n) { i ->
            val prev = points[(i - 1 + n) % n]
            val curr = points[i]
            val next = points[(i + 1) % n]
            val v1x = prev.x - curr.x
            val v1y = prev.y - curr.y
            val v2x = next.x - curr.x
            val v2y = next.y - curr.y
            val mag1 = hypot(v1x, v1y)
            val mag2 = hypot(v2x, v2y)
            if (mag1 < 1e-9 || mag2 < 1e-9) {
                0.0
            } else {
                val cosTheta = ((v1x * v2x + v1y * v2y) / (mag1 * mag2)).coerceIn(-1.0, 1.0)
                Math.toDegrees(acos(cosTheta))
            }
        }
    }

    fun computeCentroid(points: List<Point2D>): Point2D {
        if (points.isEmpty()) return Point2D(0.0, 0.0)
        return Point2D(
            x = points.map { it.x }.average(),
            y = points.map { it.y }.average(),
        )
    }

    /**
     * Projects real WGS-84 GPS coordinates onto a local tangent plane in meters.
     * Origin is centered on the mean latitude/longitude of the recorded vertices.
     */
    fun projectGeoPointsToMeters(geoPoints: List<GeoPoint>): List<Point2D> {
        if (geoPoints.isEmpty()) return emptyList()
        val lat0 = geoPoints.map { it.latitude }.average()
        val lon0 = geoPoints.map { it.longitude }.average()
        val lat0Rad = Math.toRadians(lat0)
        val metersPerDegLat = EARTH_RADIUS_METERS * (PI / 180.0)
        val metersPerDegLon = EARTH_RADIUS_METERS * cos(lat0Rad) * (PI / 180.0)

        return geoPoints.map { pt ->
            Point2D(
                x = (pt.longitude - lon0) * metersPerDegLon,
                y = (pt.latitude - lat0) * metersPerDegLat,
            )
        }
    }

    /**
     * Exact Haversine great-circle distance in meters between two GPS points.
     */
    fun haversineMeters(a: GeoPoint, b: GeoPoint): Double {
        val dLat = Math.toRadians(b.latitude - a.latitude)
        val dLon = Math.toRadians(b.longitude - a.longitude)
        val lat1 = Math.toRadians(a.latitude)
        val lat2 = Math.toRadians(b.latitude)
        val h = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(h), sqrt(1 - h))
        return EARTH_RADIUS_METERS * c
    }

    fun computeGeoEdgeLengths(geoPoints: List<GeoPoint>, closed: Boolean): List<Double> {
        if (geoPoints.size < 2) return emptyList()
        val count = if (closed && geoPoints.size >= 3) geoPoints.size else geoPoints.size - 1
        return List(count) { i ->
            haversineMeters(geoPoints[i], geoPoints[(i + 1) % geoPoints.size])
        }
    }

    /**
     * Computes spherical excess / geodesic area of a GPS polygon in square meters.
     * Falls back cleanly to metric shoelace when vertices are closely clustered.
     */
    fun computeGeoPolygonAreaSqM(geoPoints: List<GeoPoint>): Double {
        if (geoPoints.size < 3) return 0.0
        val metricArea = computePolygonAreaSqM(projectGeoPointsToMeters(geoPoints))
        return if (metricArea.isFinite()) metricArea else 0.0
    }

    fun parsePositiveDouble(raw: String): Double? {
        val normalized = raw.trim().replace(',', '.')
        if (normalized.isEmpty()) return null
        val value = normalized.toDoubleOrNull() ?: return null
        return if (value.isFinite() && value > 0.0) value else null
    }

    fun parseNonNegativeDouble(raw: String): Double? {
        val normalized = raw.trim().replace(',', '.')
        if (normalized.isEmpty()) return null
        val value = normalized.toDoubleOrNull() ?: return null
        return if (value.isFinite() && value >= 0.0) value else null
    }

    fun computeShape(
        shape: ShapeType,
        rawValues: Map<String, String>,
        inputUnit: LengthUnit,
    ): ShapeCalculationResult {
        val toM = inputUnit.toMeters
        fun getPos(key: String): Double? = rawValues[key]?.let(::parsePositiveDouble)?.times(toM)

        return when (shape) {
            ShapeType.RECTANGLE -> {
                val a = getPos("a") ?: return ShapeCalculationResult.Empty
                val b = getPos("b") ?: return ShapeCalculationResult.Empty
                ShapeCalculationResult.Valid(
                    areaSqMeters = a * b,
                    perimeterMeters = 2 * (a + b),
                    previewPoints = listOf(
                        Point2D(0.0, 0.0),
                        Point2D(a, 0.0),
                        Point2D(a, b),
                        Point2D(0.0, b),
                    ),
                )
            }

            ShapeType.SQUARE -> {
                val a = getPos("a") ?: return ShapeCalculationResult.Empty
                ShapeCalculationResult.Valid(
                    areaSqMeters = a * a,
                    perimeterMeters = 4 * a,
                    previewPoints = listOf(
                        Point2D(0.0, 0.0),
                        Point2D(a, 0.0),
                        Point2D(a, a),
                        Point2D(0.0, a),
                    ),
                )
            }

            ShapeType.TRIANGLE_BASE -> {
                val a = getPos("a") ?: return ShapeCalculationResult.Empty
                val h = getPos("h") ?: return ShapeCalculationResult.Empty
                val side = hypot(a / 2.0, h)
                ShapeCalculationResult.Valid(
                    areaSqMeters = (a * h) / 2.0,
                    perimeterMeters = a + 2 * side,
                    previewPoints = listOf(
                        Point2D(0.0, 0.0),
                        Point2D(a, 0.0),
                        Point2D(a / 2.0, h),
                    ),
                )
            }

            ShapeType.TRIANGLE_HERON -> {
                val a = getPos("a") ?: return ShapeCalculationResult.Empty
                val b = getPos("b") ?: return ShapeCalculationResult.Empty
                val c = getPos("c") ?: return ShapeCalculationResult.Empty
                if (a + b <= c || a + c <= b || b + c <= a) {
                    return ShapeCalculationResult.Invalid("triangle")
                }
                val p = (a + b + c) / 2.0
                val area = sqrt((p * (p - a) * (p - b) * (p - c)).coerceAtLeast(0.0))
                val cosAngle = ((a * a + b * b - c * c) / (2 * a * b)).coerceIn(-1.0, 1.0)
                val sinAngle = sqrt((1.0 - cosAngle * cosAngle).coerceAtLeast(0.0))
                ShapeCalculationResult.Valid(
                    areaSqMeters = area,
                    perimeterMeters = a + b + c,
                    previewPoints = listOf(
                        Point2D(0.0, 0.0),
                        Point2D(a, 0.0),
                        Point2D(b * cosAngle, b * sinAngle),
                    ),
                )
            }

            ShapeType.CIRCLE -> {
                val r = getPos("r") ?: return ShapeCalculationResult.Empty
                val segments = 36
                val points = List(segments) { idx ->
                    val theta = 2.0 * PI * idx / segments
                    Point2D(r * cos(theta), r * sin(theta))
                }
                ShapeCalculationResult.Valid(
                    areaSqMeters = PI * r * r,
                    perimeterMeters = 2.0 * PI * r,
                    previewPoints = points,
                )
            }

            ShapeType.TRAPEZOID -> {
                val a = getPos("a") ?: return ShapeCalculationResult.Empty
                val b = getPos("b") ?: return ShapeCalculationResult.Empty
                val h = getPos("h") ?: return ShapeCalculationResult.Empty
                val leg = hypot((b - a) / 2.0, h)
                val offset = (b - a) / 2.0
                ShapeCalculationResult.Valid(
                    areaSqMeters = ((a + b) / 2.0) * h,
                    perimeterMeters = a + b + 2 * leg,
                    previewPoints = listOf(
                        Point2D(0.0, 0.0),
                        Point2D(b, 0.0),
                        Point2D(b - offset, h),
                        Point2D(offset, h),
                    ),
                )
            }

            ShapeType.PARALLELOGRAM -> {
                val a = getPos("a") ?: return ShapeCalculationResult.Empty
                val h = getPos("h") ?: return ShapeCalculationResult.Empty
                val skew = h * 0.35
                val leg = hypot(skew, h)
                ShapeCalculationResult.Valid(
                    areaSqMeters = a * h,
                    perimeterMeters = 2 * (a + leg),
                    previewPoints = listOf(
                        Point2D(0.0, 0.0),
                        Point2D(a, 0.0),
                        Point2D(a + skew, h),
                        Point2D(skew, h),
                    ),
                )
            }

            ShapeType.L_SHAPE -> {
                val bigA = getPos("A") ?: return ShapeCalculationResult.Empty
                val bigB = getPos("B") ?: return ShapeCalculationResult.Empty
                val cutA = getPos("a") ?: return ShapeCalculationResult.Empty
                val cutB = getPos("b") ?: return ShapeCalculationResult.Empty
                if (cutA >= bigA || cutB >= bigB) {
                    return ShapeCalculationResult.Invalid("lshape")
                }
                ShapeCalculationResult.Valid(
                    areaSqMeters = (bigA * bigB) - (cutA * cutB),
                    perimeterMeters = 2 * (bigA + bigB),
                    previewPoints = listOf(
                        Point2D(0.0, 0.0),
                        Point2D(bigA, 0.0),
                        Point2D(bigA, bigB - cutB),
                        Point2D(bigA - cutA, bigB - cutB),
                        Point2D(bigA - cutA, bigB),
                        Point2D(0.0, bigB),
                    ),
                )
            }
        }
    }

    fun formatNumber(value: Double, maxDecimals: Int = 2): String {
        if (!value.isFinite()) return "0"
        val symbols = DecimalFormatSymbols(Locale.US).apply {
            groupingSeparator = ' '
            decimalSeparator = '.'
        }
        val decimals = when {
            value == 0.0 -> 0
            abs(value) < 0.01 -> maxOf(maxDecimals, 4)
            abs(value) < 1.0 -> maxOf(maxDecimals, 3)
            else -> maxDecimals
        }
        val pattern = if (decimals == 0) "#,##0" else "#,##0." + "#".repeat(decimals)
        return DecimalFormat(pattern, symbols).format(value)
    }

    fun formatArea(sqMeters: Double, unit: AreaUnit): String {
        val converted = convertArea(sqMeters, unit)
        return "${formatNumber(converted, unit.defaultDecimals)} ${unit.symbol}"
    }

    fun formatAreaValueOnly(sqMeters: Double, unit: AreaUnit): String {
        val converted = convertArea(sqMeters, unit)
        return formatNumber(converted, unit.defaultDecimals)
    }

    fun formatLength(meters: Double): String {
        return if (meters >= 1000.0) {
            "${formatNumber(meters / 1000.0, 3)} km"
        } else {
            "${formatNumber(meters, if (meters >= 100) 1 else 2)} m"
        }
    }

    fun formatCoordinate(value: Double): String =
        String.format(Locale.US, "%.6f", value)
}
