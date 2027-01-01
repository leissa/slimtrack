package com.leissa.slimtrack.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.leissa.slimtrack.data.AppContainer
import com.leissa.slimtrack.data.CsvTable
import com.leissa.slimtrack.data.Goals
import com.leissa.slimtrack.data.Profile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val profile: Profile = Profile(),
    val goals: Goals = Goals(),
    val latestWeightKg: Double? = null,
)

data class ExportStatus(val message: String, val failed: Boolean = false)

class SettingsViewModel(private val container: AppContainer) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        container.profileDao.observe(),
        container.goalsDao.observe(),
        container.weightDao.observeLatest(),
    ) { profile, goals, weight ->
        SettingsUiState(
            profile = profile ?: Profile(),
            goals = goals ?: Goals(),
            latestWeightKg = weight?.weightKg,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun save(profile: Profile, goals: Goals) {
        viewModelScope.launch {
            container.profileDao.upsert(profile)
            container.goalsDao.upsert(goals)
        }
    }

    private val _exportStatus = MutableStateFlow<ExportStatus?>(null)
    val exportStatus: StateFlow<ExportStatus?> = _exportStatus

    fun export(table: CsvTable, target: Uri) {
        viewModelScope.launch {
            _exportStatus.value = try {
                val rows = container.csvExporter.export(table, target)
                ExportStatus("${table.label} exported: $rows ${if (rows == 1) "entry" else "entries"}.")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                ExportStatus("Couldn't write the ${table.label.lowercase()} file.", failed = true)
            }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { SettingsViewModel(container) }
        }
    }
}
