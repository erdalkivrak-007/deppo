package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.NanoBananaLayoutMode
import com.example.domain.PackConfigInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.batteryArchitectDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "battery_architect_workbench_prefs"
)

data class PersistedWorkbenchState(
    val config: PackConfigInput,
    val checkedChecklistIds: Set<String>
)

class PackPreferencesRepository(private val context: Context) {

    private object Keys {
        val SERIES_COUNT = intPreferencesKey("series_count")
        val PARALLEL_COUNT = intPreferencesKey("parallel_count")
        val CAPACITY_INPUT = stringPreferencesKey("capacity_input")
        val CDR_INPUT = stringPreferencesKey("cdr_input")
        val TARGET_LOAD_INPUT = stringPreferencesKey("target_load_input")
        val SELECTED_PRESET_ID = stringPreferencesKey("selected_preset_id")
        val PROMPT_LAYOUT_MODE = stringPreferencesKey("prompt_layout_mode")
        val CHECKED_CHECKLIST_IDS = stringSetPreferencesKey("checked_checklist_ids")
    }

    val workbenchState: Flow<PersistedWorkbenchState> = context.batteryArchitectDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val layoutId = prefs[Keys.PROMPT_LAYOUT_MODE] ?: NanoBananaLayoutMode.AUTO_STANDARD.id
            val layoutMode = NanoBananaLayoutMode.entries.firstOrNull { it.id == layoutId }
                ?: NanoBananaLayoutMode.AUTO_STANDARD
            val presetRaw = prefs[Keys.SELECTED_PRESET_ID].orEmpty()

            PersistedWorkbenchState(
                config = PackConfigInput(
                    seriesCount = (prefs[Keys.SERIES_COUNT] ?: 3).coerceIn(1, 4),
                    parallelCount = (prefs[Keys.PARALLEL_COUNT] ?: 2).coerceIn(1, 4),
                    capacityInput = prefs[Keys.CAPACITY_INPUT] ?: "",
                    cdrInput = prefs[Keys.CDR_INPUT] ?: "",
                    targetLoadInput = prefs[Keys.TARGET_LOAD_INPUT] ?: "8",
                    selectedPresetId = presetRaw.ifBlank { null },
                    promptLayoutMode = layoutMode
                ),
                checkedChecklistIds = prefs[Keys.CHECKED_CHECKLIST_IDS] ?: emptySet()
            )
        }

    suspend fun saveConfig(config: PackConfigInput) {
        context.batteryArchitectDataStore.edit { prefs ->
            prefs[Keys.SERIES_COUNT] = config.seriesCount.coerceIn(1, 4)
            prefs[Keys.PARALLEL_COUNT] = config.parallelCount.coerceIn(1, 4)
            prefs[Keys.CAPACITY_INPUT] = config.capacityInput
            prefs[Keys.CDR_INPUT] = config.cdrInput
            prefs[Keys.TARGET_LOAD_INPUT] = config.targetLoadInput
            prefs[Keys.SELECTED_PRESET_ID] = config.selectedPresetId.orEmpty()
            prefs[Keys.PROMPT_LAYOUT_MODE] = config.promptLayoutMode.id
        }
    }

    suspend fun saveCheckedChecklistIds(checkedIds: Set<String>) {
        context.batteryArchitectDataStore.edit { prefs ->
            prefs[Keys.CHECKED_CHECKLIST_IDS] = checkedIds
        }
    }
}
