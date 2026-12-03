package com.example.mobileapp.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.data.AppearancePreferences
import com.example.mobileapp.data.ThemeMode
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal enum class SaveStatus { Idle, Saving, Failed }

internal class AppearanceViewModel(
    private val preferences: AppearancePreferences,
) : ViewModel() {
    val theme = preferences.theme.stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.System)
    private val mutableSaveStatus = MutableStateFlow(SaveStatus.Idle)
    val saveStatus = mutableSaveStatus.asStateFlow()
    private var save: Job? = null

    fun selectTheme(theme: ThemeMode) {
        if (save?.isActive == true) return
        save = viewModelScope.launch {
            mutableSaveStatus.value = SaveStatus.Saving
            mutableSaveStatus.value = try {
                preferences.setTheme(theme)
                SaveStatus.Idle
            } catch (_: IOException) {
                SaveStatus.Failed
            }
        }
    }
}
