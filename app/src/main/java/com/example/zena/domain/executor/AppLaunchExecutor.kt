package com.example.zena.domain.executor

import android.content.Context
import android.content.Intent
import com.example.zena.data.model.ZenaIntent
import com.example.zena.data.model.ZenaResult
import com.example.zena.data.repository.InstalledAppRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class AppLaunchExecutor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val appRepository: InstalledAppRepository
) {
    fun execute(intent: ZenaIntent): ZenaResult<String> {
        val spokenAppName = intent.message?.trim()
            ?: return ZenaResult.Error(
                message = "No app name in intent",
                spokenError = "I didn't catch which app to open. Please try again."
            )

        val app = appRepository.findApp(spokenAppName)
            ?: return ZenaResult.Error(
                message = "App not found: $spokenAppName",
                spokenError = "I can't find an app called $spokenAppName on your phone."
            )

        return try {
            val launchIntent = context.packageManager
                .getLaunchIntentForPackage(app.packageName)
                ?.apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
                ?: return ZenaResult.Error(
                    message = "No launch intent for ${app.packageName}",
                    spokenError = "${app.appName} can't be opened right now."
                )

            context.startActivity(launchIntent)
            ZenaResult.Success("Opening ${app.appName}")
        } catch (e: Exception) {
            ZenaResult.Error(
                message = e.message ?: "Launch failed",
                spokenError = "Opening ${app.appName} failed. Please try again."
            )
        }
    }
}
