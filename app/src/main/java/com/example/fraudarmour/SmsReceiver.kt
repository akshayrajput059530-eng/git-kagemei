package com.example.fraudarmour

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isEmpty()) return

        val messageBody = buildString {
            messages.forEach { append(it.messageBody) }
        }

        val result = analyzeMessage(messageBody)

        val openIntent = Intent(context, ResultActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra("message_text", messageBody)
            putExtra("risk_score", result.riskScore)
            putExtra("verdict", result.verdict)
            putStringArrayListExtra("reasons", ArrayList(result.reasons))
            putExtra("ml_score", result.mlScore)
        }

        context.startActivity(openIntent)
    }

    private fun analyzeMessage(message: String): ScanResult {
        var score = 0
        val reasons = mutableListOf<String>()
        val text = message.lowercase()

        if ("urgent" in text || "immediately" in text || "act now" in text) {
            score += 15
            reasons.add("Urgent language detected")
        }

        if ("otp" in text || "password" in text || "pin" in text || "cvv" in text) {
            score += 20
            reasons.add("Sensitive information requested")
        }

        if ("http" in text || "https" in text || "www" in text || "link" in text) {
            score += 20
            reasons.add("Suspicious link detected")
        }

        if ("win" in text || "won" in text || "lottery" in text || "prize" in text || "reward" in text) {
            score += 15
            reasons.add("Fake reward language detected")
        }

        if ("bank" in text || "account" in text || "kyc" in text || "verify" in text || "blocked" in text) {
            score += 15
            reasons.add("Bank/verification wording detected")
        }

        if ("click here" in text || "limited time" in text || "claim now" in text) {
            score += 10
            reasons.add("Common scam phrase detected")
        }

        val finalScore = score.coerceIn(0, 100)

        val verdict = when {
            finalScore >= 75 -> "High Risk"
            finalScore >= 40 -> "Medium Risk"
            else -> "Low Risk"
        }

        if (reasons.isEmpty()) {
            reasons.add("No major fraud indicators found")
        }

        return ScanResult(
            riskScore = finalScore,
            verdict = verdict,
            reasons = reasons,
            mlScore = 0
        )
    }
}