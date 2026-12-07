package com.encrypteddns.app.data.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.encrypteddns.app.data.AppDatabase

fun inMemoryDb(): AppDatabase = Room.inMemoryDatabaseBuilder(
    ApplicationProvider.getApplicationContext(),
    AppDatabase::class.java,
).allowMainThreadQueries().build()
