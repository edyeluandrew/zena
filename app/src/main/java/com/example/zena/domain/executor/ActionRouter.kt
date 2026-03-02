package com.example.zena.domain.executor

import com.example.zena.data.model.ActionType
import com.example.zena.data.model.ZenaIntent
import com.example.zena.data.model.ZenaResult
import javax.inject.Inject

class ActionRouter @Inject constructor(
    private val callExecutor: CallExecutor,
    private val smsExecutor: SmsExecutor,
    private val appLaunchExecutor: AppLaunchExecutor,
    private val whatsAppExecutor: WhatsAppExecutor
) {
    suspend fun route(intent: ZenaIntent): ZenaResult<String> {
        return when (intent.action) {
            ActionType.MAKE_CALL -> callExecutor.execute(intent)
            ActionType.SEND_SMS -> smsExecutor.execute(intent)
            ActionType.SEND_WHATSAPP -> whatsAppExecutor.execute(intent)
            ActionType.OPEN_APP -> appLaunchExecutor.execute(intent)
            ActionType.SEND_MONEY,
            ActionType.CHECK_BALANCE,
            ActionType.BUY_DATA,
            ActionType.BUY_AIRTIME -> ZenaResult.Error(
                message = "USSD actions in Phase 2",
                spokenError = "That feature is coming in the next version. Stay tuned."
            )
            ActionType.UNKNOWN -> ZenaResult.Error(
                message = "Unknown intent",
                spokenError = "I didn't understand that. Please try again."
            )
            else -> ZenaResult.Error(
                message = "Not implemented: ${intent.action}",
                spokenError = "That feature isn't ready yet. Coming soon."
            )
        }
    }
}
