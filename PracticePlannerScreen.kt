package com.cricguru.app

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.room.Room
import com.cricguru.app.data.CricGuruDatabase
import com.cricguru.app.data.PracticePlan
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.cricguru.app.data.AcademyPracticeSession

@Composable
fun PracticePlannerScreen(
    database: CricGuruDatabase,
    userMode: String,
    onBack: () -> Unit,
    onSignUpClick: () -> Unit
) {
    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    val currentUid = auth.currentUser?.uid
    val scope = rememberCoroutineScope()

    var academyName by remember { mutableStateOf("") }
    var accountRole by remember { mutableStateOf("") }

    var title by remember { mutableStateOf("") }
    var activity by remember { mutableStateOf("Batting") }
    var duration by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    var selectedDate by remember {
        mutableLongStateOf(System.currentTimeMillis())
    }

    var plans by remember {
        mutableStateOf<List<AcademyPracticeSession>>(emptyList())
    }

    var academyEvents by remember {
        mutableStateOf<List<AcademyCalendarEvent>>(emptyList())
    }

    var selectedPlannerTab by remember {
        mutableStateOf("Practice")
    }

    var error by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var showSignUpDialog by remember { mutableStateOf(false) }

    val blue = Color(0xFF1677FF)
    val black = Color(0xFF080B12)
    val cardColor = Color(0xFF151C2A)
    val white = Color.White
    val grey = Color(0xFFB8C2D1)

    val dateFormat = remember {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    }

    // LOAD USER PROFILE
    LaunchedEffect(currentUid) {
        if (currentUid != null) {
            db.collection("users")
                .document(currentUid)
                .get()
                .addOnSuccessListener { document ->
                    academyName = document.getString("academy") ?: ""
                    accountRole = document.getString("role") ?: "Player"
                }
        }
    }

    // LOAD PRACTICE SESSIONS AND ACADEMY EVENTS
    LaunchedEffect(currentUid, academyName, accountRole, userMode) {

        if (userMode == "guest" || currentUid == null) {
            plans = emptyList()
            academyEvents = emptyList()
        } else {

            val personalQuery = db.collection("practiceSessions")
                .whereEqualTo("ownerUid", currentUid)
                .whereEqualTo("sessionType", "PERSONAL")
                .get()

            personalQuery.addOnSuccessListener { personalDocuments ->

                val personalPlans = personalDocuments.documents.mapNotNull { document ->
                    document.toObject(AcademyPracticeSession::class.java)
                        ?.copy(id = document.id)
                }.filter {
                    it.sessionType == "PERSONAL" && !it.isCancelled
                }

                if (academyName.isBlank()) {
                    plans = personalPlans
                } else {
                    db.collection("practiceSessions")
                        .whereEqualTo("academy", academyName)
                        .whereEqualTo("sessionType", "ACADEMY")
                        .get()
                        .addOnSuccessListener { academyDocuments ->

                            val academyPlans = academyDocuments.documents.mapNotNull { document ->
                                document.toObject(AcademyPracticeSession::class.java)
                                    ?.copy(id = document.id)
                            }.filter {
                                it.sessionType == "ACADEMY" && !it.isCancelled
                            }

                            val visibleAcademyPlans =
                                if (accountRole == "Player") {
                                    academyPlans.filter {
                                        currentUid !in it.presentPlayerIds
                                    }
                                } else {
                                    academyPlans
                                }

                            plans = (visibleAcademyPlans + personalPlans)
                                .distinctBy { it.id }
                        }
                        .addOnFailureListener {
                            error = "Could not load academy sessions."
                        }
                }
            }.addOnFailureListener {
                error = "Could not load personal plans."
            }

            if (academyName.isNotBlank()) {
                db.collection("academyEvents")
                    .whereEqualTo("academy", academyName)
                    .get()
                    .addOnSuccessListener { documents ->

                        academyEvents = documents.documents.map { document ->
                            AcademyCalendarEvent(
                                id = document.id,
                                title = document.getString("title") ?: "",
                                type = document.getString("type") ?: "",
                                opponentOrLevel = document.getString("opponentOrLevel") ?: "",
                                venue = document.getString("venue") ?: "",
                                eventDate = document.getString("eventDate") ?: "",
                                registrationDeadline = document.getString("registrationDeadline") ?: "",
                                playerIds = document.get("playerIds") as? List<String>
                                    ?: emptyList()
                            )
                        }
                    }
                    .addOnFailureListener {
                        error = "Could not load academy events."
                    }
            } else {
                academyEvents = emptyList()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(black)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {

        // BACK BUTTON
        TextButton(
            onClick = onBack,
            colors = ButtonDefaults.textButtonColors(
                contentColor = blue
            )
        ) {
            Text("← Back")
        }

        Text(
            "Planner",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = white
        )

        Spacer(Modifier.height(16.dp))

        // MAIN TABS
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Button(
                onClick = {
                    selectedPlannerTab = "Practice"
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedPlannerTab == "Practice") {
                        blue
                    } else {
                        cardColor
                    },
                    contentColor = white
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Practice Planner")
            }

            Button(
                onClick = {
                    selectedPlannerTab = "Events"
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedPlannerTab == "Events") {
                        blue
                    } else {
                        cardColor
                    },
                    contentColor = white
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Matches & Trials")
            }
        }

        Spacer(Modifier.height(20.dp))

        // ==========================================
        // PRACTICE PLANNER TAB
        // ==========================================

        if (selectedPlannerTab == "Practice") {

            Text(
                "Practice Calendar",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = white
            )

            Spacer(Modifier.height(12.dp))

            Surface(
                color = cardColor,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                PracticeCalendar(
                    plans = plans,
                    academyEvents = emptyList(),
                    selectedDate = selectedDate,
                    onDateClick = { date ->
                        selectedDate = date
                    }
                )
            }

            // SELECTED DATE
            val selectedCalendar = Calendar.getInstance().apply {
                timeInMillis = selectedDate
            }

            val selectedPlans = plans.filter { plan ->
                val planCalendar = Calendar.getInstance().apply {
                    timeInMillis = plan.plannedDate
                }

                planCalendar.get(Calendar.YEAR) ==
                        selectedCalendar.get(Calendar.YEAR) &&
                        planCalendar.get(Calendar.DAY_OF_YEAR) ==
                        selectedCalendar.get(Calendar.DAY_OF_YEAR)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {

                Text(
                    text = "Sessions for ${
                        SimpleDateFormat(
                            "dd MMMM yyyy",
                            Locale.getDefault()
                        ).format(Date(selectedDate))
                    }",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = white
                )

                if (selectedPlans.isEmpty()) {

                    Text(
                        text = "No sessions planned for this day.",
                        modifier = Modifier.padding(top = 8.dp),
                        color = grey
                    )

                } else {

                    selectedPlans.forEach { plan ->

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = cardColor
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {

                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {

                                    Text(
                                        plan.title,
                                        fontWeight = FontWeight.Bold,
                                        color = white
                                    )

                                    Text(
                                        "${plan.activity} • ${plan.durationMinutes} min",
                                        color = grey
                                    )
                                }

                                Checkbox(
                                    checked = plan.isCompleted,
                                    onCheckedChange = { completed ->

                                        if (userMode == "guest") {
                                            showSignUpDialog = true
                                        } else {
                                            scope.launch {
                                                db.collection("practiceSessions")
                                                    .document(plan.id)
                                                    .update("isCompleted", completed)
                                                    .addOnSuccessListener {
                                                        plans = plans.map {
                                                            if (it.id == plan.id) {
                                                                it.copy(isCompleted = completed)
                                                            } else {
                                                                it
                                                            }
                                                        }
                                                    }
                                                    .addOnFailureListener {
                                                        error = "Could not update session."
                                                    }
                                            }
                                        }
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = blue,
                                        uncheckedColor = grey,
                                        checkmarkColor = white
                                    )
                                )

                                IconButton(
                                    onClick = {

                                        if (userMode == "guest") {
                                            showSignUpDialog = true
                                        } else {
                                            scope.launch {
                                                db.collection("practiceSessions")
                                                    .document(plan.id)
                                                    .delete()
                                                    .addOnSuccessListener {
                                                        plans = plans.filter {
                                                            it.id != plan.id
                                                        }
                                                    }
                                                    .addOnFailureListener {
                                                        error = "Could not delete session."
                                                    }
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete session",
                                        tint = Color(0xFFFF6B6B)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // CREATE TRAINING SESSION
            Text(
                "Plan a Training Session",
                fontWeight = FontWeight.Bold,
                color = white,
                fontSize = 19.sp
            )

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Session title") },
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

            Box {

                OutlinedButton(
                    onClick = { expanded = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = blue
                    )
                ) {
                    Text(activity)
                }

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    modifier = Modifier.background(cardColor)
                ) {

                    listOf(
                        "Batting",
                        "Bowling",
                        "Fielding",
                        "Fitness"
                    ).forEach { option ->

                        DropdownMenuItem(
                            text = {
                                Text(option, color = white)
                            },
                            onClick = {
                                activity = option
                                expanded = false
                            }
                        )
                    }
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

            OutlinedButton(
                onClick = {

                    val calendar = Calendar.getInstance()
                    calendar.timeInMillis = selectedDate

                    DatePickerDialog(
                        context,
                        { _, year, month, day ->

                            calendar.set(year, month, day, 12, 0, 0)
                            calendar.set(Calendar.MILLISECOND, 0)
                            selectedDate = calendar.timeInMillis

                        },
                        calendar.get(Calendar.YEAR),
                        calendar.get(Calendar.MONTH),
                        calendar.get(Calendar.DAY_OF_MONTH)
                    ).show()
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = blue
                )
            ) {
                Text("Date: ${dateFormat.format(Date(selectedDate))}")
            }

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Training goals / notes") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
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

                    val durationValue = duration.toIntOrNull()

                    if (
                        title.isBlank() ||
                        durationValue == null ||
                        durationValue <= 0
                    ) {
                        error = "Enter a title and valid duration."
                    } else {

                        scope.launch {

                            val sessionRef = db.collection("practiceSessions").document()

                            val isCoach = accountRole == "Coach"

                            if (isCoach && academyName.isBlank()) {
                                error = "Your account is not linked to an academy."
                                return@launch
                            }

                            val session = AcademyPracticeSession(
                                id = sessionRef.id,
                                academy = if (isCoach) academyName else "",
                                coachId = if (isCoach) currentUid.orEmpty() else "",
                                ownerUid = if (isCoach) "" else currentUid.orEmpty(),
                                sessionType = if (isCoach) "ACADEMY" else "PERSONAL",
                                coachName = if (isCoach) {
                                    auth.currentUser?.displayName ?: ""
                                } else {
                                    ""
                                },
                                title = title,
                                activity = activity,
                                plannedDate = selectedDate,
                                durationMinutes = durationValue,
                                notes = notes
                            )

                            sessionRef.set(
                                mapOf(
                                    "id" to session.id,
                                    "academy" to session.academy,
                                    "coachId" to session.coachId,
                                    "ownerUid" to session.ownerUid,
                                    "sessionType" to session.sessionType,
                                    "coachName" to session.coachName,
                                    "title" to session.title,
                                    "activity" to session.activity,
                                    "plannedDate" to session.plannedDate,
                                    "durationMinutes" to session.durationMinutes,
                                    "notes" to session.notes,
                                    "presentPlayerIds" to emptyList<String>(),
                                    "isCancelled" to false,
                                    "isCompleted" to false
                                )
                            )
                                .addOnSuccessListener {

                                    plans = plans + session
                                    title = ""
                                    duration = ""
                                    notes = ""
                                    error = ""
                                }
                                .addOnFailureListener { exception ->

                                    error = """
                                        Save failed: ${exception.localizedMessage}
                                        Role: $accountRole
                                        Academy: $academyName
                                        UID: $currentUid
                                        Auth UID: ${auth.currentUser?.uid}
                                    """.trimIndent()
                                }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = blue,
                    contentColor = white
                )
            ) {
                Text("Save Training Plan")
            }

            Spacer(Modifier.height(28.dp))

            // MY TRAINING PLANS
            Text(
                "My Training Plans",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = white
            )

            Spacer(Modifier.height(10.dp))

            if (userMode == "guest") {

                Text(
                    "Sign up or log in to save and view your training plans.",
                    color = grey
                )

            } else {

                if (plans.isEmpty()) {
                    Text(
                        "No training plans yet.",
                        color = grey
                    )
                }

                plans.forEach { plan ->

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = cardColor
                        ),
                        shape = RoundedCornerShape(15.dp)
                    ) {

                        Column(Modifier.padding(16.dp)) {

                            Text(
                                plan.title,
                                fontWeight = FontWeight.Bold,
                                color = white
                            )

                            Text(
                                "${plan.activity} • ${plan.durationMinutes} minutes",
                                color = grey
                            )

                            Text(
                                dateFormat.format(Date(plan.plannedDate)),
                                color = grey
                            )

                            if (plan.notes.isNotBlank()) {
                                Text(plan.notes, color = grey)
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {

                                Checkbox(
                                    checked = plan.isCompleted,
                                    onCheckedChange = { checked ->

                                        scope.launch {
                                            db.collection("practiceSessions")
                                                .document(plan.id)
                                                .update("isCompleted", checked)
                                                .addOnSuccessListener {

                                                    plans = plans.map {
                                                        if (it.id == plan.id) {
                                                            it.copy(isCompleted = checked)
                                                        } else {
                                                            it
                                                        }
                                                    }
                                                }
                                                .addOnFailureListener {
                                                    error = "Could not update session."
                                                }
                                        }
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = blue,
                                        uncheckedColor = grey,
                                        checkmarkColor = white
                                    )
                                )

                                Text(
                                    if (plan.isCompleted) "Completed"
                                    else "Mark completed",
                                    color = grey,
                                    modifier = Modifier.padding(top = 12.dp)
                                )

                                Spacer(Modifier.weight(1f))

                                TextButton(
                                    onClick = {

                                        scope.launch {
                                            db.collection("practiceSessions")
                                                .document(plan.id)
                                                .delete()
                                                .addOnSuccessListener {
                                                    plans = plans.filter {
                                                        it.id != plan.id
                                                    }
                                                }
                                                .addOnFailureListener {
                                                    error = "Could not delete session."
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
        }

        // ==========================================
        // MATCHES AND TRIALS TAB
        // ==========================================

        else {

            Text(
                "Academy Matches & Trials",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = white
            )

            Spacer(Modifier.height(8.dp))

            Text(
                "Matches and trials created by your academy coach.",
                color = grey,
                fontSize = 13.sp
            )

            Spacer(Modifier.height(16.dp))

            if (userMode == "guest") {

                Text(
                    "Sign up or log in to view academy events.",
                    color = grey
                )

            } else if (academyEvents.isEmpty()) {

                Text(
                    "No matches or trials have been added yet.",
                    color = grey
                )

            } else {

                // MATCHES FIRST, THEN TRIALS
                val sortedEvents = academyEvents.sortedWith(
                    compareBy<AcademyCalendarEvent> {
                        if (it.type == "MATCH") 0 else 1
                    }.thenBy {
                        it.eventDate
                    }
                )

                sortedEvents.forEach { event ->

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 7.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = cardColor
                        ),
                        shape = RoundedCornerShape(15.dp)
                    ) {

                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {

                            Text(
                                text = if (event.type == "MATCH") {
                                    "MATCH"
                                } else {
                                    "TRIAL"
                                },
                                color = if (event.type == "MATCH") {
                                    Color(0xFF65A9FF)
                                } else {
                                    Color(0xFFC49AE8)
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )

                            Spacer(Modifier.height(6.dp))

                            Text(
                                event.title,
                                color = white,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(Modifier.height(6.dp))

                            Text(
                                if (event.type == "MATCH") {
                                    "Opponent: ${event.opponentOrLevel}"
                                } else {
                                    "Level: ${event.opponentOrLevel}"
                                },
                                color = grey
                            )

                            Text(
                                "Date: ${event.eventDate}",
                                color = grey
                            )

                            Text(
                                "Venue: ${event.venue}",
                                color = grey
                            )

                            if (
                                event.type == "TRIAL" &&
                                event.registrationDeadline.isNotBlank()
                            ) {
                                Text(
                                    "Registration deadline: ${event.registrationDeadline}",
                                    color = grey
                                )
                            }

                            Spacer(Modifier.height(10.dp))

                            Text(
                                "Selected players: ${event.playerIds.size}",
                                color = white,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }

    // SIGN UP DIALOG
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
                    "Sign up or log in to save, complete and manage your training plans."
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