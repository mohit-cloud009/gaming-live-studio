package com.gaminglivestudio.app

import android.app.Application
import com.gaminglivestudio.app.data.datastore.SettingsDataStore
import com.gaminglivestudio.app.data.db.StudioDatabase
import com.gaminglivestudio.app.data.security.SecureCredentialStore

class GamingLiveStudioApp : Application() {
    val database: StudioDatabase by lazy { StudioDatabase.getInstance(this) }
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(this) }
    val credentialStore: SecureCredentialStore by lazy { SecureCredentialStore(this) }
}
