package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MeasurementDao {
    @Query("SELECT * FROM measurements ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<MeasurementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MeasurementEntity): Long

    @Update
    suspend fun update(entity: MeasurementEntity)

    @Query("DELETE FROM measurements WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM measurements")
    suspend fun deleteAll()

    @Query("SELECT * FROM measurement_groups ORDER BY createdAt ASC")
    fun observeAllGroups(): Flow<List<MeasurementGroupEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroup(entity: MeasurementGroupEntity): Long

    @Update
    suspend fun updateGroup(entity: MeasurementGroupEntity)

    @Query("DELETE FROM measurement_groups WHERE id = :id")
    suspend fun deleteGroupById(id: Long)

    @Query("UPDATE measurements SET groupId = NULL WHERE groupId = :groupId")
    suspend fun clearGroupFromMeasurements(groupId: Long)

    @Query("UPDATE measurements SET groupId = :groupId WHERE id = :measurementId")
    suspend fun assignMeasurementToGroup(measurementId: Long, groupId: Long?)
}
