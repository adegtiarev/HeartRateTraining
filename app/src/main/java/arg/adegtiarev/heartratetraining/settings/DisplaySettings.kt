package arg.adegtiarev.heartratetraining.settings

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class DisplaySettings(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("display_settings", Context.MODE_PRIVATE)
    private val screenOn = MutableStateFlow(preferences.getBoolean(KEEP_SCREEN_ON, false))
    val keepScreenOn = screenOn.asStateFlow()

    fun setKeepScreenOn(enabled: Boolean) {
        preferences.edit { putBoolean(KEEP_SCREEN_ON, enabled) }
        screenOn.value = enabled
    }

    private companion object {
        const val KEEP_SCREEN_ON = "keep_screen_on"
    }
}
