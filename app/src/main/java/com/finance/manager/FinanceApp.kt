package com.finance.manager

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class FinanceApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // тут можна додати ініціалізацію, якщо потрібно
    }
}
