package org.apz.manager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import org.apz.manager.util.LocaleManager
import org.apz.manager.ui.theme.APZManagerTheme

open class BaseActivity : ComponentActivity() {
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // اعمال زبان ذخیره شده
        val savedLanguage = LocaleManager.getPersistedLanguage(this)
        LocaleManager.setLocale(this, savedLanguage)
        
        setContent {
            APZManagerTheme {
                AppContent()
            }
        }
    }
    
    override fun onResume() {
        super.onResume()
        // بروزرسانی زبان در صورت تغییر
        val savedLanguage = LocaleManager.getPersistedLanguage(this)
        LocaleManager.setLocale(this, savedLanguage)
    }
    
    @Composable
    open fun AppContent() {
        // توسط کلاس‌های فرزند پیاده‌سازی می‌شود
    }
}
