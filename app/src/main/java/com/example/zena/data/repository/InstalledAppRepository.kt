package com.example.zena.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class InstalledApp(
    val appName: String,
    val packageName: String,
    val appNameLower: String = appName.lowercase()
)

@Singleton
class InstalledAppRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var cachedApps: List<InstalledApp> = emptyList()

    suspend fun loadInstalledApps() = withContext(Dispatchers.IO) {
        cachedApps = getAllLaunchableApps()
    }

    fun findApp(spokenName: String): InstalledApp? {
        val query = spokenName.lowercase().trim()

        // 1. Exact match on app name
        cachedApps.firstOrNull { it.appNameLower == query }?.let { return it }

        // 2. App name starts with the spoken query
        cachedApps.firstOrNull { it.appNameLower.startsWith(query) }?.let { return it }

        // 3. App name contains the spoken query
        cachedApps.firstOrNull { it.appNameLower.contains(query) }?.let { return it }

        // 4. Spoken query contains the app name (e.g. "open the whatsapp app")
        cachedApps.firstOrNull { query.contains(it.appNameLower) }?.let { return it }

        return null
    }

    fun getAllApps(): List<InstalledApp> = cachedApps

    private fun getAllLaunchableApps(): List<InstalledApp> {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        return pm.queryIntentActivities(launcherIntent, 0)
            .mapNotNull { resolveInfo ->
                val appName = resolveInfo.loadLabel(pm).toString()
                val packageName = resolveInfo.activityInfo.packageName
                if (appName.isBlank()) return@mapNotNull null
                InstalledApp(appName = appName, packageName = packageName)
            }
            .sortedBy { it.appNameLower }
            .distinctBy { it.packageName }
    }
}
