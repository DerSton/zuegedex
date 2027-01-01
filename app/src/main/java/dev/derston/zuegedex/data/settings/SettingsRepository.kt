package dev.derston.zuegedex.data.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface SettingsRepository {
    val showSelfDriven: StateFlow<Boolean>
    fun setShowSelfDriven(enabled: Boolean)
}

class SharedPreferencesSettingsRepository(
    context: Context
) : SettingsRepository {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _showSelfDriven = MutableStateFlow(prefs.getBoolean(KEY_SHOW_SELF_DRIVEN, false))
    override val showSelfDriven: StateFlow<Boolean> = _showSelfDriven.asStateFlow()

    override fun setShowSelfDriven(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_SELF_DRIVEN, enabled).apply()
        _showSelfDriven.value = enabled
    }

    private companion object {
        const val PREFS_NAME = "zuegedex_prefs"
        const val KEY_SHOW_SELF_DRIVEN = "show_self_driven"
    }
}
