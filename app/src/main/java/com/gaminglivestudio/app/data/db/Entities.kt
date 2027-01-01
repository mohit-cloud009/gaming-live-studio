package com.gaminglivestudio.app.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.gaminglivestudio.app.domain.model.AssetCategory
import com.gaminglivestudio.app.domain.model.OverlayElement
import com.gaminglivestudio.app.domain.model.OverlayPreset
import com.gaminglivestudio.app.domain.model.OverlayType
import com.gaminglivestudio.app.domain.model.RecentStreamRecord
import com.gaminglivestudio.app.domain.model.SceneConfig
import com.gaminglivestudio.app.domain.model.StudioAsset

@Entity(tableName = "scenes")
data class SceneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val isActive: Boolean = false,
    val sortOrder: Int = 0,
    val showScreenCapture: Boolean = true,
    val showCamera: Boolean = true,
    val showChatOverlay: Boolean = true,
    val backgroundColorHex: Long = 0xFF101114,
    val statusBannerText: String = ""
) {
    fun toDomain(): SceneConfig = SceneConfig(
        id = id,
        name = name,
        isActive = isActive,
        sortOrder = sortOrder,
        showScreenCapture = showScreenCapture,
        showCamera = showCamera,
        showChatOverlay = showChatOverlay,
        backgroundColorHex = backgroundColorHex,
        statusBannerText = statusBannerText
    )

    companion object {
        fun fromDomain(scene: SceneConfig): SceneEntity = SceneEntity(
            id = scene.id,
            name = scene.name,
            isActive = scene.isActive,
            sortOrder = scene.sortOrder,
            showScreenCapture = scene.showScreenCapture,
            showCamera = scene.showCamera,
            showChatOverlay = scene.showChatOverlay,
            backgroundColorHex = scene.backgroundColorHex,
            statusBannerText = scene.statusBannerText
        )
    }
}

@Entity(
    tableName = "overlays",
    foreignKeys = [
        ForeignKey(
            entity = SceneEntity::class,
            parentColumns = ["id"],
            childColumns = ["sceneId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sceneId")]
)
data class OverlayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sceneId: Long,
    val name: String,
    val type: String,
    val content: String,
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.5f,
    val scale: Float = 1.0f,
    val rotationDegrees: Float = 0f,
    val opacity: Float = 1.0f,
    val zOrder: Int = 0,
    val locked: Boolean = false,
    val visible: Boolean = true,
    val textColorHex: Long = 0xFFFFFFFF,
    val backgroundColorHex: Long = 0x88101114,
    val fontSizeSp: Int = 14,
    val marqueeEnabled: Boolean = false
) {
    fun toDomain(): OverlayElement = OverlayElement(
        id = id,
        sceneId = sceneId,
        name = name,
        type = OverlayType.entries.firstOrNull { it.name == type } ?: OverlayType.TEXT,
        content = content,
        xFraction = xFraction,
        yFraction = yFraction,
        scale = scale,
        rotationDegrees = rotationDegrees,
        opacity = opacity,
        zOrder = zOrder,
        locked = locked,
        visible = visible,
        textColorHex = textColorHex,
        backgroundColorHex = backgroundColorHex,
        fontSizeSp = fontSizeSp,
        marqueeEnabled = marqueeEnabled
    )

    companion object {
        fun fromDomain(element: OverlayElement): OverlayEntity = OverlayEntity(
            id = element.id,
            sceneId = element.sceneId,
            name = element.name,
            type = element.type.name,
            content = element.content,
            xFraction = element.xFraction,
            yFraction = element.yFraction,
            scale = element.scale,
            rotationDegrees = element.rotationDegrees,
            opacity = element.opacity,
            zOrder = element.zOrder,
            locked = element.locked,
            visible = element.visible,
            textColorHex = element.textColorHex,
            backgroundColorHex = element.backgroundColorHex,
            fontSizeSp = element.fontSizeSp,
            marqueeEnabled = element.marqueeEnabled
        )
    }
}

@Entity(tableName = "studio_assets")
data class StudioAssetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val category: String,
    val name: String,
    val uriOrContent: String,
    val mimeType: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): StudioAsset = StudioAsset(
        id = id,
        category = AssetCategory.entries.firstOrNull { it.name == category } ?: AssetCategory.MEDIA,
        name = name,
        uriOrContent = uriOrContent,
        mimeType = mimeType,
        createdAtMillis = createdAtMillis
    )
}

@Entity(tableName = "overlay_presets")
data class OverlayPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val snapshotJson: String,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): OverlayPreset = OverlayPreset(
        id = id,
        name = name,
        createdAtMillis = createdAtMillis
    )
}

@Entity(tableName = "recent_streams")
data class RecentStreamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val platformName: String,
    val startedAtMillis: Long,
    val durationSeconds: Long,
    val resolutionLabel: String,
    val averageBitrateKbps: Int,
    val droppedFrames: Int
) {
    fun toDomain(): RecentStreamRecord = RecentStreamRecord(
        id = id,
        title = title,
        platformName = platformName,
        startedAtMillis = startedAtMillis,
        durationSeconds = durationSeconds,
        resolutionLabel = resolutionLabel,
        averageBitrateKbps = averageBitrateKbps,
        droppedFrames = droppedFrames
    )
}
