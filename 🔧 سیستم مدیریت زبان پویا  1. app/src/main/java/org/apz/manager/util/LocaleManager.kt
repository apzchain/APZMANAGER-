package org.apz.manager.util

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import java.util.*

object LocaleManager {
    
    private const val SELECTED_LANGUAGE = "Locale.Helper.Selected.Language"
    
    fun setLocale(context: Context, languageCode: String): Context {
        persistLanguage(context, languageCode)
        return updateResources(context, languageCode)
    }
    
    fun getPersistedLanguage(context: Context): String {
        val prefs = context.getSharedPreferences("APZ_Prefs", Context.MODE_PRIVATE)
        return prefs.getString(SELECTED_LANGUAGE, getSystemLanguage()) ?: getSystemLanguage()
    }
    
    private fun persistLanguage(context: Context, languageCode: String) {
        val prefs = context.getSharedPreferences("APZ_Prefs", Context.MODE_PRIVATE)
        prefs.edit().putString(SELECTED_LANGUAGE, languageCode).apply()
    }
    
    private fun updateResources(context: Context, languageCode: String): Context {
        val locale = Locale(languageCode)
        Locale.setDefault(locale)
        
        val resources = context.resources
        val configuration = Configuration(resources.configuration)
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            configuration.setLocale(locale)
            return context.createConfigurationContext(configuration)
        } else {
            configuration.locale = locale
            resources.updateConfiguration(configuration, resources.displayMetrics)
        }
        
        return context
    }
    
    private fun getSystemLanguage(): String {
        return Locale.getDefault().language
    }
    
    fun getSupportedLanguages(): List<Language> {
        return listOf(
            Language("en", "English", "English"),
            Language("fa", "فارسی", "Persian"),
            Language("ar", "العربية", "Arabic"),
            Language("es", "Español", "Spanish"),
            Language("fr", "Français", "French"),
            Language("de", "Deutsch", "German"),
            Language("zh", "中文", "Chinese"),
            Language("ja", "日本語", "Japanese"),
            Language("ru", "Русский", "Russian"),
            Language("tr", "Türkçe", "Turkish"),
            Language("hi", "हिन्दी", "Hindi")
        )
    }
    
    fun isRTL(languageCode: String): Boolean {
        return when (languageCode) {
            "fa", "ar", "he" -> true
            else -> false
        }
    }
}

data class Language(
    val code: String,
    val nativeName: String,
    val englishName: String
)
