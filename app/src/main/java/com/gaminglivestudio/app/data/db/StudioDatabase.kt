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
        RecentStreamEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class StudioDatabase : RoomDatabase() {
    abstract fun sceneDao(): SceneDao
    abstract fun overlayDao(): OverlayDao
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
                ).addCallback(object : Callback() {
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

            val gameplayId = sceneDao.insertScene(
                SceneEntity(
                    name = "Gameplay Scene",
                    isActive = true,
                    showScreenCapture = true,
                    showCamera = true,
                    showChatOverlay = true,
                    backgroundColorHex = 0xFF101114
                )
            )
            sceneDao.insertScene(
                SceneEntity(
                    name = "Starting Soon",
                    isActive = false,
                    showScreenCapture = false,
                    showCamera = false,
                    showChatOverlay = true,
                    backgroundColorHex = 0xFF15171E,
                    statusBannerText = "STREAM STARTING SOON"
                )
            )
            sceneDao.insertScene(
                SceneEntity(
                    name = "BRB Scene",
                    isActive = false,
                    showScreenCapture = false,
                    showCamera = false,
                    showChatOverlay = true,
                    backgroundColorHex = 0xFF17131A,
                    statusBannerText = "BE RIGHT BACK"
                )
            )
            sceneDao.insertScene(
                SceneEntity(
                    name = "Ending Scene",
                    isActive = false,
                    showScreenCapture = false,
                    showCamera = true,
                    showChatOverlay = true,
                    backgroundColorHex = 0xFF11141B,
                    statusBannerText = "THANKS FOR WATCHING!"
                )
            )
            sceneDao.insertScene(
                SceneEntity(
                    name = "Facecam Scene",
                    isActive = false,
                    showScreenCapture = false,
                    showCamera = true,
                    showChatOverlay = true,
                    backgroundColorHex = 0xFF101114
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
        }
    }
}
