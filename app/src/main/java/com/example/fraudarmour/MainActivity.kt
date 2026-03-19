package com.example.fraudarmour

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Telephony
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.fraudarmour.ui.theme.FraudarmourTheme

data class ScanResult(
    val riskScore: Int,
    val verdict: String,
    val reasons: List<String>,
    val mlScore: Int
)

class MainActivity : ComponentActivity() {

    private var classifier: OnnxSpamClassifier? = null

    private var messageText by mutableStateOf("")
    private var statusText by mutableStateOf("Ready to scan")

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            val readSmsGranted = permissions[Manifest.permission.READ_SMS] == true
            val postNotificationGranted =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permissions[Manifest.permission.POST_NOTIFICATIONS] == true
                } else {
                    true
                }

            if (readSmsGranted) {
                Toast.makeText(this, "READ_SMS permission granted", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "READ_SMS permission denied", Toast.LENGTH_SHORT).show()
            }

            if (!postNotificationGranted) {
                Toast.makeText(this, "Notification permission denied", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        try {
            classifier = OnnxSpamClassifier(this)
            statusText = if (classifier?.isModelLoaded == true) {
                "AI model connected successfully"
            } else {
                "Rules-only mode active"
            }
        } catch (e: Exception) {
            classifier = null
            statusText = "Rules-only mode active"
        }
        requestNeededPermissions()

        setContent {
            FraudarmourTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    MainScreen()
                }
            }
        }
    }

    private fun requestNeededPermissions() {
        val permissionsToAsk = mutableListOf<String>()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            permissionsToAsk.add(Manifest.permission.READ_SMS)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                permissionsToAsk.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (permissionsToAsk.isNotEmpty()) {
            permissionLauncher.launch(permissionsToAsk.toTypedArray())
        }
    }

    @Composable
    private fun MainScreen() {
        val backgroundBrush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0A1430),
                Color(0xFF081A3A),
                Color(0xFF071E26)
            )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundBrush)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "KageMei",
                color = Color.White,
                fontSize = 34.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Detect suspicious SMS messages quickly",
                color = Color(0xFFD0D6E2),
                fontSize = 16.sp
            )

            Spacer(modifier = Modifier.height(28.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF1D2940)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp)
                ) {
                    Text(
                        text = "Paste SMS here",
                        color = Color.White,
                        fontSize = 18.sp
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    BasicTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        textStyle = TextStyle(
                            color = Color.White,
                            fontSize = 18.sp
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .border(
                                width = 3.dp,
                                color = Color(0xFF22D060),
                                shape = RoundedCornerShape(24.dp)
                            )
                            .background(
                                color = Color(0xFF091632),
                                shape = RoundedCornerShape(24.dp)
                            )
                            .padding(20.dp),
                        decorationBox = { innerTextField ->
                            Box(
                                modifier = Modifier.fillMaxSize()
                            ) {
                                if (messageText.isEmpty()) {
                                    Text(
                                        text = "Enter SMS text to scan...",
                                        color = Color(0xFFBFC7D5),
                                        fontSize = 18.sp
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            if (messageText.isBlank()) {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Please enter a message first",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                openResultScreen(messageText)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp),
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF22D060),
                            contentColor = Color.Black
                        )
                    ) {
                        Text(
                            text = "Scan Now",
                            fontSize = 17.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            Button(
                onClick = { readLatestSmsAndOpenResult() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF4285F4),
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "Read Latest SMS",
                    fontSize = 17.sp
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = {
                    startActivity(Intent(this@MainActivity, SmsHistoryActivity::class.java))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFF44336),
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "View SMS History",
                    fontSize = 17.sp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Status: $statusText",
                color = Color(0xFFEAFBF0),
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    private fun openResultScreen(text: String) {
        val result = analyzeMessage(text)

        val intent = Intent(this, ResultActivity::class.java).apply {
            putExtra("message_text", text)
            putExtra("risk_score", result.riskScore)
            putExtra("verdict", result.verdict)
            putStringArrayListExtra("reasons", ArrayList(result.reasons))
            putExtra("ml_score", result.mlScore)
        }

        startActivity(intent)
    }

    private fun readLatestSmsAndOpenResult() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            Toast.makeText(this, "READ_SMS permission not granted", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val uri: Uri = Telephony.Sms.Inbox.CONTENT_URI

            val cursor = contentResolver.query(
                uri,
                arrayOf(Telephony.Sms.BODY, Telephony.Sms.DATE),
                null,
                null,
                "${Telephony.Sms.DATE} DESC"
            )

            cursor?.use {
                if (it.moveToFirst()) {
                    val bodyIndex = it.getColumnIndex(Telephony.Sms.BODY)

                    if (bodyIndex != -1) {
                        val latestMessage = it.getString(bodyIndex) ?: ""

                        if (latestMessage.isNotBlank()) {
                            statusText = "Latest SMS loaded"
                            messageText = latestMessage
                            openResultScreen(latestMessage)
                        } else {
                            Toast.makeText(this, "Latest SMS is empty", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(this, "SMS body column not found", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this, "No SMS found in inbox", Toast.LENGTH_SHORT).show()
                }
            } ?: run {
                Toast.makeText(this, "Could not read SMS inbox", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error reading SMS: ${e.message}", Toast.LENGTH_LONG).show()
        }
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

        val mlProb = try {
            classifier?.predict(message) ?: 0f
        } catch (e: Exception) {
            0f
        }

        val mlScore = (mlProb * 100).toInt().coerceIn(0, 100)
        val finalScore = ((score * 0.7f) + (mlScore * 0.3f)).toInt().coerceIn(0, 100)

        val verdict = when {
            finalScore >= 75 -> "High Risk"
            finalScore >= 40 -> "Medium Risk"
            else -> "Low Risk"
        }

        if (mlScore >= 70) {
            reasons.add("ML model predicts high spam/fraud probability")
        }

        if (reasons.isEmpty()) {
            reasons.add("No major fraud indicators found")
        }

        return ScanResult(
            riskScore = finalScore,
            verdict = verdict,
            reasons = reasons,
            mlScore = mlScore
        )
    }

    override fun onDestroy() {
        classifier?.close()
        super.onDestroy()
    }
}