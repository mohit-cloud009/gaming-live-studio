package com.gaminglivestudio.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        SceneEntity::class,
        OverlayEntity::class,
        StudioAssetEntity::class,
        OverlayPresetEntity::class,
        RecentStreamEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class StudioDatabase : RoomDatabase() {
    abstract fun sceneDao(): SceneDao
    abstract fun overlayDao(): OverlayDao
    abstract fun studioAssetDao(): StudioAssetDao
    abstract fun overlayPresetDao(): OverlayPresetDao
    abstract fun recentStreamDao(): RecentStreamDao

    companion object {
        @Volatile
        private var INSTANCE: StudioDatabase? = null

        fun getInstance(context: Context): StudioDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudioDatabase::class.java,
                    "gaming_live_studio.db"
                )
                    .fallbackToDestructiveMigration()
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                seedDefaultScenes(getInstance(context))
                            }
                        }
                    }).build().also { INSTANCE = it }
            }
        }

        private suspend fun seedDefaultScenes(db: StudioDatabase) {
            val sceneDao = db.sceneDao()
            if (sceneDao.getAllScenesOnce().isNotEmpty()) return

            sceneDao.insertScene(
                SceneEntity(
                    name = "Starting Soon",
                    isActive = false,
                    sortOrder = 0,
                    showScreenCapture = false,
                    showCamera = false,
                    showChatOverlay = true,
                    backgroundColorHex = 0xFF15171E,
                    statusBannerText = "STREAM STARTING SOON"
                )
            )
            val gameplayId = sceneDao.insertScene(
                SceneEntity(
                    name = "Gameplay",
                    isActive = true,
                    sortOrder = 1,
                    showScreenCapture = true,
                    showCamera = true,
                    showChatOverlay = true,
                    backgroundColorHex = 0xFF101114
                )
            )
            sceneDao.insertScene(
                SceneEntity(
                    name = "Facecam",
                    isActive = false,
                    sortOrder = 2,
                    showScreenCapture = false,
                    showCamera = true,
                    showChatOverlay = true,
                    backgroundColorHex = 0xFF101114
                )
            )
            sceneDao.insertScene(
                SceneEntity(
                    name = "BRB",
                    isActive = false,
                    sortOrder = 3,
                    showScreenCapture = false,
                    showCamera = false,
                    showChatOverlay = true,
                    backgroundColorHex = 0xFF17131A,
                    statusBannerText = "BE RIGHT BACK"
                )
            )
            sceneDao.insertScene(
                SceneEntity(
                    name = "Ending",
                    isActive = false,
                    sortOrder = 4,
                    showScreenCapture = false,
                    showCamera = true,
                    showChatOverlay = true,
                    backgroundColorHex = 0xFF11141B,
                    statusBannerText = "THANKS FOR WATCHING!"
                )
            )

            db.overlayDao().insertOverlay(
                OverlayEntity(
                    sceneId = gameplayId,
                    name = "Stream Tag",
                    type = "TEXT",
                    content = "LIVE • GAMING STUDIO",
                    xFraction = 0.22f,
                    yFraction = 0.08f,
                    scale = 1.0f,
                    opacity = 0.92f,
                    zOrder = 1,
                    textColorHex = 0xFFFFFFFF,
                    backgroundColorHex = 0xCCFF642D
                )
            )

            // Starter My Studio templates
            val assetDao = db.studioAssetDao()
            assetDao.insertAsset(
                StudioAssetEntity(
                    category = "TEXT",
                    name = "Follow Banner",
                    uriOrContent = "FOLLOW & SUBSCRIBE FOR DAILY STREAMS!"
                )
            )
            assetDao.insertAsset(
                StudioAssetEntity(
                    category = "QR_CODES",
                    name = "Channel QR",
                    uriOrContent = "https://github.com/mohit-cloud009/gaming-live-studio"
                )
            )
            assetDao.insertAsset(
                StudioAssetEntity(
                    category = "WEB",
                    name = "Alert Overlay Widget",
                    uriOrContent = "https://streamelements.com"
                )
            )
        }
    }
}
