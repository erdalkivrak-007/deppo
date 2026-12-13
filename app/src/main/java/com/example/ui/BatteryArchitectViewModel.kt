package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.PackPreferencesRepository
import com.example.domain.BatteryPackCalculator
import com.example.domain.CellPreset
import com.example.domain.ChecklistItemDefinition
import com.example.domain.GeneratedPromptBundle
import com.example.domain.InputValidationState
import com.example.domain.NanoBananaLayoutMode
import com.example.domain.NanoBananaPromptGenerator
import com.example.domain.NickelTopologyBuilder
import com.example.domain.PackCalculationResult
import com.example.domain.PackConfigInput
import com.example.domain.PackTopology
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BatteryArchitectUiState(
    val config: PackConfigInput = PackConfigInput(),
    val validation: InputValidationState = BatteryPackCalculator.validate(PackConfigInput()),
    val calculation: PackCalculationResult = BatteryPackCalculator.calculate(PackConfigInput()),
    val topology: PackTopology = NickelTopologyBuilder.build(3, 2),
    val checklistItems: List<ChecklistItemDefinition> = BatteryPackCalculator.buildChecklistDefinitions(
        BatteryPackCalculator.calculate(PackConfigInput())
    ),
    val checkedIds: Set<String> = emptySet(),
    val promptBundle: GeneratedPromptBundle = NanoBananaPromptGenerator.generate(
        BatteryPackCalculator.calculate(PackConfigInput()),
        NickelTopologyBuilder.build(3, 2),
        NanoBananaLayoutMode.AUTO_STANDARD
    ),
    val highlightedSolderStep: Int? = null
)

class BatteryArchitectViewModel(
    private val repository: PackPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(buildState(PackConfigInput(), emptySet(), null))
    val uiState: StateFlow<BatteryArchitectUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = repository.workbenchState.first()
            _uiState.value = buildState(
                config = saved.config,
                checkedIds = saved.checkedChecklistIds,
                highlightedStep = null
            )
        }
    }

    fun onSeriesSelected(series: Int) {
        updateConfig { it.copy(seriesCount = series.coerceIn(1, 4)) }
    }

    fun onParallelSelected(parallel: Int) {
        updateConfig { it.copy(parallelCount = parallel.coerceIn(1, 4)) }
    }

    fun onPresetSelected(preset: CellPreset?) {
        if (preset == null) {
            updateConfig {
                it.copy(
                    capacityInput = "",
                    cdrInput = "",
                    selectedPresetId = null
                )
            }
        } else {
            val cdrString = if (preset.cdrAmps % 1.0 == 0.0) {
                preset.cdrAmps.toInt().toString()
            } else {
                preset.cdrAmps.toString()
            }
            updateConfig {
                it.copy(
                    capacityInput = preset.capacityMah.toString(),
                    cdrInput = cdrString,
                    selectedPresetId = preset.id
                )
            }
        }
    }

    fun onCapacityChanged(value: String) {
        if (value.length > 6) return
        val filtered = value.filter { it.isDigit() || it == '-' }
        updateConfig {
            it.copy(
                capacityInput = filtered,
                selectedPresetId = null
            )
        }
    }

    fun onCdrChanged(value: String) {
        if (value.length > 6) return
        val filtered = value.filter { it.isDigit() || it == '.' || it == ',' || it == '-' }
        updateConfig {
            it.copy(
                cdrInput = filtered,
                selectedPresetId = null
            )
        }
    }

    fun onTargetLoadChanged(value: String) {
        if (value.length > 6) return
        val filtered = value.filter { it.isDigit() || it == '.' || it == ',' || it == '-' }
        updateConfig {
            it.copy(targetLoadInput = filtered)
        }
    }

    fun onPromptLayoutModeSelected(mode: NanoBananaLayoutMode) {
        updateConfig { it.copy(promptLayoutMode = mode) }
    }

    fun onToggleChecklistItem(itemId: String) {
        val currentChecked = _uiState.value.checkedIds
        val updated = if (itemId in currentChecked) {
            currentChecked - itemId
        } else {
            currentChecked + itemId
        }
        _uiState.update { it.copy(checkedIds = updated) }
        viewModelScope.launch {
            repository.saveCheckedChecklistIds(updated)
        }
    }

    fun onResetChecklist() {
        _uiState.update { it.copy(checkedIds = emptySet()) }
        viewModelScope.launch {
            repository.saveCheckedChecklistIds(emptySet())
        }
    }

    fun onHighlightSolderStep(stepNumber: Int?) {
        _uiState.update { state ->
            val next = if (state.highlightedSolderStep == stepNumber) null else stepNumber
            state.copy(highlightedSolderStep = next)
        }
    }

    private fun updateConfig(transform: (PackConfigInput) -> PackConfigInput) {
        val current = _uiState.value
        val nextConfig = transform(current.config)
        val nextState = buildState(
            config = nextConfig,
            checkedIds = current.checkedIds,
            highlightedStep = if (nextConfig.seriesCount != current.config.seriesCount) null else current.highlightedSolderStep
        )
        _uiState.value = nextState
        viewModelScope.launch {
            repository.saveConfig(nextConfig)
        }
    }

    private fun buildState(
        config: PackConfigInput,
        checkedIds: Set<String>,
        highlightedStep: Int?
    ): BatteryArchitectUiState {
        val validation = BatteryPackCalculator.validate(config)
        val calculation = BatteryPackCalculator.calculate(config)
        val topology = NickelTopologyBuilder.build(config.seriesCount, config.parallelCount)
        val checklistItems = BatteryPackCalculator.buildChecklistDefinitions(calculation)
        val promptBundle = NanoBananaPromptGenerator.generate(
            result = calculation,
            topology = topology,
            requestedMode = config.promptLayoutMode
        )

        return BatteryArchitectUiState(
            config = config,
            validation = validation,
            calculation = calculation,
            topology = topology,
            checklistItems = checklistItems,
            checkedIds = checkedIds,
            promptBundle = promptBundle,
            highlightedSolderStep = highlightedStep
        )
    }

    class Factory(private val repository: PackPreferencesRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(BatteryArchitectViewModel::class.java)) {
                return BatteryArchitectViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
