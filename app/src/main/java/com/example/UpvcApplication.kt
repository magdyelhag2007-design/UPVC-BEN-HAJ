package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.repository.ShopPreferences
import com.example.data.repository.UpvcRepository

class UpvcApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: UpvcRepository by lazy { UpvcRepository(database) }
    val preferences: ShopPreferences by lazy { ShopPreferences(this) }
}
