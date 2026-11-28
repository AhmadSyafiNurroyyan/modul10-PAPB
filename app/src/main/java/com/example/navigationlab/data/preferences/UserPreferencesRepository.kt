package com.example.navigationlab.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

class UserPreferencesRepository(
    private val context: Context
) {
    private val lastSearchQueryKey = stringPreferencesKey("last_search_query")

    private val sortAscendingKey = booleanPreferencesKey("sort_ascending")

    val lastSearchQuery: Flow<String> =
        context.userPreferencesDataStore.data
            .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
            .map { preferences ->
                preferences[lastSearchQueryKey] ?: ""
            }

    val sortAscending: Flow<Boolean> =
        context.userPreferencesDataStore.data
            .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
            .map { preferences ->
                preferences[sortAscendingKey] ?: true
            }

    suspend fun saveLastSearchQuery(value: String) {
        context.userPreferencesDataStore.edit { preferences ->
            preferences[lastSearchQueryKey] = value
        }
    }

    suspend fun saveSortAscending(value: Boolean) {
        context.userPreferencesDataStore.edit { preferences ->
            preferences[sortAscendingKey] = value
        }
    }
}
