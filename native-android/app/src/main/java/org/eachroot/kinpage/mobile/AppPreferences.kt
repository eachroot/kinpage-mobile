package org.eachroot.kinpage.mobile

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

internal enum class ThemeMode { System, Light, Dark }
internal enum class AppLanguage { System, Chinese, English }
internal enum class ReaderFontSize(val bodySp: Int, val lineHeightSp: Int) {
    Small(15, 24),
    Medium(17, 27),
    Large(19, 30),
    ExtraLarge(21, 33),
}

internal class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("kinpage_ui_prefs", Context.MODE_PRIVATE)

    var themeMode by mutableStateOf(
        ThemeMode.entries.find { it.name == prefs.getString("theme_mode", null) } ?: ThemeMode.System,
    )
        private set

    var appLanguage by mutableStateOf(
        AppLanguage.entries.find { it.name == prefs.getString("app_language", null) } ?: AppLanguage.System,
    )
        private set

    var readerFontSize by mutableStateOf(
        ReaderFontSize.entries.find { it.name == prefs.getString("reader_font_size", null) } ?: ReaderFontSize.Medium,
    )
        private set

    var readerSerif by mutableStateOf(prefs.getBoolean("reader_serif", false))
        private set

    var dohProvider by mutableStateOf(
        DohProvider.entries.find { it.name == prefs.getString("doh_provider", null) } ?: DohProvider.Off,
    )
        private set

    var dohCustomUrl by mutableStateOf(prefs.getString("doh_custom_url", "").orEmpty())
        private set

    fun updateTheme(mode: ThemeMode) {
        themeMode = mode
        prefs.edit().putString("theme_mode", mode.name).apply()
    }

    fun updateLanguage(language: AppLanguage) {
        appLanguage = language
        prefs.edit().putString("app_language", language.name).apply()
    }

    fun updateReaderFontSize(size: ReaderFontSize) {
        readerFontSize = size
        prefs.edit().putString("reader_font_size", size.name).apply()
    }

    fun updateReaderSerif(serif: Boolean) {
        readerSerif = serif
        prefs.edit().putBoolean("reader_serif", serif).apply()
    }

    fun updateDohProvider(provider: DohProvider) {
        dohProvider = provider
        prefs.edit().putString("doh_provider", provider.name).apply()
        DohNetwork.configure(DohConfig(dohProvider, dohCustomUrl))
    }

    fun updateDohCustomUrl(url: String) {
        val trimmed = url.trim()
        dohCustomUrl = trimmed
        prefs.edit().putString("doh_custom_url", trimmed).apply()
        DohNetwork.configure(DohConfig(dohProvider, dohCustomUrl))
    }
}

internal val LocalAppPrefs = staticCompositionLocalOf<AppPreferences?> { null }

@Composable
internal fun ProvideAppPreferences(prefs: AppPreferences, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAppPrefs provides prefs, content = content)
}
