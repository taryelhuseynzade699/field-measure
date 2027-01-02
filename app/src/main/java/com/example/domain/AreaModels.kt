package com.example.domain

/**
 * Units of area supported throughout the application with exact conversion factors to m².
 */
enum class AreaUnit(
    val symbol: String,
    val labelAz: String,
    val toSqMeters: Double,
    val defaultDecimals: Int = 2,
) {
    SQ_METER("m²", "Kvadrat metr", 1.0, 1),
    SOT("sot", "Sot (Ar)", 100.0, 2),
    HECTARE("ha", "Hektar", 10_000.0, 3),
    SQ_KILOMETER("km²", "Kvadrat kilometr", 1_000_000.0, 4),
    ACRE("akır", "Akır", 4_046.8564224, 3),
    SQ_CENTIMETER("sm²", "Kvadrat santimetr", 0.0001, 0),
    SQ_FOOT("fut²", "Kvadrat fut", 0.09290304, 1),
    SQ_YARD("yard²", "Kvadrat yard", 0.83612736, 2),
    SQ_MILE("mil²", "Kvadrat mil", 2_589_988.110336, 5),
}

/**
 * Units of linear length supported in the geometric calculator.
 */
enum class LengthUnit(
    val symbol: String,
    val labelAz: String,
    val toMeters: Double,
) {
    CENTIMETER("sm", "Santimetr", 0.01),
    METER("m", "Metr", 1.0),
    KILOMETER("km", "Kilometr", 1_000.0),
    FOOT("fut", "Fut", 0.3048),
    INCH("düym", "Düym", 0.0254),
}

enum class MeasurementMethod(val labelAz: String) {
    MAP("Xəritə"),
    PLAN("Plan"),
    GPS("GPS"),
    SHAPE("Fiqur"),
}

enum class MapLayer(val labelAz: String) {
    STREET("Xəritə"),
    SATELLITE("Peyk"),
    TOPO("Topo"),
}

data class MapPresetCity(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val zoom: Double = 13.5,
)

val AzerbaijanCities = listOf(
    MapPresetCity("Bakı", 40.4093, 49.8671, 13.0),
    MapPresetCity("Gəncə", 40.6828, 46.3606, 13.5),
    MapPresetCity("Sumqayıt", 40.5855, 49.6317, 13.5),
    MapPresetCity("Mingəçevir", 40.7639, 47.0595, 13.5),
    MapPresetCity("Lənkəran", 38.7543, 48.8506, 13.5),
    MapPresetCity("Şəki", 41.1919, 47.1706, 13.5),
    MapPresetCity("Naxçıvan", 39.2089, 45.4122, 13.5),
    MapPresetCity("Quba", 41.3611, 48.5134, 13.5),
    MapPresetCity("Şuşa", 39.7586, 46.7486, 14.0),
    MapPresetCity("Xankəndi", 39.8177, 46.7519, 13.5),
)

enum class PlanMode {
    AREA,
    DISTANCE,
}

enum class GpsMode {
    PIN,
    AUTO_TRACK,
}

enum class AppThemeMode(val labelAz: String) {
    SYSTEM("Sistem"),
    LIGHT("İşıqlı"),
    DARK("Qaranlıq"),
}

data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val dynamicColorEnabled: Boolean = true,
    val defaultAreaUnit: AreaUnit = AreaUnit.SOT,
    val defaultMapLayer: MapLayer = MapLayer.STREET,
    val showEdgeLengths: Boolean = true,
    val showInteriorAngles: Boolean = false,
    val snapToGrid: Boolean = true,
    val defaultGridStepMeters: Double = 5.0,
    val gpsAutoStepMeters: Int = 5,
    val gpsShowMapView: Boolean = true,
)

data class Point2D(
    val x: Double,
    val y: Double,
)

data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float = 0f,
    val timestamp: Long = System.currentTimeMillis(),
)

enum class ShapeType(
    val labelAz: String,
    val formula: String,
    val fields: List<ShapeField>,
) {
    RECTANGLE(
        labelAz = "Düzbucaqlı",
        formula = "S = a × b",
        fields = listOf(
            ShapeField("a", "Uzunluq (a)", "6"),
            ShapeField("b", "En (b)", "4"),
        ),
    ),
    SQUARE(
        labelAz = "Kvadrat",
        formula = "S = a²",
        fields = listOf(
            ShapeField("a", "Tərəf (a)", "5"),
        ),
    ),
    TRIANGLE_BASE(
        labelAz = "Üçbucaq",
        formula = "S = (a × h) / 2",
        fields = listOf(
            ShapeField("a", "Oturacaq (a)", "8"),
            ShapeField("h", "Hündürlük (h)", "5"),
        ),
    ),
    TRIANGLE_HERON(
        labelAz = "Üçbucaq (3 tərəf)",
        formula = "S = √[p(p−a)(p−b)(p−c)]",
        fields = listOf(
            ShapeField("a", "Tərəf (a)", "5"),
            ShapeField("b", "Tərəf (b)", "6"),
            ShapeField("c", "Tərəf (c)", "7"),
        ),
    ),
    CIRCLE(
        labelAz = "Dairə",
        formula = "S = π × r²",
        fields = listOf(
            ShapeField("r", "Radius (r)", "4"),
        ),
    ),
    TRAPEZOID(
        labelAz = "Trapesiya",
        formula = "S = ((a + b) / 2) × h",
        fields = listOf(
            ShapeField("a", "Üst əsas (a)", "6"),
            ShapeField("b", "Alt əsas (b)", "10"),
            ShapeField("h", "Hündürlük (h)", "4"),
        ),
    ),
    PARALLELOGRAM(
        labelAz = "Paraleloqram",
        formula = "S = a × h",
        fields = listOf(
            ShapeField("a", "Oturacaq (a)", "8"),
            ShapeField("h", "Hündürlük (h)", "4.5"),
        ),
    ),
    L_SHAPE(
        labelAz = "L-şəkilli",
        formula = "S = (A × B) − (a × b)",
        fields = listOf(
            ShapeField("A", "Ümumi uzunluq (A)", "10"),
            ShapeField("B", "Ümumi en (B)", "8"),
            ShapeField("a", "Kəsik uzunluğu (a)", "4"),
            ShapeField("b", "Kəsik eni (b)", "3"),
        ),
    ),
}

data class ShapeField(
    val key: String,
    val labelAz: String,
    val defaultValue: String,
)

sealed interface ShapeCalculationResult {
    data class Valid(
        val areaSqMeters: Double,
        val perimeterMeters: Double,
        val previewPoints: List<Point2D>,
    ) : ShapeCalculationResult

    data class Invalid(val errorResKey: String) : ShapeCalculationResult
    data object Empty : ShapeCalculationResult
}

data class MeasurementGroup(
    val id: Long = 0L,
    val name: String,
    val colorIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

sealed interface GroupFilter {
    data object All : GroupFilter
    data object Ungrouped : GroupFilter
    data class ByGroup(val groupId: Long) : GroupFilter
}

data class SavedMeasurement(
    val id: Long = 0L,
    val name: String,
    val note: String,
    val method: MeasurementMethod,
    val shapeType: ShapeType? = null,
    val areaSqMeters: Double,
    val perimeterMeters: Double,
    val isClosedPolygon: Boolean = true,
    val planPoints: List<Point2D> = emptyList(),
    val gpsPoints: List<GeoPoint> = emptyList(),
    val sideLengthsMeters: List<Double> = emptyList(),
    val groupId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
)
