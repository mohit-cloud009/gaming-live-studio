package com.gaminglivestudio.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SceneDao {
    @Query("SELECT * FROM scenes ORDER BY sortOrder ASC, id ASC")
    fun observeAllScenes(): Flow<List<SceneEntity>>

    @Query("SELECT * FROM scenes ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllScenesOnce(): List<SceneEntity>

    @Query("SELECT * FROM scenes WHERE id = :sceneId LIMIT 1")
    suspend fun getSceneById(sceneId: Long): SceneEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScene(scene: SceneEntity): Long

    @Update
    suspend fun updateScene(scene: SceneEntity)

    @Query("DELETE FROM scenes WHERE id = :sceneId")
    suspend fun deleteSceneById(sceneId: Long)

    @Query("UPDATE scenes SET isActive = (id = :activeId)")
    suspend fun setActiveScene(activeId: Long)

    @Query("UPDATE scenes SET name = :newName WHERE id = :sceneId")
    suspend fun renameScene(sceneId: Long, newName: String)

    @Query("UPDATE scenes SET sortOrder = :order WHERE id = :sceneId")
    suspend fun updateSceneOrder(sceneId: Long, order: Int)
}

@Dao
interface OverlayDao {
    @Query("SELECT * FROM overlays WHERE sceneId = :sceneId ORDER BY zOrder ASC, id ASC")
    fun observeOverlaysForScene(sceneId: Long): Flow<List<OverlayEntity>>

    @Query("SELECT * FROM overlays WHERE sceneId = :sceneId ORDER BY zOrder ASC, id ASC")
    suspend fun getOverlaysForSceneOnce(sceneId: Long): List<OverlayEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOverlay(overlay: OverlayEntity): Long

    @Update
    suspend fun updateOverlay(overlay: OverlayEntity)

    @Query("DELETE FROM overlays WHERE id = :overlayId")
    suspend fun deleteOverlayById(overlayId: Long)

    @Query("DELETE FROM overlays WHERE sceneId = :sceneId")
    suspend fun deleteOverlaysForScene(sceneId: Long)

    @Transaction
    suspend fun upsertOverlay(overlay: OverlayEntity): Long {
        return if (overlay.id == 0L) {
            insertOverlay(overlay)
        } else {
            updateOverlay(overlay)
            overlay.id
        }
    }
}

@Dao
interface StudioAssetDao {
    @Query("SELECT * FROM studio_assets ORDER BY createdAtMillis DESC")
    fun observeAllAssets(): Flow<List<StudioAssetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAsset(asset: StudioAssetEntity): Long

    @Query("DELETE FROM studio_assets WHERE id = :assetId")
    suspend fun deleteAssetById(assetId: Long)
}

@Dao
interface OverlayPresetDao {
    @Query("SELECT * FROM overlay_presets ORDER BY createdAtMillis DESC")
    fun observeAllPresets(): Flow<List<OverlayPresetEntity>>

    @Query("SELECT * FROM overlay_presets WHERE id = :presetId LIMIT 1")
    suspend fun getPresetById(presetId: Long): OverlayPresetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: OverlayPresetEntity): Long

    @Query("DELETE FROM overlay_presets WHERE id = :presetId")
    suspend fun deletePresetById(presetId: Long)
}

@Dao
interface RecentStreamDao {
    @Query("SELECT * FROM recent_streams ORDER BY startedAtMillis DESC LIMIT 20")
    fun observeRecentStreams(): Flow<List<RecentStreamEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStream(stream: RecentStreamEntity): Long

    @Query("DELETE FROM recent_streams")
    suspend fun clearHistory()
}
