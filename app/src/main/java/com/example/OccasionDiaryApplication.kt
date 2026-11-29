package com.example

import android.app.Application
import com.example.cloud.CloudSyncRepository
import com.example.data.LedgerRepository
import com.example.data.local.OccasionDiaryDatabase

/**
 * Application entry point providing singleton local RoomDatabase, Repository,
 * and optional CloudSyncRepository instances.
 */
class OccasionDiaryApplication : Application() {

    val database: OccasionDiaryDatabase by lazy {
        OccasionDiaryDatabase.getInstance(this)
    }

    val repository: LedgerRepository by lazy {
        LedgerRepository(database)
    }

    val cloudSyncRepository: CloudSyncRepository by lazy {
        CloudSyncRepository(this)
    }
}
