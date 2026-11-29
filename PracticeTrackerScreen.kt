
package com.cricguru.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.room.Room
import com.cricguru.app.data.CricGuruDatabase
import com.cricguru.app.data.PracticeSession
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape


@Composable
fun PracticeTrackerScreen(
    database: CricGuruDatabase,
    userMode: String,
    onBack: () -> Unit,
    onSignUpClick: () -> Unit
) {
    val dao = database.practiceSessionDao()
    val scope = rememberCoroutineScope()

    val blue = Color(0xFF1677FF)
    val black = Color(0xFF080B12)
    val cardColor = Color(0xFF151C2A)
    val white = Color.White
    val grey = Color(0xFFB8C2D1)

    var activity by remember { mutableStateOf("Batting") }
    var duration by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    var sessions by remember {
        mutableStateOf<List<PracticeSession>>(emptyList())
    }

    var totalMinutes by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf("") }
    var showSignUpDialog by remember { mutableStateOf(false) }

    LaunchedEffect(dao, userMode) {
        if (userMode != "guest") {
            sessions = dao.getAllSessions()
            totalMinutes = dao.getTotalPracticeMinutes() ?: 0
        } else {
            sessions = emptyList()
            totalMinutes = 0
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(black)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        TextButton(
            onClick = onBack,
            colors = ButtonDefaults.textButtonColors(
                contentColor = blue
            )
        ) {
            Text("← Back")
        }

        Text(
            "Practice Tracker",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = white
        )

        Spacer(Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = cardColor
            )
        ) {
            Column(Modifier.padding(18.dp)) {
                Text(
                    "TOTAL PRACTICE TIME",
                    color = blue,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    if (userMode == "guest") "Sign up to track your time"
                    else "${totalMinutes / 60}h ${totalMinutes % 60}m",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = white
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Text(
            "Add Practice Session",
            fontWeight = FontWeight.Bold,
            color = white
        )

        Spacer(Modifier.height(12.dp))

        Text("Activity", color = grey)

        Spacer(Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Batting", "Bowling", "Fielding", "Fitness")
                .forEach { option ->
                    FilterChip(
                        selected = activity == option,
                        onClick = { activity = option },
                        label = { Text(option) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = blue,
                            selectedLabelColor = white,
                            containerColor = cardColor,
                            labelColor = grey
                        )
                    )
                }
        }

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = duration,
            onValueChange = { duration = it },
            label = { Text("Duration (minutes)") },
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = white,
                unfocusedTextColor = white,
                focusedContainerColor = cardColor,
                unfocusedContainerColor = cardColor,
                focusedBorderColor = blue,
                unfocusedBorderColor = grey,
                focusedLabelColor = blue,
                unfocusedLabelColor = grey,
                cursorColor = blue
            )
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Practice notes") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = white,
                unfocusedTextColor = white,
                focusedContainerColor = cardColor,
                unfocusedContainerColor = cardColor,
                focusedBorderColor = blue,
                unfocusedBorderColor = grey,
                focusedLabelColor = blue,
                unfocusedLabelColor = grey,
                cursorColor = blue
            )
        )

        if (error.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(error, color = Color(0xFFFF6B6B))
        }

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = {
                if (userMode == "guest") {
                    showSignUpDialog = true
                    return@Button
                }

                val minutes = duration.toIntOrNull()

                if (minutes == null || minutes <= 0) {
                    error = "Enter a valid duration."
                } else {
                    scope.launch {
                        dao.addSession(
                            PracticeSession(
                                activity = activity,
                                durationMinutes = minutes,
                                notes = notes
                            )
                        )

                        sessions = dao.getAllSessions()
                        totalMinutes = dao.getTotalPracticeMinutes() ?: 0

                        duration = ""
                        notes = ""
                        error = ""
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = blue,
                contentColor = white
            )
        ) {
            Text("Save Practice Session")
        }

        Spacer(Modifier.height(28.dp))

        Text(
            "Previous Sessions",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = white
        )

        Spacer(Modifier.height(12.dp))

        if (userMode == "guest") {
            Text(
                "Sign up or log in to view your saved practice sessions.",
                color = grey
            )
        } else {
            if (sessions.isEmpty()) {
                Text(
                    "No practice sessions yet.",
                    color = grey
                )
            }

            sessions.forEach { session ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    shape = RoundedCornerShape(15.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = cardColor
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                session.activity,
                                fontWeight = FontWeight.Bold,
                                color = white
                            )

                            Text(
                                "${session.durationMinutes} minutes",
                                color = grey
                            )

                            if (session.notes.isNotBlank()) {
                                Text(
                                    session.notes,
                                    color = grey
                                )
                            }
                        }

                        TextButton(
                            onClick = {
                                if (userMode == "guest") {
                                    showSignUpDialog = true
                                } else {
                                    scope.launch {
                                        dao.deleteSession(session.id)
                                        sessions = dao.getAllSessions()
                                        totalMinutes =
                                            dao.getTotalPracticeMinutes() ?: 0
                                    }
                                }
                            },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = blue
                            )
                        ) {
                            Text("Delete")
                        }
                    }
                }
            }
        }
    }

    if (showSignUpDialog) {
        AlertDialog(
            onDismissRequest = {
                showSignUpDialog = false
            },
            containerColor = cardColor,
            titleContentColor = white,
            textContentColor = grey,
            title = {
                Text("Create an account")
            },
            text = {
                Text(
                    "Sign up or log in to save and manage your practice sessions."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignUpDialog = false
                        onSignUpClick()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = blue
                    )
                ) {
                    Text("Sign Up / Log In")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showSignUpDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = grey
                    )
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
