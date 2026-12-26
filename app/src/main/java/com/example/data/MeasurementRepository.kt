package com.example.data

import com.example.domain.GeoPoint
import com.example.domain.MeasurementMethod
import com.example.domain.Point2D
import com.example.domain.SavedMeasurement
import com.example.domain.ShapeType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class MeasurementRepository(private val dao: MeasurementDao) {
    val allMeasurements: Flow<List<SavedMeasurement>> = dao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun save(measurement: SavedMeasurement): Long {
        return dao.insert(measurement.toEntity())
    }

    suspend fun update(measurement: SavedMeasurement) {
        dao.update(measurement.toEntity())
    }

    suspend fun deleteById(id: Long) {
        dao.deleteById(id)
    }

    suspend fun deleteAll() {
        dao.deleteAll()
    }

    private fun MeasurementEntity.toDomain(): SavedMeasurement {
        val parsedMethod = MeasurementMethod.entries.firstOrNull { it.name == method }
            ?: MeasurementMethod.PLAN
        val parsedShape = shapeType?.let { key ->
            ShapeType.entries.firstOrNull { it.name == key }
        }
        return SavedMeasurement(
            id = id,
            name = name,
            note = note,
            method = parsedMethod,
            shapeType = parsedShape,
            areaSqMeters = areaSqMeters,
            perimeterMeters = perimeterMeters,
            isClosedPolygon = isClosedPolygon,
            planPoints = decodePlanPoints(planPointsJson),
            gpsPoints = decodeGeoPoints(gpsPointsJson),
            sideLengthsMeters = decodeDoubles(sideLengthsJson),
            createdAt = createdAt,
        )
    }

    private fun SavedMeasurement.toEntity(): MeasurementEntity = MeasurementEntity(
        id = id,
        name = name.trim(),
        note = note.trim(),
        method = method.name,
        shapeType = shapeType?.name,
        areaSqMeters = areaSqMeters,
        perimeterMeters = perimeterMeters,
        isClosedPolygon = isClosedPolygon,
        planPointsJson = encodePlanPoints(planPoints),
        gpsPointsJson = encodeGeoPoints(gpsPoints),
        sideLengthsJson = encodeDoubles(sideLengthsMeters),
        createdAt = createdAt,
    )

    private fun encodePlanPoints(points: List<Point2D>): String {
        val arr = JSONArray()
        points.forEach { p ->
            arr.put(JSONObject().put("x", p.x).put("y", p.y))
        }
        return arr.toString()
    }

    private fun decodePlanPoints(json: String): List<Point2D> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                Point2D(obj.getDouble("x"), obj.getDouble("y"))
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeGeoPoints(points: List<GeoPoint>): String {
        val arr = JSONArray()
        points.forEach { p ->
            arr.put(
                JSONObject()
                    .put("lat", p.latitude)
                    .put("lon", p.longitude)
                    .put("acc", p.accuracyMeters.toDouble())
                    .put("t", p.timestamp),
            )
        }
        return arr.toString()
    }

    private fun decodeGeoPoints(json: String): List<GeoPoint> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                GeoPoint(
                    latitude = obj.getDouble("lat"),
                    longitude = obj.getDouble("lon"),
                    accuracyMeters = obj.optDouble("acc", 0.0).toFloat(),
                    timestamp = obj.optLong("t", 0L),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeDoubles(values: List<Double>): String {
        val arr = JSONArray()
        values.forEach { arr.put(it) }
        return arr.toString()
    }

    private fun decodeDoubles(json: String): List<Double> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i -> arr.getDouble(i) }
        }.getOrDefault(emptyList())
    }
}
