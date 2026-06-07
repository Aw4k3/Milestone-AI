package com.example

import android.app.Application
import androidx.room.Room
import com.example.data.local.AppDatabase
import com.example.data.local.DataStoreManager
import com.example.data.repository.RoadmapRepository

class RoadmapApplication : Application() {
    
    lateinit var database: AppDatabase
        private set

    lateinit var repository: RoadmapRepository
        private set

    lateinit var dataStoreManager: DataStoreManager
        private set

    override fun onCreate() {
        super.onCreate()
        
        database = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "roadmap_generator_database"
        )
        .fallbackToDestructiveMigration()
        .build()

        repository = RoadmapRepository(database)
        dataStoreManager = DataStoreManager(applicationContext)
        
        // Initialize Firebase safely
        com.example.data.auth.FirebaseAuthHelper.initialize(this)
    }
}
