package com.proremote.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

private val Context.proRemoteDataStore by preferencesDataStore(name = "proremote_store")

class ProfileRepository(context: Context) {

    private val appContext = context.applicationContext
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val storeKey = stringPreferencesKey("profile_store_v1")

    val store: Flow<ProfileStore> = appContext.proRemoteDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            decode(preferences[storeKey]) ?: StarterProfiles.store
        }

    suspend fun mutate(transform: (ProfileStore) -> ProfileStore) {
        appContext.proRemoteDataStore.edit { preferences ->
            val current = decode(preferences[storeKey]) ?: StarterProfiles.store
            val next = transform(current)
            preferences[storeKey] = json.encodeToString(ProfileStore.serializer(), next)
        }
    }

    private fun decode(raw: String?): ProfileStore? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            json.decodeFromString(ProfileStore.serializer(), raw)
        }.getOrNull()?.takeIf { it.profiles.isNotEmpty() }
    }
}
