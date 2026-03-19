package com.example.fraudarmour

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Telephony
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SmsItem(
    val id: String,
    val address: String,
    val body: String,
    val date: Long
)

class SmsHistoryActivity : ComponentActivity() {

    private val smsList = mutableStateListOf<SmsItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                SmsHistoryScreen(
                    smsItems = smsList,
                    onRefresh = { loadSmsHistory() },
                    onDelete = { sms -> deleteSms(sms) }
                )
            }
        }

        loadSmsHistory()
    }

    private fun loadSmsHistory() {
        smsList.clear()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            Toast.makeText(this, "READ_SMS permission not granted", Toast.LENGTH_SHORT).show()
            return
        }

        val cursor = contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI,
            arrayOf("_id", "address", "body", "date"),
            null,
            null,
            "date DESC"
        )

        cursor?.use {
            val idIndex = it.getColumnIndex("_id")
            val addressIndex = it.getColumnIndex("address")
            val bodyIndex = it.getColumnIndex("body")
            val dateIndex = it.getColumnIndex("date")

            while (it.moveToNext()) {
                val id = if (idIndex != -1) it.getString(idIndex) ?: "" else ""
                val address = if (addressIndex != -1) it.getString(addressIndex) ?: "Unknown" else "Unknown"
                val body = if (bodyIndex != -1) it.getString(bodyIndex) ?: "" else ""
                val date = if (dateIndex != -1) it.getLong(dateIndex) else 0L

                smsList.add(
                    SmsItem(
                        id = id,
                        address = address,
                        body = body,
                        date = date
                    )
                )
            }
        }
    }

    private fun deleteSms(sms: SmsItem) {
        try {
            val uri = Uri.parse("content://sms/${sms.id}")
            val rows = contentResolver.delete(uri, null, null)

            if (rows > 0) {
                Toast.makeText(this, "SMS deleted", Toast.LENGTH_SHORT).show()
                loadSmsHistory()
            } else {
                Toast.makeText(
                    this,
                    "Delete failed. On many phones only default SMS app can delete messages.",
                    Toast.LENGTH_LONG
                ).show()
            }
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Delete not allowed on this device. Make app default SMS app to delete.",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmsHistoryScreen(
    smsItems: List<SmsItem>,
    onRefresh: () -> Unit,
    onDelete: (SmsItem) -> Unit
) {
    val formatter = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "SMS History",
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        },
        containerColor = Color(0xFF0F172A)
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0F172A))
                .statusBarsPadding()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            Button(
                onClick = onRefresh,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6))
            ) {
                Text("Refresh SMS", color = Color.White, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (smsItems.isEmpty()) {
                Text(
                    text = "No SMS found",
                    color = Color.White,
                    fontWeight = FontWeight.Medium
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(smsItems) { sms ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2937))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = sms.address.ifBlank { "Unknown Sender" },
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = sms.body,
                                    color = Color(0xFFE5E7EB)
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = formatter.format(Date(sms.date)),
                                    color = Color(0xFF9CA3AF)
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Button(
                                        onClick = { onDelete(sms) },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                                    ) {
                                        Text("Delete", color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}