
package com.cricguru.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Alignment
import com.cricguru.app.data.CricGuruDatabase
import com.cricguru.app.data.Match
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.ui.graphics.Color
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun MatchRecordsScreen(
    database: CricGuruDatabase,
    onBack: () -> Unit,
    userMode: String,
    onSignUpClick: () -> Unit
) {
    val dao = database.matchDao()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var extractedText by remember { mutableStateOf("") }
    var uploadMessage by remember { mutableStateOf("") }
    var isExtracting by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        PDFBoxResourceLoader.init(context)
    }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isExtracting = true
                uploadMessage = "Reading scorecard..."

                val result = withContext(Dispatchers.IO) {
                    extractPdfText(context, uri)
                }

                extractedText = result
                uploadMessage = if (result.isNotBlank()) {
                    "Scorecard extracted. Review the text below."
                } else {
                    "Could not read this PDF."
                }

                isExtracting = false
            }
        }
    }
    val black = Color(0xFF080B12)
    val darkCard = Color(0xFF151C2A)
    val blue = Color(0xFF1677FF)
    val white = Color.White
    val grey = Color(0xFFB8C2D1)

    var showSignUpDialog by remember { mutableStateOf(false) }

    var opponent by remember { mutableStateOf("") }
    var runs by remember { mutableStateOf("") }
    var balls by remember { mutableStateOf("") }
    var wickets by remember { mutableStateOf("") }
    var runsConceded by remember { mutableStateOf("") }
    var overs by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    var matches by remember { mutableStateOf<List<Match>>(emptyList()) }
    var totalRuns by remember { mutableIntStateOf(0) }
    var totalWickets by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf("") }
    var matchFormat by remember { mutableStateOf("T20") }
    var wasOut by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        if (userMode != "guest") {
            matches = dao.getAllMatches()
            totalRuns = dao.getTotalRuns() ?: 0
            totalWickets = dao.getTotalWickets() ?: 0
        }
    }

    var formatExpanded by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = white,
        unfocusedTextColor = white,
        focusedBorderColor = blue,
        unfocusedBorderColor = grey,
        focusedLabelColor = blue,
        unfocusedLabelColor = grey,
        cursorColor = blue
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(black)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("← Back", color = blue)
        }

        Text(
            "Match Records",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = white
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = darkCard
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "IMPORT SCORECARD",
                    color = blue,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Upload a scorecard PDF from CricHeroes or another scoring app.",
                    color = grey
                )

                Button(
                    onClick = {
                        pdfPicker.launch("application/pdf")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isExtracting
                ) {
                    Text(
                        if (isExtracting) "Reading PDF..."
                        else "Upload Scorecard PDF"
                    )
                }

                if (uploadMessage.isNotBlank()) {
                    Text(uploadMessage, color = blue)
                }

                if (extractedText.isNotBlank()) {
                    Text(
                        "EXTRACTED SCORECARD",
                        color = Color(0xFF81C784),
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        extractedText,
                        color = white,
                        fontSize = 12.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = darkCard),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    "CAREER TOTALS",
                    color = blue,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text("Runs: $totalRuns", color = white)
                Text("Wickets: $totalWickets", color = white)
            }
        }

        Spacer(Modifier.height(24.dp))

        Text("Match Format", fontWeight = FontWeight.Bold, color = white)

        Box {
            OutlinedButton(
                onClick = { formatExpanded = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = blue)
            ) {
                Text(matchFormat)
            }

            DropdownMenu(
                expanded = formatExpanded,
                onDismissRequest = { formatExpanded = false },
                modifier = Modifier.background(darkCard)
            ) {
                listOf("T20", "ODI", "Test", "Local / Tennis Ball").forEach {
                    DropdownMenuItem(
                        text = { Text(it, color = white) },
                        onClick = {
                            matchFormat = it
                            formatExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Text("Batting Result", fontWeight = FontWeight.Bold, color = white)

        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(
                selected = wasOut,
                onClick = { wasOut = true },
                colors = RadioButtonDefaults.colors(selectedColor = blue)
            )
            Text("Out", color = white)

            Spacer(Modifier.width(20.dp))

            RadioButton(
                selected = !wasOut,
                onClick = { wasOut = false },
                colors = RadioButtonDefaults.colors(selectedColor = blue)
            )
            Text("Not Out", color = white)
        }

        OutlinedTextField(
            value = opponent,
            onValueChange = { opponent = it },
            label = { Text("Opponent") },
            modifier = Modifier.fillMaxWidth(),
            colors = fieldColors
        )

        OutlinedTextField(
            value = runs,
            onValueChange = { runs = it },
            label = { Text("Runs scored") },
            modifier = Modifier.fillMaxWidth(),
            colors = fieldColors
        )

        OutlinedTextField(
            value = balls,
            onValueChange = { balls = it },
            label = { Text("Balls faced") },
            modifier = Modifier.fillMaxWidth(),
            colors = fieldColors
        )

        OutlinedTextField(
            value = wickets,
            onValueChange = { wickets = it },
            label = { Text("Wickets taken") },
            modifier = Modifier.fillMaxWidth(),
            colors = fieldColors
        )

        OutlinedTextField(
            value = runsConceded,
            onValueChange = { runsConceded = it },
            label = { Text("Runs conceded") },
            modifier = Modifier.fillMaxWidth(),
            colors = fieldColors
        )

        OutlinedTextField(
            value = overs,
            onValueChange = { overs = it },
            label = { Text("Overs bowled (e.g. 4.0)") },
            modifier = Modifier.fillMaxWidth(),
            colors = fieldColors
        )

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Match notes") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
            colors = fieldColors
        )

        if (error.isNotEmpty()) {
            Text(error, color = Color(0xFFFF6B6B))
        }

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = {
                if (userMode == "guest") {
                    showSignUpDialog = true
                    return@Button
                }

                val runsValue = runs.toIntOrNull()
                val ballsValue = balls.toIntOrNull()
                val wicketsValue = wickets.toIntOrNull()
                val oversValue = overs.toDoubleOrNull()
                val runsConcededValue = runsConceded.toIntOrNull()

                if (
                    opponent.isBlank() ||
                    runsValue == null || runsValue < 0 ||
                    ballsValue == null || ballsValue < 0 ||
                    wicketsValue == null || wicketsValue !in 0..10 ||
                    oversValue == null || oversValue < 0 ||
                    runsConcededValue == null || runsConcededValue < 0
                ) {
                    error = "Enter valid match details."
                } else {
                    scope.launch {
                        dao.addMatch(
                            Match(
                                opponent = opponent,
                                runs = runsValue,
                                ballsFaced = ballsValue,
                                wickets = wicketsValue,
                                runsConceded = runsConcededValue,
                                oversBowled = oversValue,
                                notes = notes,
                                matchFormat = matchFormat,
                                wasOut = wasOut
                            )
                        )

                        matches = dao.getAllMatches()
                        totalRuns = dao.getTotalRuns() ?: 0
                        totalWickets = dao.getTotalWickets() ?: 0

                        opponent = ""
                        runs = ""
                        balls = ""
                        wickets = ""
                        overs = ""
                        notes = ""
                        error = ""
                        runsConceded = ""
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = blue)
        ) {
            Text("Save Match", color = white)
        }

        Spacer(Modifier.height(28.dp))

        Text(
            "Previous Matches",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = white
        )

        Spacer(Modifier.height(8.dp))

        if (userMode == "guest") {
            Text(
                "Sign up or log in to save and view your match history.",
                color = grey
            )
        } else if (matches.isEmpty()) {
            Text("No matches recorded yet.", color = grey)
        }

        matches.forEach { match ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                colors = CardDefaults.cardColors(containerColor = darkCard),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            match.opponent,
                            fontWeight = FontWeight.Bold,
                            color = white
                        )

                        Text(
                            "Runs: ${match.runs} | Balls: ${match.ballsFaced}",
                            color = grey
                        )

                        Text(
                            "Wickets: ${match.wickets} | Overs: ${match.oversBowled}",
                            color = grey
                        )

                        val strikeRate =
                            if (match.ballsFaced > 0) {
                                match.runs.toDouble() / match.ballsFaced * 100
                            } else {
                                0.0
                            }

                        val economy =
                            if (match.oversBowled > 0) {
                                match.runsConceded / match.oversBowled
                            } else {
                                0.0
                            }

                        Text(
                            "Strike Rate: ${"%.2f".format(strikeRate)}",
                            color = white
                        )

                        Text(
                            "Bowling Economy: ${"%.2f".format(economy)}",
                            color = white
                        )

                        Text("Format: ${match.matchFormat}", color = grey)

                        Text(
                            if (match.wasOut) "Batting: Out" else "Batting: Not Out",
                            color = grey
                        )

                        if (match.notes.isNotBlank()) {
                            Text(match.notes, color = grey)
                        }
                    }

                    TextButton(
                        onClick = {
                            if (userMode == "guest") {
                                showSignUpDialog = true
                            } else {
                                scope.launch {
                                    dao.deleteMatch(match.id)
                                    matches = dao.getAllMatches()
                                    totalRuns = dao.getTotalRuns() ?: 0
                                    totalWickets = dao.getTotalWickets() ?: 0
                                }
                            }
                        }
                    ) {
                        Text("Delete", color = Color(0xFFFF6B6B))
                    }
                }
            }
        }
    }

    if (showSignUpDialog) {
        AlertDialog(
            onDismissRequest = { showSignUpDialog = false },
            containerColor = darkCard,
            titleContentColor = white,
            textContentColor = grey,
            title = {
                Text("Create an Account")
            },
            text = {
                Text("Sign up or log in to save your match records.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignUpDialog = false
                        onSignUpClick()
                    }
                ) {
                    Text("Sign Up / Log In", color = blue)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSignUpDialog = false }
                ) {
                    Text("Cancel", color = grey)
                }
            }
        )
    }
}
