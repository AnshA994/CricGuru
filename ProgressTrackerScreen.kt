
package com.cricguru.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.room.Room
import com.cricguru.app.data.CricGuruDatabase
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color


@Composable
fun ProgressTrackerScreen(
    database: CricGuruDatabase,
    userMode: String,
    onBack: () -> Unit,
    onSignUpClick: () -> Unit
) {
    var practiceMinutes by remember { mutableIntStateOf(0) }
    var matchCount by remember { mutableIntStateOf(0) }
    var totalRuns by remember { mutableIntStateOf(0) }
    var totalWickets by remember { mutableIntStateOf(0) }

    LaunchedEffect(database, userMode) {
        if (userMode != "guest") {
            practiceMinutes =
                database.practiceSessionDao().getTotalPracticeMinutes() ?: 0

            matchCount =
                database.matchDao().getAllMatches().size

            totalRuns =
                database.matchDao().getTotalRuns() ?: 0

            totalWickets =
                database.matchDao().getTotalWickets() ?: 0
        } else {
            practiceMinutes = 0
            matchCount = 0
            totalRuns = 0
            totalWickets = 0
        }
    }

    val white = Color(0xFFFFFFFF)
    val grey = Color(0xFFB8C2D1)
    val blue = Color(0xFF1677FF)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF080B12))
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("← Back", color = blue)
        }

        Text(
            "Progress Tracker",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = white
        )

        Spacer(Modifier.height(20.dp))

        if (userMode == "guest") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF151C2A)
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text(
                        "Your Cricket Journey",
                        fontWeight = FontWeight.Bold,
                        color = white,
                        style = MaterialTheme.typography.titleLarge
                    )

                    Spacer(Modifier.height(10.dp))

                    Text(
                        "Your personal progress is available with an account.",
                        color = grey,
                        style = MaterialTheme.typography.bodyLarge
                    )

                    Spacer(Modifier.height(16.dp))

                    Button(
                        onClick = onSignUpClick,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = blue
                        )
                    ) {
                        Text("Sign Up / Log In", color = white)
                    }
                }
            }
        } else {
            ProgressCard(
                "Practice Time",
                "${practiceMinutes / 60} hours ${practiceMinutes % 60} minutes"
            )

            ProgressCard(
                "Matches Played",
                "$matchCount"
            )

            ProgressCard(
                "Total Runs",
                "$totalRuns"
            )

            ProgressCard(
                "Total Wickets",
                "$totalWickets"
            )

            Spacer(Modifier.height(16.dp))

            Text(
                "Keep training consistently. Your recorded activity will appear here.",
                style = MaterialTheme.typography.bodyMedium,
                color = grey
            )
        }
    }
}

@Composable
fun ProgressCard(
    heading: String,
    value: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF151C2A)
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp)
        ) {
            Text(
                heading,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF338BFF)
            )

            Spacer(Modifier.height(8.dp))

            Text(
                value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}
