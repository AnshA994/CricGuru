package com.cricguru.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cricguru.app.data.AcademyPracticeSession
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun CoachAttendanceScreen(
    academyName: String,
    onBack: () -> Unit
) {
    val db = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()

    var players by remember {
        mutableStateOf<List<Map<String, String>>>(emptyList())
    }

    var sessions by remember {
        mutableStateOf<List<AcademyPracticeSession>>(emptyList())
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var errorMessage by remember {
        mutableStateOf("")
    }

    val navy = Color(0xFF0B1220)
    val card = Color(0xFF151F32)
    val blue = Color(0xFF3985FF)
    val muted = Color(0xFF9AAAC2)

    LaunchedEffect(academyName) {
        if (academyName.isBlank()) {
            errorMessage = "Academy information is missing."
            isLoading = false
        } else {
            db.collection("users")
                .whereEqualTo("role", "Player")
                .whereEqualTo("academy", academyName)
                .get()
                .addOnSuccessListener { documents ->
                    players = documents.documents.map { document ->
                        mapOf(
                            "id" to document.id,
                            "name" to (document.getString("name") ?: "Unnamed Player")
                        )
                    }
                    isLoading = false
                }
                .addOnFailureListener { exception ->
                    errorMessage = exception.message ?: "Could not load players."
                    isLoading = false
                }
        }
    }

    LaunchedEffect(academyName) {
        db.collection("practiceSessions")
            .whereEqualTo("academy", academyName)
            .whereEqualTo("sessionType", "ACADEMY")
            .get()
            .addOnSuccessListener { documents ->
                sessions = documents.documents.mapNotNull { document ->
                    document.toObject(AcademyPracticeSession::class.java)
                        ?.copy(id = document.id)
                }.filter {
                    !it.isCancelled
                }
            }
            .addOnFailureListener { exception ->
                errorMessage = exception.message
                    ?: "Could not load practice sessions."
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(navy)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("← Back", color = blue)
            }

            Spacer(modifier = Modifier.weight(1f))

            Text(
                "${players.size} Players",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            "Attendance",
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            academyName,
            color = muted,
            fontSize = 14.sp
        )

        when {
            isLoading -> {
                CircularProgressIndicator(color = blue)
            }

            errorMessage.isNotBlank() -> {
                Text(errorMessage, color = Color.Red)
            }

            sessions.isEmpty() -> {
                Text(
                    "No academy practice sessions scheduled.",
                    color = muted
                )
            }
        }

        sessions.forEach { session ->

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = card
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        session.title,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        session.activity,
                        color = muted
                    )

                    Text(
                        "Players",
                        color = blue,
                        fontWeight = FontWeight.Bold
                    )

                    players.forEach { player ->
                        val playerId = player["id"].orEmpty()
                        val isPresent = playerId in session.presentPlayerIds

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                player["name"].orEmpty(),
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )

                            if (isPresent) {
                                Text(
                                    "Present",
                                    color = Color.Green,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                TextButton(
                                    onClick = {
                                        db.collection("practiceSessions")
                                            .document(session.id)
                                            .update(
                                                "presentPlayerIds",
                                                com.google.firebase.firestore.FieldValue
                                                    .arrayUnion(playerId)
                                            )
                                            .addOnSuccessListener {
                                                sessions = sessions.map { currentSession ->
                                                    if (currentSession.id == session.id) {
                                                        currentSession.copy(
                                                            presentPlayerIds =
                                                                currentSession.presentPlayerIds + playerId
                                                        )
                                                    } else {
                                                        currentSession
                                                    }
                                                }
                                            }
                                            .addOnFailureListener { exception ->
                                                errorMessage = exception.message
                                                    ?: "Could not update attendance."
                                            }
                                    }
                                ) {
                                    Text("Mark Present", color = blue)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}