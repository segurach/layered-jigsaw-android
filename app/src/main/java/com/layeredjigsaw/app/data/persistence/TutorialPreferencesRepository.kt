package com.layeredjigsaw.app.data.persistence

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TutorialPreferencesRepository(
    private val dataStore: DataStore<Preferences>
) {
    val hasSeenTutorialFlow: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_HAS_SEEN_TUTORIAL] ?: false
    }

    suspend fun markTutorialSeen() {
        dataStore.edit { prefs ->
            prefs[KEY_HAS_SEEN_TUTORIAL] = true
        }
    }

    companion object {
        private val KEY_HAS_SEEN_TUTORIAL = booleanPreferencesKey("has_seen_tutorial")
    }
}
