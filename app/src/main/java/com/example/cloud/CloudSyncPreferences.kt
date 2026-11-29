package com.example.cloud

import android.content.Context

data class CloudSyncStatus(
    val isSignedIn: Boolean = false,
    val userId: String? = null,
    val userEmail: String? = null,
    val userDisplayName: String? = null,
    val autoSyncEnabled: Boolean = true,
    val isSigningIn: Boolean = false,
    val isBusy: Boolean = false,
    val lastSyncMillis: Long = 0L,
    val lastBackupMillis: Long = 0L,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

object CloudSyncPreferences {
    private const val PREFS_NAME = "occasion_diary_cloud_sync"
    private const val KEY_AUTO_SYNC = "auto_sync_enabled"
    private const val KEY_LAST_SYNC = "last_cloud_sync_millis"
    private const val KEY_LAST_BACKUP = "last_cloud_backup_millis"

    fun isAutoSyncEnabled(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_SYNC, true)
    }

    fun setAutoSyncEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_SYNC, enabled)
            .apply()
    }

    fun getLastSyncMillis(context: Context): Long {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_LAST_SYNC, 0L)
    }

    fun saveLastSyncMillis(context: Context, millis: Long) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_SYNC, millis)
            .apply()
    }

    fun getLastBackupMillis(context: Context): Long {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_LAST_BACKUP, 0L)
    }

    fun saveLastBackupMillis(context: Context, millis: Long) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_BACKUP, millis)
            .apply()
    }

    fun clearSyncTimestamps(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_LAST_SYNC)
            .remove(KEY_LAST_BACKUP)
            .apply()
    }
}
