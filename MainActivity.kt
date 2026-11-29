package com.cricguru.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cricguru.app.ui.theme.CricGuruTheme
import androidx.room.Room
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.cricguru.app.data.Player
import com.cricguru.app.data.CricGuruDatabase
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import com.cricguru.app.data.WishlistDao
import com.cricguru.app.data.WishlistItem
import com.cricguru.app.data.Academy
import com.cricguru.app.data.AcademyDao
import com.cricguru.app.data.bengaluruAcademies
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import android.location.Location
import android.location.Location as AndroidLocation
import android.content.Context
import android.location.Geocoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import android.content.Intent
import android.graphics.Color.blue
import android.net.Uri
import com.cricguru.app.data.additionalBengaluruAcademies
import com.cricguru.app.ui.theme.*
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.ui.graphics.vector.ImageVector
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import android.os.Build
import androidx.compose.foundation.*
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import com.cricguru.app.CoachMenuCard


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CricGuruTheme {
                CricGuruApp()
            }
        }
    }
}

private val Navy = Color(0xFF080B12)
private val Orange = Color(0xFF1677FF)
private val Background = Color(0xFF080B12)

@Composable
fun CricGuruApp() {

    val context = LocalContext.current

    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            // Permission result
        }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permission = Manifest.permission.POST_NOTIFICATIONS

            if (ContextCompat.checkSelfPermission(
                    context,
                    permission
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(permission)
            }
        }
    }

    val auth = remember {
        com.google.firebase.auth.FirebaseAuth.getInstance()
    }

    var currentScreen by remember {
        mutableStateOf(
            if (auth.currentUser != null) "home" else "welcome"
        )
    }
    var selectedCoachPlayerId by remember {
        mutableStateOf("")
    }

    var accountRole by remember {
        mutableStateOf("Player")
    }

    var coachAcademy by remember {
        mutableStateOf("")
    }


    LaunchedEffect(auth.currentUser?.uid) {
        val uid = auth.currentUser?.uid

        if (uid != null) {

            // Register FCM device token
            com.google.firebase.messaging.FirebaseMessaging
                .getInstance()
                .token
                .addOnSuccessListener { token ->

                    val tokenData = hashMapOf(
                        "token" to token,
                        "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                    )

                    FirebaseFirestore.getInstance()
                        .collection("users")
                        .document(uid)
                        .collection("fcmTokens")
                        .document("android")
                        .set(tokenData)
                        .addOnFailureListener { error ->
                            android.util.Log.e(
                                "FCM_TOKEN",
                                "Firestore save failed",
                                error
                            )
                        }
                }
                .addOnFailureListener { error ->
                    android.util.Log.e(
                        "FCM_TOKEN",
                        "Token retrieval failed",
                        error
                    )
                }

            // Load account role and academy
            val userRef = FirebaseFirestore.getInstance()
                .collection("users")
                .document(uid)

            userRef.get()
                .addOnSuccessListener { document ->

                    accountRole = document.getString("role") ?: "Player"

                    val savedAcademy = document.getString("academy") ?: ""

                    if (accountRole == "Coach" && savedAcademy.isBlank()) {
                        userRef.update(
                            "academy",
                            "Kumar Cricket Academy"
                        ).addOnSuccessListener {
                            coachAcademy = "Kumar Cricket Academy"
                        }
                    } else {
                        coachAcademy = savedAcademy
                    }
                }
        }
    }


    var selectedAcademy by remember {
        mutableStateOf<Academy?>(null)
    }

    var userMode by remember {
        mutableStateOf(
            if (auth.currentUser != null) "registered" else "guest"
        )
    }


    val database = remember {
        Room.databaseBuilder(
            context.applicationContext,
            CricGuruDatabase::class.java,
            "cricguru_database"
        )
            .addMigrations(
                CricGuruDatabase.MIGRATION_1_2,
                CricGuruDatabase.MIGRATION_2_3,
                CricGuruDatabase.MIGRATION_3_4,
                CricGuruDatabase.MIGRATION_4_5,
                CricGuruDatabase.MIGRATION_5_6,
                CricGuruDatabase.MIGRATION_6_7,
                CricGuruDatabase.MIGRATION_7_8,
                CricGuruDatabase.MIGRATION_8_9,
                CricGuruDatabase.MIGRATION_9_10
            )
            .build()
    }

    val wishlistDao = database.wishlistDao()
    val academyDao = database.academyDao()
    LaunchedEffect(academyDao) {
        (bengaluruAcademies + additionalBengaluruAcademies).forEach { academy ->
            if (!academyDao.academyExists(academy.name, academy.address)) {
                academyDao.addAcademy(academy)
            }
        }
    }


    var player by remember { mutableStateOf<Player?>(null) }

    LaunchedEffect(database, currentScreen) {
        if (currentScreen == "home") {
            player = database.playerDao().getPlayer()
        }
    }

    when (currentScreen) {

        "welcome" -> {
            WelcomeScreen(
                onGuestClick = {
                    userMode = "guest"
                    currentScreen = "home"
                },
                onSignUpClick = {
                    currentScreen = "signup"
                },
                onLoginClick = {
                    currentScreen = "login"
                }
            )
        }

        "signup" -> {
            SignUpScreen(
                onBack = {
                    currentScreen = "welcome"
                },
                onSignUpSuccess = {
                    userMode = "registered"
                    currentScreen = "home"
                }
            )
        }

        "login" -> {
            LoginScreen(
                onBack = {
                    currentScreen = "welcome"
                },
                onLoginSuccess = {
                    userMode = "registered"
                    currentScreen = "home"
                }
            )
        }

        "home" -> {
            if (accountRole == "Coach") {
                CoachDashboard(
                    onPlayersClick = {
                        currentScreen = "coachPlayers"
                    },
                    onLeaguesClick = {
                        currentScreen = "leagues"
                    },
                    onLeaderboardClick = {
                        currentScreen = "leaderboard"
                    },
                    onVideoAnalysisClick = {
                        currentScreen = "coachVideos"
                    },
                    onReportsClick = {
                        currentScreen = "coachReports"
                    },
                    onAttendanceClick = {
                        currentScreen = "coachAttendance"
                    },
                    onPracticePlannerClick = {
                        currentScreen = "planner"
                    },
                    onMatchesClick = {
                        currentScreen = "coach_matches"
                    },
                    onLogoutClick = {
                        auth.signOut()
                        accountRole = "Player"
                        userMode = "guest"
                        currentScreen = "welcome"
                    },
                    academyName = coachAcademy,
                )
            } else {
                CricGuruHome(
                    player = player,
                    onProfileClick = { currentScreen = "profile" },
                    onPracticeClick = { currentScreen = "practice" },
                    onMatchesClick = { currentScreen = "match_records" },
                    onProgressClick = { currentScreen = "progress" },
                    onPlannerClick = { currentScreen = "planner" },
                    onStoreClick = { currentScreen = "store" },
                    onAcademiesClick = { currentScreen = "academies" },
                    onLeaguesClick = { currentScreen = "leagues" },
                    onLeaderboardClick = { currentScreen = "leaderboard" },
                    userMode = userMode,
                    onLogoutClick = {
                        auth.signOut()
                        userMode = "guest"
                        currentScreen = "welcome"
                    }
                )
            }
        }

        "coachPlayers" -> {
            CoachPlayersScreen(
                academyName = coachAcademy,
                onBack = {
                    currentScreen = "home"
                },
                onPlayerClick = { playerId ->
                    selectedCoachPlayerId = playerId
                    currentScreen = "coachPlayerProfile"
                }
            )
        }

        "coachPlayerProfile" -> {
            CoachPlayerProfileScreen(
                playerId = selectedCoachPlayerId,
                academyName = coachAcademy,
                onBack = {
                    currentScreen = "coachPlayers"
                }
            )
        }

        "leagues" -> {
            AcademyLeaguesScreen(
                academyName = coachAcademy,
                isCoach = accountRole == "Coach",
                onBack = {
                    currentScreen = "home"
                }
            )
        }

        "leaderboard" -> {
            LeaderboardScreen(
                academyName = coachAcademy,
                onBack = {
                    currentScreen = "home"
                }
            )
        }

        "coachReports" -> {
            CoachPerformanceReportsScreen(
                academyName = coachAcademy,
                onBack = {
                    currentScreen = "home"
                }
            )
        }

        "coachAttendance" -> {
            CoachAttendanceScreen(
                academyName = coachAcademy,
                onBack = {
                    currentScreen = "home"
                }
            )
        }

        "coach_matches" -> {
            CoachMatchesScreen(
                academyName = coachAcademy,
                onBack = {
                    currentScreen = "home"
                }
            )
        }

        "store" -> {
            StoreScreen(
                player = player,
                wishlistDao = wishlistDao,
                userMode = userMode,
                onBack = { currentScreen = "home" },
                onWishlistClick = { currentScreen = "wishlist" },
                onSignUpClick = {
                    currentScreen = "signup"
                }
            )
        }

        "wishlist" -> {
            WishlistScreen(
                wishlistDao = wishlistDao,
                userMode = userMode,
                onBack = { currentScreen = "store" },
                onSignUpClick = {
                    currentScreen = "signup"
                }
            )
        }

        "academies" -> {
            AcademyScreen(
                academyDao = academyDao,
                onBack = {
                    currentScreen = "home"
                },
                onAcademyClick = { academy ->
                    selectedAcademy = academy
                    currentScreen = "academyProfile"
                }
            )
        }

        "academyProfile" -> {
            selectedAcademy?.let { academy ->
                AcademyProfileScreen(
                    academy = academy,
                    onBack = {
                        currentScreen = "academies"
                    }
                )
            }
        }

        "matches" -> {
            MatchRecordsScreen(
                database = database,
                onBack = { currentScreen = "home" },
                userMode = userMode,
                onSignUpClick = {
                    currentScreen = "signup"
                }
            )
        }

        "match_records" -> {
            MatchRecordsScreen(
                onBack = { currentScreen = "home" }
            )
        }

        "profile" -> {
            PlayerProfile(
                database = database,
                userMode = userMode,
                onBack = { currentScreen = "home" },
                onSignUpClick = {
                    currentScreen = "signup"
                }
            )
        }

        "practice" -> {
            PracticeTrackerScreen(
                database = database,
                userMode = userMode,
                onBack = { currentScreen = "home" },
                onSignUpClick = {
                    currentScreen = "signup"
                }
            )
        }

        "progress" -> {
            ProgressTrackerScreen(
                database = database,
                userMode = userMode,
                onBack = { currentScreen = "home" },
                onSignUpClick = { currentScreen = "signup" }
            )
        }

        "planner" -> {
            PracticePlannerScreen(
                database = database,
                userMode = userMode,
                onBack = { currentScreen = "home" },
                onSignUpClick = {
                    currentScreen = "signup"
                }
            )
        }


    }
}


@Composable
fun WelcomeScreen(
    onGuestClick: () -> Unit,
    onSignUpClick: () -> Unit,
    onLoginClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF080B12))
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.nxtinnings_logo),
            contentDescription = "NXTinnings Logo",
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp),
            contentScale = ContentScale.Fit
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Your journey to better cricket starts here.",
            fontSize = 16.sp,
            color = Color.LightGray
        )

        Spacer(modifier = Modifier.height(48.dp))

        Button(
            onClick = onSignUpClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF1677FF)
            )
        ) {
            Text("Sign Up", color = Color.White)
        }

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedButton(
            onClick = onLoginClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = Color.White
            )
        ) {
            Text("Log In")
        }

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedButton(
            onClick = onGuestClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = Color.White
            )
        ) {
            Text("Continue as Guest")
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Explore NXTinnings. Create an account to save your progress.",
            fontSize = 12.sp,
            color = Color.Gray
        )
    }
}


@Composable
fun SignUpScreen(
    onBack: () -> Unit,
    onSignUpSuccess: () -> Unit
) {
    val auth = remember { com.google.firebase.auth.FirebaseAuth.getInstance() }
    val context = LocalContext.current
    var selectedRole by remember { mutableStateOf("Player") }
    var coachAcademy by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPassword by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var coachName by remember { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Join NXTinnings",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Navy
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Create an account to save your cricket journey.",
            color = Color.Gray,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "I am registering as:",
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(
                    selected = selectedRole == "Player",
                    onClick = { selectedRole = "Player" }
                )
                Text("Player", color = Color.White)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(
                    selected = selectedRole == "Coach",
                    onClick = { selectedRole = "Coach" }
                )
                Text("Coach", color = Color.White)
            }

            if (selectedRole == "Coach") {
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = coachAcademy,
                    onValueChange = {
                        coachAcademy = it
                        errorMessage = ""
                    },
                    label = { Text("Academy Name") },
                    placeholder = { Text("Enter your academy name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = coachName,
            onValueChange = { coachName = it },
            label = { Text("Full Name") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
                errorMessage = ""
            },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                errorMessage = ""
            },
            label = { Text("Password") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = if (passwordVisible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            trailingIcon = {
                IconButton(
                    onClick = {
                        passwordVisible = !passwordVisible
                    }
                ) {
                    Icon(
                        imageVector = if (passwordVisible) {
                            Icons.Default.VisibilityOff
                        } else {
                            Icons.Default.Visibility
                        },
                        contentDescription = "Toggle password visibility",
                        tint = Color.White
                    )
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = confirmPassword,
            onValueChange = {
                confirmPassword = it
                errorMessage = ""
            },
            label = { Text("Confirm Password") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = if (confirmPasswordVisible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            trailingIcon = {
                IconButton(
                    onClick = {
                        confirmPasswordVisible = !confirmPasswordVisible
                    }
                ) {
                    Icon(
                        imageVector = if (confirmPasswordVisible) {
                            Icons.Default.VisibilityOff
                        } else {
                            Icons.Default.Visibility
                        },
                        contentDescription = "Toggle confirm password visibility",
                        tint = Color.White
                    )
                }
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (errorMessage.isNotBlank()) {
            Text(
                text = errorMessage,
                color = Color.Red,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        Button(
            onClick = {
                when {
                    email.isBlank() ->
                        errorMessage = "Please enter your email."

                    selectedRole == "Coach" && coachAcademy.isBlank() ->
                        errorMessage = "Please enter your academy name."

                    password.length < 6 ->
                        errorMessage = "Password must be at least 6 characters."

                    password != confirmPassword ->
                        errorMessage = "Passwords do not match."


                    else -> {
                        isLoading = true
                        errorMessage = ""

                        auth.createUserWithEmailAndPassword(
                            email.trim(),
                            password
                        ).addOnCompleteListener { task ->
                            isLoading = false

                            if (task.isSuccessful) {
                                val user = task.result?.user

                                if (user == null) {
                                    errorMessage =
                                        "Account created, but user details could not be loaded."
                                    return@addOnCompleteListener
                                }

                                val userData = hashMapOf(
                                    "uid" to user.uid,
                                    "email" to user.email,
                                    "name" to coachName.trim(),
                                    "role" to selectedRole,
                                    "academy" to coachAcademy.trim(),
                                    "createdAt" to FieldValue.serverTimestamp(),
                                )

                                com.google.firebase.firestore.FirebaseFirestore
                                    .getInstance()
                                    .collection("users")
                                    .document(user.uid)
                                    .set(userData)
                                    .addOnSuccessListener {
                                        onSignUpSuccess()
                                    }
                                    .addOnFailureListener { exception ->
                                        errorMessage =
                                            "Profile saving failed: ${exception.localizedMessage}"
                                    }

                            } else {
                                errorMessage = task.exception?.localizedMessage
                                    ?: "Account creation failed."
                            }
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading,
            colors = ButtonDefaults.buttonColors(
                containerColor = Orange
            )
        ) {
            Text(
                if (isLoading) "Creating Account..." else "Create Account",
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        TextButton(
            onClick = onBack,
            enabled = !isLoading
        ) {
            Text("Back", color = Navy)
        }
    }
}


@Composable
fun CricGuruHome(
    player: Player?,
    userMode: String,
    onProfileClick: () -> Unit,
    onPracticeClick: () -> Unit,
    onMatchesClick: () -> Unit,
    onProgressClick: () -> Unit,
    onPlannerClick: () -> Unit,
    onStoreClick: () -> Unit,
    onAcademiesClick: () -> Unit,
    onLeaguesClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onLeaderboardClick: () -> Unit,
) {
    val isGuest = userMode == "guest"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(ElectricBlue, RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "NX",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp
                )
            }

            Spacer(Modifier.width(12.dp))

            Column {
                Text(
                    "NXTinnings",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = Color.White
                )
                Text(
                    "YOUR CRICKET JOURNEY",
                    fontSize = 10.sp,
                    color = Color.Gray
                )
            }

            Spacer(Modifier.weight(1f))

            if (!isGuest) {
                IconButton(onClick = onLogoutClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Log out",
                        tint = Color.Red,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(30.dp))

        Text(
            if (isGuest) "WELCOME, GUEST"
            else "WELCOME, ${player?.name?.uppercase() ?: "PLAYER"}",
            color = ElectricBlue,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Ready to level up?",
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        Spacer(Modifier.height(18.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = DarkCard
            )
        ) {
            Column(
                modifier = Modifier.padding(18.dp)
            ) {
                Text(
                    "PLAYER PROFILE",
                    color = ElectricBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(12.dp))

                if (isGuest) {
                    Text(
                        "Guest Player",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        "Create an account to save and view your player profile.",
                        color = LightGrey,
                        fontSize = 14.sp
                    )

                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = onProfileClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricBlue
                        )
                    ) {
                        Text("Create Your Profile")
                    }
                } else {
                    Text(
                        player?.name?.ifBlank { "Your Name" } ?: "Your Name",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(12.dp))

                    Text("Age: ${player?.age?.ifBlank { "Not added" } ?: "Not added"}",
                        color = LightGrey)
                    Text("Role: ${player?.role?.ifBlank { "Not added" } ?: "Not added"}",
                        color = LightGrey)
                    Text("Batting: ${player?.battingStyle?.ifBlank { "Not added" } ?: "Not added"}",
                        color = LightGrey)
                    Text("Level: ${player?.level?.ifBlank { "Not added" } ?: "Not added"}",
                        color = LightGrey)
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = DarkCard
            )
        ) {
            Column(Modifier.padding(22.dp)) {
                Text(
                    "YOUR NEXT STEP",
                    color = ElectricBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    "Analyse your game.",
                    color = Color.White,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    "Record your batting or bowling technique and start understanding your movement.",
                    color = LightGrey,
                    fontSize = 14.sp
                )

                Spacer(Modifier.height(18.dp))

                Text(
                    "MOTION STUDIO • COMING SOON",
                    color = ElectricBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(25.dp))

        Text(
            "YOUR CRICKET DASHBOARD",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )

        Spacer(Modifier.height(13.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                "MATCHES",
                "—",
                Modifier.weight(1f)
            )
            StatCard(
                "PRACTICE HOURS",
                "—",
                Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(24.dp))

        Text(
            "EXPLORE NXTinnings",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )

        Spacer(Modifier.height(13.dp))

        FeatureCard(
            "My Profile",
            "Your player information",
            onClick = onProfileClick
        )

        FeatureCard(
            "Practice Tracker",
            "Record your training sessions",
            onClick = onPracticeClick
        )

        FeatureCard(
            "Practice Planner",
            "Schedule and manage your training",
            onClick = onPlannerClick
        )

        FeatureCard(
            heading = "Match Records",
            description = "Upload scorecards and track performances",
            onClick = onMatchesClick
        )

        FeatureCard(
            "Progress Tracker",
            "Follow your development",
            onClick = onProgressClick
        )

        FeatureCard(
            "NXTinnings Store",
            "Find cricket equipment within your budget",
            onClick = onStoreClick
        )

        FeatureCard(
            "Academy Discovery",
            "Find cricket academies and coaching near you",
            onClick = onAcademiesClick
        )

        FeatureCard(
            heading = "Academy Leagues",
            description = "Compete with your academy",
            onClick = onLeaguesClick
        )

        FeatureCard(
            heading = "NXTinnings Leaderboard",
            description = "See how you rank against other academy players",
            onClick = onLeaderboardClick
        )

        Spacer(Modifier.height(25.dp))

        Text(
            "NXTinnings • BUILD YOUR GAME",
            modifier = Modifier.align(Alignment.CenterHorizontally),
            color = Color.Gray,
            fontSize = 10.sp
        )
    }
}



@Composable
fun CoachDashboard(
    onPlayersClick: () -> Unit,
    onLeaguesClick: () -> Unit,
    onLeaderboardClick: () -> Unit,
    onVideoAnalysisClick: () -> Unit,
    onReportsClick: () -> Unit,
    onAttendanceClick: () -> Unit,
    onMatchesClick: () -> Unit,
    onLogoutClick: () -> Unit,
    academyName: String,
    onPracticePlannerClick: () -> Unit,
) {

    val db = FirebaseFirestore.getInstance()

    var playerCount by remember {
        mutableIntStateOf(0)
    }

    var isLoadingPlayers by remember {
        mutableStateOf(true)
    }

    var practiceSessionCount by remember {
        mutableIntStateOf(0)
    }

    var isLoadingPracticeSessions by remember {
        mutableStateOf(true)
    }
    var activeLeagueCount by remember {
        mutableIntStateOf(0)
    }

    var isLoadingLeagues by remember {
        mutableStateOf(true)
    }
    var upcomingMatchCount by remember {
        mutableIntStateOf(0)
    }

    var isLoadingMatches by remember {
        mutableStateOf(true)
    }

    // LOAD PLAYER COUNT
    LaunchedEffect(academyName) {
        if (academyName.isBlank()) {
            playerCount = 0
            isLoadingPlayers = false
        } else {
            isLoadingPlayers = true

            db.collection("users")
                .whereEqualTo("role", "Player")
                .whereEqualTo("academy", academyName)
                .get()
                .addOnSuccessListener { documents ->
                    playerCount = documents.size()
                    isLoadingPlayers = false
                }
                .addOnFailureListener {
                    isLoadingPlayers = false
                }
        }
    }

    // LOAD PRACTICE SESSION COUNT
    LaunchedEffect(academyName) {
        if (academyName.isBlank()) {
            practiceSessionCount = 0
            isLoadingPracticeSessions = false
        } else {
            isLoadingPracticeSessions = true

            db.collection("practiceSessions")
                .whereEqualTo("academy", academyName)
                .get()
                .addOnSuccessListener { documents ->
                    practiceSessionCount = documents.size()
                    isLoadingPracticeSessions = false
                }
                .addOnFailureListener {
                    practiceSessionCount = 0
                    isLoadingPracticeSessions = false
                }
        }
    }

    // LOAD ACTIVE LEAGUE COUNT
    LaunchedEffect(academyName) {

        if (academyName.isBlank()) {
            activeLeagueCount = 0
            isLoadingLeagues = false
        } else {
            isLoadingLeagues = true

            db.collection("academyLeagues")
                .whereEqualTo("academy", academyName)
                .get()
                .addOnSuccessListener { documents ->

                    activeLeagueCount = documents.documents.count {
                        it.getString("status")
                            ?.equals("Active", ignoreCase = true) == true
                    }

                    isLoadingLeagues = false
                }
                .addOnFailureListener {
                    activeLeagueCount = 0
                    isLoadingLeagues = false
                }
        }
    }
    // LOAD UPCOMING MATCH COUNT
    LaunchedEffect(academyName) {

        if (academyName.isBlank()) {
            upcomingMatchCount = 0
            isLoadingMatches = false
        } else {

            isLoadingMatches = true

            db.collection("academyEvents")
                .whereEqualTo("academy", academyName)
                .whereEqualTo("type", "MATCH")
                .get()
                .addOnSuccessListener { documents ->

                    val dateFormat = java.text.SimpleDateFormat(
                        "dd/MM/yyyy",
                        java.util.Locale.getDefault()
                    ).apply {
                        isLenient = false
                    }

                    val calendar = java.util.Calendar.getInstance()

                    calendar.set(
                        java.util.Calendar.HOUR_OF_DAY, 0
                    )
                    calendar.set(
                        java.util.Calendar.MINUTE, 0
                    )
                    calendar.set(
                        java.util.Calendar.SECOND, 0
                    )
                    calendar.set(
                        java.util.Calendar.MILLISECOND, 0
                    )

                    val today = calendar.time

                    upcomingMatchCount = documents.documents.count { document ->

                        val dateString = document.getString("eventDate")

                        try {
                            val position = java.text.ParsePosition(0)
                            val matchDate = dateString?.let {
                                dateFormat.parse(it, position)
                                    ?.takeIf {
                                        position.index == dateString.length
                                    }
                            }

                            matchDate != null && !matchDate.before(today)

                        } catch (e: Exception) {
                            false
                        }
                    }

                    isLoadingMatches = false
                }
                .addOnFailureListener {
                    upcomingMatchCount = 0
                    isLoadingMatches = false
                }
        }
    }

    val navy = Color(0xFF0B1220)
    val card = Color(0xFF151F32)
    val blue = Color(0xFF3985FF)
    val muted = Color(0xFF9AAAC2)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(navy)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {

        // HEADER
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            Column {
                Text(
                    "NXTinnings",
                    color = blue,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Coach Dashboard",
                    color = Color.White,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            IconButton(onClick = onLogoutClick) {
                Icon(
                    Icons.Default.Logout,
                    contentDescription = "Logout",
                    tint = Color.White
                )
            }
        }

        // WELCOME
        Column(
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                "Welcome, Coach",
                color = Color.White,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Your academy at a glance",
                color = muted,
                fontSize = 14.sp
            )
        }

        // OVERVIEW
        Text(
            "OVERVIEW",
            color = muted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                CoachStatCard(
                    title = "Players",
                    value = if (isLoadingPlayers) {
                        "..."
                    } else {
                        playerCount.toString()
                    },
                    icon = Icons.Default.Groups,
                    modifier = Modifier.weight(1f),
                    cardColor = card,
                    accent = blue
                )

                CoachStatCard(
                    title = "Practice Sessions",
                    value = if (isLoadingPracticeSessions) {
                        "..."
                    } else {
                        practiceSessionCount.toString()
                    },
                    icon = Icons.Default.EventNote,
                    modifier = Modifier.weight(1f),
                    cardColor = card,
                    accent = blue
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                CoachStatCard(
                    title = "Active leagues",
                    value = if (isLoadingLeagues) {
                        "..."
                    } else {
                        activeLeagueCount.toString()
                    },
                    icon = Icons.Default.EmojiEvents,
                    modifier = Modifier.weight(1f),
                    cardColor = card,
                    accent = blue
                )

                CoachStatCard(
                    title = "Upcoming matches",
                    value = if (isLoadingMatches) {
                        "..."
                    } else {
                        upcomingMatchCount.toString()
                    },
                    icon = Icons.Default.CalendarMonth,
                    modifier = Modifier.weight(1f),
                    cardColor = card,
                    accent = blue
                ) 
            }
        }

        // COACHING MANAGEMENT
        Text(
            "COACHING MANAGEMENT",
            color = muted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        CoachMenuCard(
            title = "My Players",
            subtitle = "View and manage academy players",
            icon = Icons.Default.Groups,
            onClick = onPlayersClick,
            cardColor = card,
            accent = blue
        )

        CoachMenuCard(
            title = "Academy Leagues",
            subtitle = "Create leagues and manage leaderboards",
            icon = Icons.Default.EmojiEvents,
            onClick = onLeaguesClick,
            cardColor = card,
            accent = blue
        )

        CoachMenuCard(
            title = "Performance Reports",
            subtitle = "Track player development",
            icon = Icons.Default.Analytics,
            onClick = onReportsClick,
            cardColor = card,
            accent = blue
        )

        CoachMenuCard(
            title = "Practice Planner",
            subtitle = "Schedule and manage academy practice sessions",
            icon = Icons.Default.EventNote,
            onClick = onPracticePlannerClick,
            cardColor = card,
            accent = blue
        )

        CoachMenuCard(
            title = "Attendance",
            subtitle = "Monitor practice attendance",
            icon = Icons.Default.FactCheck,
            onClick = onAttendanceClick,
            cardColor = card,
            accent = blue
        )

        CoachMenuCard(
            title = "Matches & Trials",
            subtitle = "Manage upcoming cricket events",
            icon = Icons.Default.CalendarMonth,
            onClick = onMatchesClick,
            cardColor = card,
            accent = blue
        )

        FeatureCard(
            heading = "NXTinnings Leaderboard",
            description = "View and monitor academy player rankings",
            onClick = onLeaderboardClick
        )

        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
fun CoachStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    cardColor: Color,
    accent: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = cardColor
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(25.dp)
            )

            Text(
                text = value,
                color = Color.White,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = title,
                color = Color(0xFF9AAAC2),
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun CoachMenuCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    cardColor: Color,
    accent: Color
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = cardColor
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(17.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(
                        accent.copy(alpha = 0.13f),
                        RoundedCornerShape(13.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = subtitle,
                    color = Color(0xFF9AAAC2),
                    fontSize = 12.sp
                )
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Open",
                tint = Color(0xFF9AAAC2)
            )
        }
    }
}


@Composable
fun StatCard(
    heading: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF151C2A)
        )
    ) {
        Column(Modifier.padding(17.dp)) {
            Text(
                heading,
                fontSize = 10.sp,
                color = Color(0xFF338BFF),
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Text(
                value,
                fontSize = 27.sp,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeatureCard(
    heading: String,
    description: String,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .then(
                if (onClick != null) {
                    Modifier.clickable { onClick() }
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF151C2A)
        )
    ) {
        Column(Modifier.padding(17.dp)) {
            Text(
                heading,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                fontSize = 15.sp
            )

            Spacer(Modifier.height(4.dp))

            Text(
                description,
                color = Color(0xFFB8C2D1),
                fontSize = 12.sp
            )
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerProfile(
    database: CricGuruDatabase,
    userMode: String,
    onBack: () -> Unit,
    onSignUpClick: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var playerName by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }
    var battingStyle by remember { mutableStateOf("") }
    var bowlingStyle by remember { mutableStateOf("") }
    var level by remember { mutableStateOf("") }
    var academy by remember { mutableStateOf("") }
    var levelExpanded by remember { mutableStateOf(false) }

    val playerLevels = listOf(
        "Gully",
        "Beginner",
        "Amateur",
        "Advanced"
    )

    var loading by remember { mutableStateOf(true) }
    var saved by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var showSignUpDialog by remember { mutableStateOf(false) }

    LaunchedEffect(database, userMode) {
        if (userMode != "guest") {
            try {
                val player = database.playerDao().getPlayer()

                if (player != null) {
                    playerName = player.name
                    age = player.age
                    location = player.location
                    role = player.role
                    battingStyle = player.battingStyle
                    bowlingStyle = player.bowlingStyle
                    level = player.level
                    academy = player.academy
                }
            } catch (e: Exception) {
                message = "Could not load profile: ${e.message}"
            }
        }

        loading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text(
            "← Back",
            color = Orange,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.clickable { onBack() }
        )

        Spacer(Modifier.height(22.dp))

        Text(
            "PLAYER PROFILE",
            color = Orange,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(6.dp))

        Text(
            "Tell us about yourself.",
            color = Navy,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))

        Text(
            "Your cricket journey starts here.",
            color = Color.Gray,
            fontSize = 14.sp
        )

        if (userMode == "guest") {
            Spacer(Modifier.height(12.dp))

            Text(
                "Guest mode: You can explore this profile, but you need an account to save it.",
                color = Color.Gray,
                fontSize = 13.sp
            )
        }

        Spacer(Modifier.height(25.dp))

        if (loading) {
            CircularProgressIndicator()
        } else {
            ProfileField("Player name", playerName) {
                playerName = it
                saved = false
            }

            ProfileField("Age", age) {
                age = it
                saved = false
            }

            ProfileField("City / Location", location) {
                location = it
                saved = false
            }

            ProfileField("Academy Name", academy) {
                academy = it
                saved = false
            }

            ProfileField("Playing role", role) {
                role = it
                saved = false
            }

            ProfileField("Batting style", battingStyle) {
                battingStyle = it
                saved = false
            }

            ProfileField("Bowling style", bowlingStyle) {
                bowlingStyle = it
                saved = false
            }

            ExposedDropdownMenuBox(
                expanded = levelExpanded,
                onExpandedChange = {
                    levelExpanded = !levelExpanded
                }
            ) {
                OutlinedTextField(
                    value = level,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Playing level") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(
                            expanded = levelExpanded
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                )

                ExposedDropdownMenu(
                    expanded = levelExpanded,
                    onDismissRequest = {
                        levelExpanded = false
                    }
                ) {
                    playerLevels.forEach { selectedLevel ->
                        DropdownMenuItem(
                            text = { Text(selectedLevel) },
                            onClick = {
                                level = selectedLevel
                                levelExpanded = false
                                saved = false
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            Button(
                onClick = {
                    if (userMode == "guest") {
                        showSignUpDialog = true
                    } else {
                        scope.launch {
                            try {
                                database.playerDao().savePlayer(
                                    Player(
                                        id = 1,
                                        name = playerName,
                                        age = age,
                                        location = location,
                                        role = role,
                                        battingStyle = battingStyle,
                                        bowlingStyle = bowlingStyle,
                                        level = level,
                                        academy = academy.trim()
                                    )
                                )

                                val firebaseUser = com.google.firebase.auth.FirebaseAuth
                                    .getInstance()
                                    .currentUser

                                if (firebaseUser == null) {
                                    saved = false
                                    message = "Please log in to sync your profile."
                                } else {
                                    val userRef = com.google.firebase.firestore.FirebaseFirestore
                                        .getInstance()
                                        .collection("users")
                                        .document(firebaseUser.uid)

                                    userRef.get()
                                        .addOnSuccessListener { document ->

                                            val userData = hashMapOf(
                                                "uid" to firebaseUser.uid,
                                                "email" to (firebaseUser.email ?: ""),
                                                "role" to (document.getString("role") ?: "Player"),
                                                "createdAt" to (
                                                        document.get("createdAt")
                                                            ?: com.google.firebase.firestore.FieldValue.serverTimestamp()
                                                        ),
                                                "name" to playerName.trim(),
                                                "age" to age.trim(),
                                                "location" to location.trim(),
                                                "academy" to academy.trim(),
                                                "playingRole" to role.trim(),
                                                "battingStyle" to battingStyle.trim(),
                                                "bowlingStyle" to bowlingStyle.trim(),
                                                "level" to level.trim()
                                            )

                                            userRef.set(userData)
                                                .addOnSuccessListener {
                                                    saved = true
                                                    message =
                                                        "Profile saved and synced successfully!"
                                                }
                                                .addOnFailureListener { exception ->
                                                    saved = false
                                                    message =
                                                        "Cloud sync failed: ${exception.message}"
                                                }
                                        }
                                        .addOnFailureListener { exception ->
                                            saved = false
                                            message =
                                                "Could not access cloud profile: ${exception.message}"
                                        }
                                }
                            } catch (e: Exception) {
                                saved = false
                                message = "Save failed: ${e.message}"
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Orange
                )
            ) {
                Text(
                    "Save Profile",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }

        if (message.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))

            Text(
                message,
                color = if (saved) Color(0xFF18864B)
                else Color(0xFFB3261E),
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(25.dp))
    }

    if (showSignUpDialog) {
        AlertDialog(
            onDismissRequest = {
                showSignUpDialog = false
            },
            title = {
                Text("Create an account")
            },
            text = {
                Text("Sign up or log in to save your player profile.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignUpDialog = false
                        onSignUpClick()
                    }
                ) {
                    Text("Sign Up / Log In")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showSignUpDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun ProfileField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    Column(Modifier.padding(bottom = 15.dp)) {
        Text(
            label, color = Navy, fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
        )

        Spacer(Modifier.height(6.dp))

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            placeholder = { Text("Enter $label") }
        )
    }
}

@Composable
fun StoreScreen(
    player: Player?,
    wishlistDao: WishlistDao,
    userMode: String,
    onBack: () -> Unit,
    onWishlistClick: () -> Unit,
    onSignUpClick: () -> Unit
) {
    var budget by remember { mutableStateOf("3000") }
    var selectedCategory by remember { mutableStateOf("All") }
    val uriHandler = LocalUriHandler.current
    var sortOrder by remember { mutableStateOf("Low to High") }
    var searchQuery by remember { mutableStateOf("") }

    var wishlistItems by remember {
        mutableStateOf<List<WishlistItem>>(emptyList())
    }

    val coroutineScope = rememberCoroutineScope()

    var showSignUpDialog by remember { mutableStateOf(false) }

    val categories = listOf(
        "All",
        "Bats",
        "Protection",
        "Shoes",
        "Training"
    )

    LaunchedEffect(wishlistDao, userMode) {
        if (userMode != "guest") {
            wishlistItems = wishlistDao.getAllWishlistItems()
        } else {
            wishlistItems = emptyList()
        }
    }

    val playerLevel = if (userMode == "guest") {
        "Guest Mode"
    } else {
        player?.level?.takeIf { it.isNotBlank() } ?: "Not set"
    }

    val recommendedLevels = if (userMode == "guest") {
        listOf("Gully", "Beginner", "Amateur", "Advanced")
    } else {
        when (playerLevel.lowercase()) {
            "gully" -> listOf("Gully", "Beginner")
            "beginner" -> listOf("Beginner", "Amateur")
            "amateur" -> listOf("Amateur", "Advanced")
            "advanced" -> listOf("Advanced")
            else -> listOf("Gully", "Beginner", "Amateur", "Advanced")
        }
    }

    val filteredProducts = sampleStoreProducts.filter { product ->

        val withinBudget = budget.toIntOrNull()?.let {
            product.price <= it
        } ?: false

        val correctLevel = product.suitableLevels.any {
            it in recommendedLevels
        }

        val matchesSearch =
            product.name.contains(searchQuery, ignoreCase = true) ||
                    product.category.contains(searchQuery, ignoreCase = true)

        val correctCategory =
            selectedCategory == "All" ||
                    product.category == selectedCategory

        withinBudget && correctLevel && correctCategory && matchesSearch

    }.let { products ->
        when (sortOrder) {
            "Low to High" -> products.sortedBy { it.price }
            "High to Low" -> products.sortedByDescending { it.price }
            else -> products
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {

        TextButton(onClick = onBack) {
            Text("← Back", color = Navy)
        }

        Spacer(Modifier.height(12.dp))

        Text(
            "CRICGURU STORE",
            fontSize = 27.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Navy
        )

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = {
                if (userMode == "guest") {
                    showSignUpDialog = true
                } else {
                    onWishlistClick()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("♥ My Wishlist")
        }

        Spacer(Modifier.height(16.dp))

        Text(
            "Everything your cricket journey needs.",
            color = Color.Gray
        )

        Spacer(Modifier.height(24.dp))

        Card(
            colors = CardDefaults.cardColors(
                containerColor = Navy
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp)) {

                Text(
                    "YOUR PLAYER LEVEL",
                    color = Orange,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    playerLevel,
                    color = Color.White,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    if (userMode == "guest")
                        "Create an account to personalize recommendations."
                    else
                        "Recommendations will use your profile level.",
                    color = Color.LightGray,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Text(
            "YOUR BUDGET",
            fontWeight = FontWeight.Bold,
            color = Navy
        )

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Search cricket products") },
            placeholder = { Text("Try bat, gloves, shoes...") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = budget,
            onValueChange = {
                if (it.length <= 7 && it.all { c -> c.isDigit() }) {
                    budget = it
                }
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Maximum budget (₹)") },
            prefix = { Text("₹") },
            singleLine = true
        )

        Text(
            "Sort by price",
            fontWeight = FontWeight.Bold,
            color = Navy
        )

        var sortExpanded by remember { mutableStateOf(false) }

        Box {
            OutlinedButton(
                onClick = { sortExpanded = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(sortOrder)
            }

            DropdownMenu(
                expanded = sortExpanded,
                onDismissRequest = { sortExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Low to High") },
                    onClick = {
                        sortOrder = "Low to High"
                        sortExpanded = false
                    }
                )

                DropdownMenuItem(
                    text = { Text("High to Low") },
                    onClick = {
                        sortOrder = "High to Low"
                        sortExpanded = false
                    }
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Text(
            "SHOP BY CATEGORY",
            fontWeight = FontWeight.Bold,
            color = Navy
        )

        Spacer(Modifier.height(12.dp))

        categories.forEach { category ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { selectedCategory = category },
                    label = { Text(category) }
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Text(
            "RECOMMENDED FOR YOU",
            fontWeight = FontWeight.Bold,
            color = Navy,
            fontSize = 17.sp
        )

        Spacer(Modifier.height(8.dp))

        Text(
            "Your budget and playing level will guide recommendations.",
            color = Color.Gray,
            fontSize = 13.sp
        )

        Spacer(Modifier.height(16.dp))

        if (filteredProducts.isEmpty()) {
            Text(
                "No products found. Try increasing your budget.",
                color = Color.Gray
            )
        }

        filteredProducts.forEach { product ->

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Image(
                    painter = painterResource(id = product.imageRes),
                    contentDescription = "Cricket product",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentScale = ContentScale.Fit
                )

                Column(Modifier.padding(16.dp)) {

                    Text(
                        product.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Navy
                    )

                    Spacer(Modifier.height(6.dp))

                    Text(
                        product.description,
                        color = Color.Gray
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        "₹${product.price}",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Orange
                    )

                    Text(
                        "Retailer: ${product.retailer}",
                        color = Navy
                    )

                    Text(
                        "Suitable for: ${product.suitableLevels.joinToString()}",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )

                    Spacer(Modifier.height(12.dp))

                    if (product.retailerUrl.isNotBlank()) {
                        Button(
                            onClick = {
                                uriHandler.openUri(product.retailerUrl)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("View at Retailer")
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    val isSaved = wishlistItems.any {
                        it.productName == product.name
                    }

                    Button(
                        onClick = {
                            if (userMode == "guest") {
                                showSignUpDialog = true
                            } else {
                                coroutineScope.launch {
                                    val savedItem = wishlistItems.firstOrNull {
                                        it.productName == product.name
                                    }

                                    if (savedItem != null) {
                                        wishlistDao.removeFromWishlist(savedItem.id)
                                    } else {
                                        wishlistDao.addToWishlist(
                                            WishlistItem(
                                                productName = product.name,
                                                category = product.category,
                                                price = product.price,
                                                retailer = product.retailer,
                                                retailerUrl = product.retailerUrl,
                                                imageRes = product.imageRes
                                            )
                                        )
                                    }

                                    wishlistItems = wishlistDao.getAllWishlistItems()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSaved) Color.Gray else Navy
                        )
                    ) {
                        Text(
                            if (userMode == "guest") "♡ Sign Up to Save"
                            else if (isSaved) "♥ Saved to Wishlist"
                            else "♡ Add to Wishlist"
                        )
                    }
                }
            }
        }

        Column(Modifier.padding(18.dp)) {

            Text(
                "PRODUCT CATALOGUE",
                color = Orange,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Text(
                "Your retailer products will appear here.",
                color = Navy
            )

            Spacer(Modifier.height(6.dp))

            Text(
                "Next: connect Decathlon and other authorised cricket retailers.",
                color = Color.Gray,
                fontSize = 12.sp
            )
        }
    }

    if (showSignUpDialog) {
        AlertDialog(
            onDismissRequest = {
                showSignUpDialog = false
            },
            title = {
                Text("Create an account")
            },
            text = {
                Text("Sign up or log in to use your wishlist and save products.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignUpDialog = false
                        onSignUpClick()
                    }
                ) {
                    Text("Sign Up / Log In")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showSignUpDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

data class StoreProduct(
    val name: String,
    val category: String,
    val price: Int,
    val retailer: String,
    val suitableLevels: List<String>,
    val description: String,
    val retailerUrl: String = "",
    val imageRes: Int = R.drawable.cricket_bat
)


val sampleStoreProducts = listOf(
    StoreProduct(
        name = "Beginner Cricket Bat",
        category = "Bats",
        price = 1200,
        retailer = "Decathlon",
        suitableLevels = listOf("Gully", "Beginner"),
        description = "Entry-level cricket bat",
        imageRes = R.drawable.cricket_bat,
        retailerUrl = "https://www.decathlon.in/c/cricket-bat-26007"
    ),
    StoreProduct(
        name = "Amateur Cricket Bat",
        category = "Bats",
        price = 2500,
        retailer = "Decathlon",
        suitableLevels = listOf("Beginner", "Amateur"),
        description = "For regular cricket practice",
        imageRes = R.drawable.cricket_bat,
        retailerUrl = "https://www.decathlon.in/c/cricket-bat-26007"
    ),
    StoreProduct(
        name = "Advanced Cricket Bat",
        category = "Bats",
        price = 4500,
        retailer = "Decathlon",
        suitableLevels = listOf("Amateur", "Advanced"),
        description = "For experienced players",
        imageRes = R.drawable.cricket_bat,
        retailerUrl = "https://www.decathlon.in/c/cricket-bat-26007"
    ),
    StoreProduct(
        name = "Cricket Batting Gloves",
        category = "Protection",
        price = 900,
        retailer = "Decathlon",
        suitableLevels = listOf("Gully", "Beginner", "Amateur", "Advanced"),
        description = "Batting protection",
        imageRes = R.drawable.cricket_gloves,
        retailerUrl = "https://www.decathlon.in/c/cricket-batting-gloves-26016"
    ),
    StoreProduct(
        name = "Cricket Training Balls",
        category = "Training",
        price = 400,
        retailer = "Decathlon",
        suitableLevels = listOf("Gully", "Beginner", "Amateur", "Advanced"),
        description = "For regular training",
        imageRes = R.drawable.cricket_ball,
        retailerUrl = "https://www.decathlon.in/c/cricket-equipment-26535"
    ),
    StoreProduct(
        name = "Cricket Shoes",
        category = "Shoes",
        price = 1800,
        retailer = "Decathlon",
        suitableLevels = listOf("Beginner", "Amateur", "Advanced"),
        description = "Cricket footwear",
        imageRes = R.drawable.cricket_shoes,
        retailerUrl = "https://www.decathlon.in/c/cricket-shoes-25633"
    )
)

@Composable
fun WishlistScreen(
    wishlistDao: WishlistDao,
    userMode: String,
    onBack: () -> Unit,
    onSignUpClick: () -> Unit
) {
    var wishlistItems by remember {
        mutableStateOf<List<WishlistItem>>(emptyList())
    }

    val coroutineScope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(wishlistDao, userMode) {
        if (userMode != "guest") {
            wishlistItems = wishlistDao.getAllWishlistItems()
        } else {
            wishlistItems = emptyList()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Button(onClick = onBack) {
            Text("Back to Store")
        }

        Spacer(Modifier.height(16.dp))

        Text(
            "My Wishlist",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Navy
        )

        Spacer(Modifier.height(16.dp))

        if (userMode == "guest") {

            Text(
                "Your wishlist is available to registered users.",
                color = Color.Gray
            )

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = onSignUpClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Sign Up / Log In")
            }

        } else {

            if (wishlistItems.isEmpty()) {
                Text(
                    "Your wishlist is empty.",
                    color = Color.Gray
                )
            }

            wishlistItems.forEach { item ->

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {

                        Image(
                            painter = painterResource(item.imageRes),
                            contentDescription = item.productName,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentScale = ContentScale.Fit
                        )

                        Text(
                            item.productName,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Navy
                        )

                        Text(
                            "₹${item.price}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Orange
                        )

                        Text("Retailer: ${item.retailer}")

                        Spacer(Modifier.height(12.dp))

                        Button(
                            onClick = {
                                if (item.retailerUrl.isNotBlank()) {
                                    uriHandler.openUri(item.retailerUrl)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = item.retailerUrl.isNotBlank()
                        ) {
                            Text("View at Retailer")
                        }

                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch {
                                    wishlistDao.removeFromWishlist(item.id)
                                    wishlistItems =
                                        wishlistDao.getAllWishlistItems()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Remove from Wishlist")
                        }
                    }
                }
            }
        }
    }
}


@Composable
fun AcademyScreen(
    academyDao: AcademyDao,
    onBack: () -> Unit,
    onAcademyClick: (Academy) -> Unit
) {
    val context = LocalContext.current

    val fusedLocationClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }

    var userLocation by remember {
        mutableStateOf<Location?>(null)
    }

    var locationPermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var academies by remember {
        mutableStateOf<List<Academy>>(emptyList())
    }

    var searchQuery by remember {
        mutableStateOf("")
    }

    // Maximum nearby academy radius
    val nearbyRadiusKm = 10.0

    val locationPermissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->
            locationPermissionGranted = granted

            if (granted) {
                fusedLocationClient.getCurrentLocation(
                    Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                    null
                ).addOnSuccessListener { location ->
                    userLocation = location
                }
            }
        }

    // Load academies
    LaunchedEffect(academyDao, searchQuery) {
        academies = if (searchQuery.isBlank()) {
            academyDao.getAllAcademies()
        } else {
            academyDao.searchByLocation(searchQuery)
        }
    }

    // Insert academies and obtain missing coordinates
    LaunchedEffect(academyDao) {
        (bengaluruAcademies + additionalBengaluruAcademies).forEach { academy ->
            if (!academyDao.academyExists(academy.name, academy.address)) {
                academyDao.addAcademy(academy)
            }
        }

        val allAcademies = academyDao.getAllAcademies()

        for (academy in allAcademies) {
            if (
                academy.latitude == null ||
                academy.longitude == null
            ) {
                val addressToSearch =
                    academy.address ?: "${academy.area}, Bengaluru, Karnataka"

                val coordinates = findAcademyCoordinates(
                    context,
                    addressToSearch
                )

                if (coordinates != null) {
                    academyDao.updateCoordinates(
                        academy.id,
                        coordinates.first,
                        coordinates.second
                    )
                }
            }
        }

        academies = if (searchQuery.isBlank()) {
            academyDao.getAllAcademies()
        } else {
            academyDao.searchByLocation(searchQuery)
        }
    }

    // Filter academies based on user's location
    val displayedAcademies = if (userLocation != null) {
        academies
            .filter { academy ->
                academy.latitude != null &&
                        academy.longitude != null &&
                        calculateDistanceKm(
                            userLocation!!.latitude,
                            userLocation!!.longitude,
                            academy.latitude,
                            academy.longitude
                        ) <= nearbyRadiusKm
            }
            .sortedBy { academy ->
                calculateDistanceKm(
                    userLocation!!.latitude,
                    userLocation!!.longitude,
                    academy.latitude!!,
                    academy.longitude!!
                )
            }
    } else {
        academies
    }

    val black = Color(0xFF080B12)
    val cardColor = Color(0xFF151C2A)
    val blue = Color(0xFF1677FF)
    val lightBlue = Color(0xFF338BFF)
    val white = Color.White
    val grey = Color(0xFFB8C2D1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(black)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {

        Button(
            onClick = onBack,
            colors = ButtonDefaults.buttonColors(
                containerColor = blue
            )
        ) {
            Text("Back to Home", color = white)
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = "Academy Discovery",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = white
        )

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = {
                if (
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
                ) {
                    fusedLocationClient.getCurrentLocation(
                        Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                        null
                    ).addOnSuccessListener { location ->
                        userLocation = location
                    }
                } else {
                    locationPermissionLauncher.launch(
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = blue
            )
        ) {
            Text(
                if (userLocation != null) {
                    "Refresh Nearby Academies"
                } else {
                    "Find Academies Near Me"
                },
                color = white
            )
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = when {
                userLocation != null ->
                    "Showing academies within 10 km of your location."

                locationPermissionGranted ->
                    "Tap the button to find your nearby academies."

                else ->
                    "Allow location access to discover nearby academies."
            },
            color = grey,
            fontSize = 13.sp
        )

        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = {
                Text("Search by location")
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = white,
                unfocusedTextColor = white,
                focusedBorderColor = blue,
                unfocusedBorderColor = grey,
                focusedLabelColor = lightBlue,
                unfocusedLabelColor = grey,
                cursorColor = blue
            )
        )

        Spacer(Modifier.height(16.dp))

        if (displayedAcademies.isEmpty()) {
            Text(
                text = if (userLocation != null) {
                    "No academies found within 10 km of your location."
                } else {
                    "No academies found yet."
                },
                color = grey
            )
        }

        displayedAcademies.forEach { academy ->

            Card(
                onClick = {
                    onAcademyClick(academy)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 7.dp),
                colors = CardDefaults.cardColors(
                    containerColor = cardColor
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {

                    Text(
                        text = academy.name,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = white
                    )

                    Spacer(Modifier.height(10.dp))

                    Text(
                        "Address: ${academy.address ?: academy.location}",
                        color = grey
                    )

                    Text(
                        "Coaching: ${academy.coachingLevel}",
                        color = grey
                    )

                    Text(
                        if (academy.fees > 0)
                            "Fees: ₹${academy.fees}"
                        else
                            "Fees: Contact academy",
                        color = grey
                    )

                    Text(
                        "Facilities: ${academy.facilities}",
                        color = grey
                    )

                    Text(
                        "Age Groups: ${academy.ageGroups ?: "Not specified"}",
                        color = grey
                    )

                    Text(
                        "Contact: ${academy.contact}",
                        color = grey
                    )

                    if (!academy.website.isNullOrBlank()) {

                        Spacer(Modifier.height(12.dp))

                        Button(
                            onClick = {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse(academy.website)
                                )
                                context.startActivity(intent)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = blue
                            )
                        ) {
                            Text(
                                "Visit Official Website",
                                color = white
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Text(
                        academy.description,
                        color = grey
                    )

                    if (
                        academy.latitude != null &&
                        academy.longitude != null
                    ) {
                        Spacer(Modifier.height(10.dp))

                        Button(
                            onClick = {
                                val uri = Uri.parse(
                                    "https://www.google.com/maps/dir/?api=1&destination=${academy.latitude},${academy.longitude}"
                                )

                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    uri
                                )
                                context.startActivity(intent)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = lightBlue
                            )
                        ) {
                            Text(
                                "Get Directions",
                                color = white
                            )
                        }
                    }
                }
            }
        }
    }
}

fun calculateDistanceKm(
    userLat: Double,
    userLng: Double,
    academyLat: Double,
    academyLng: Double
): Double {
    val results = FloatArray(1)

    AndroidLocation.distanceBetween(
        userLat,
        userLng,
        academyLat,
        academyLng,
        results
    )

    return results[0] / 1000.0
}

private suspend fun findAcademyCoordinates(
    context: Context,
    address: String
): Pair<Double, Double>? {

    return withContext(Dispatchers.IO) {
        try {
            if (!Geocoder.isPresent()) {
                return@withContext null
            }

            val geocoder = Geocoder(context, Locale.getDefault())

            @Suppress("DEPRECATION")
            val results = geocoder.getFromLocationName(address, 1)

            val location = results?.firstOrNull()

            if (location != null) {
                Pair(location.latitude, location.longitude)
            } else {
                null
            }

        } catch (e: Exception) {
            null
        }
    }
}


@Composable
fun AcademyProfileScreen(
    academy: Academy,
    onBack: () -> Unit
) {
    val black = Color(0xFF080B12)
    val cardColor = Color(0xFF151C2A)
    val blue = Color(0xFF1677FF)
    val lightBlue = Color(0xFF338BFF)
    val white = Color.White
    val grey = Color(0xFFB8C2D1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(black)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {

        Button(
            onClick = onBack,
            colors = ButtonDefaults.buttonColors(
                containerColor = blue
            )
        ) {
            Text("Back", color = white)
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = academy.name,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = white
        )

        Spacer(modifier = Modifier.height(20.dp))

        AcademyInfoCard(
            title = "Location",
            color = lightBlue,
            textColor = grey
        ) {
            Text(
                "Address: ${academy.address ?: academy.location}",
                color = grey
            )
            Text(
                "Area: ${academy.area ?: "Not specified"}",
                color = grey
            )
        }

        AcademyInfoCard(
            title = "Coaching Details",
            color = lightBlue,
            textColor = grey
        ) {
            Text(
                "Level: ${academy.coachingLevel}",
                color = grey
            )
            Text(
                "Age Groups: ${academy.ageGroups ?: "Not specified"}",
                color = grey
            )
        }

        AcademyInfoCard(
            title = "Facilities",
            color = lightBlue,
            textColor = grey
        ) {
            Text(
                academy.facilities,
                color = grey
            )
        }

        AcademyInfoCard(
            title = "Fees",
            color = lightBlue,
            textColor = grey
        ) {
            Text(
                if (academy.fees > 0) {
                    "₹${academy.fees}"
                } else {
                    "Contact academy"
                },
                color = grey
            )
        }

        AcademyInfoCard(
            title = "Contact",
            color = lightBlue,
            textColor = grey
        ) {
            Text(
                academy.contact,
                color = grey
            )
        }

        AcademyInfoCard(
            title = "About Academy",
            color = lightBlue,
            textColor = grey
        ) {
            Text(
                academy.description,
                color = grey
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
fun AcademyInfoCard(
    title: String,
    color: Color,
    textColor: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF151C2A)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = title,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )

            Spacer(modifier = Modifier.height(8.dp))

            content()
        }
    }
}


@Composable
fun LoginScreen(
    onBack: () -> Unit,
    onLoginSuccess: () -> Unit
) {
    val auth = remember {
        com.google.firebase.auth.FirebaseAuth.getInstance()
    }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }
    var resetMessage by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF080B12))
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Welcome Back",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Log in to continue your cricket journey.",
            color = Color.LightGray,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(32.dp))

        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
                errorMessage = ""
                resetMessage = ""
            },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                errorMessage = ""
            },
            label = { Text("Password") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = if (passwordVisible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            trailingIcon = {
                IconButton(
                    onClick = {
                        passwordVisible = !passwordVisible
                    }
                ) {
                    Icon(
                        imageVector = if (passwordVisible) {
                            Icons.Default.VisibilityOff
                        } else {
                            Icons.Default.Visibility
                        },
                        contentDescription = if (passwordVisible) {
                            "Hide password"
                        } else {
                            "Show password"
                        },
                        tint = Color.White
                    )
                }
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (errorMessage.isNotBlank()) {
            Text(
                text = errorMessage,
                color = Color.Red,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        Button(
            onClick = {
                when {
                    email.isBlank() -> {
                        errorMessage = "Please enter your email."
                    }

                    password.isBlank() -> {
                        errorMessage = "Please enter your password."
                    }

                    else -> {
                        isLoading = true
                        errorMessage = ""

                        auth.signInWithEmailAndPassword(
                            email.trim(),
                            password
                        ).addOnCompleteListener { task ->
                            isLoading = false

                            if (task.isSuccessful) {
                                onLoginSuccess()
                            } else {
                                errorMessage = task.exception?.localizedMessage
                                    ?: "Login failed. Please try again."
                            }
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF1677FF)
            )
        ) {
            Text(
                text = if (isLoading) "Logging In..." else "Log In",
                color = Color.White
            )
        }

        TextButton(
            onClick = {
                if (email.isBlank()) {
                    resetMessage = "Please enter your email first."
                } else {
                    resetMessage = ""

                    auth.sendPasswordResetEmail(email.trim())
                        .addOnCompleteListener { task ->
                            resetMessage = if (task.isSuccessful) {
                                "Password reset email sent. Check your inbox."
                            } else {
                                task.exception?.localizedMessage
                                    ?: "Could not send reset email."
                            }
                        }
                }
            },
            enabled = !isLoading
        ) {
            Text(
                "Forgot Password?",
                color = Color(0xFF338BFF)
            )
        }

        if (resetMessage.isNotBlank()) {
            Text(
                text = resetMessage,
                color = Color.LightGray,
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        TextButton(
            onClick = onBack,
            enabled = !isLoading
        ) {
            Text("Back", color = Color.White)
        }
    }
}

data class AcademyLeague(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val academy: String = "",
    val createdBy: String = "",
    val startDate: String = "",
    val status: String = "Upcoming",
    val coachName: String = "Coach"
)




@Composable
fun AcademyLeaguesScreen(
    academyName: String,
    isCoach: Boolean,
    onBack: () -> Unit
) {
    val db = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()

    var leagues by remember {
        mutableStateOf<List<AcademyLeague>>(emptyList())
    }

    var academyPlayers by remember {
        mutableStateOf<List<Pair<String, String>>>(emptyList())
    }

    var selectedPlayerIds by remember {
        mutableStateOf<Set<String>>(emptySet())
    }

    var leagueName by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var startDate by remember { mutableStateOf("") }
    var isCreating by remember { mutableStateOf(false) }
    var isLoadingPlayers by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var coachName by remember { mutableStateOf("Coach") }

    val uid = auth.currentUser?.uid

    // Load coach name
    LaunchedEffect(uid) {
        if (uid != null) {
            db.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener { document ->
                    coachName = document.getString("name") ?: "Coach"
                }
        }
    }

    // Load suggested players from the coach's academy
    LaunchedEffect(academyName, isCoach) {
        if (isCoach && academyName.isNotBlank()) {
            isLoadingPlayers = true

            db.collection("users")
                .whereEqualTo("role", "Player")
                .whereEqualTo("academy", academyName)
                .get()
                .addOnSuccessListener { snapshot ->
                    academyPlayers = snapshot.documents.map { document ->
                        Pair(
                            document.id,
                            document.getString("name") ?: "Unnamed Player"
                        )
                    }.sortedBy { it.second.lowercase() }

                    isLoadingPlayers = false
                }
                .addOnFailureListener {
                    message = "Unable to load academy players."
                    isLoadingPlayers = false
                }
        }
    }

    // Load leagues
    LaunchedEffect(academyName, isCoach, uid) {
        if (academyName.isNotBlank() && uid != null) {

            val query = if (isCoach) {
                db.collection("academyLeagues")
                    .whereEqualTo("academy", academyName)
            } else {
                db.collection("academyLeagues")
                    .whereArrayContains("playerIds", uid)
            }

            query.addSnapshotListener { snapshot, error ->

                if (error != null) {
                    message = "Unable to load leagues."
                    return@addSnapshotListener
                }

                leagues = snapshot?.documents?.map { document ->
                    AcademyLeague(
                        id = document.id,
                        name = document.getString("name") ?: "",
                        description = document.getString("description") ?: "",
                        academy = document.getString("academy") ?: "",
                        createdBy = document.getString("createdBy") ?: "",
                        startDate = document.getString("startDate") ?: "",
                        status = document.getString("status") ?: "Upcoming",
                        coachName = document.getString("coachName") ?: "Coach"
                    )
                } ?: emptyList()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B1220))
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {

        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }

            Text(
                "Academy Leagues",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            academyName.ifBlank { "No academy linked" },
            color = Color.LightGray,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        // Coach section
        if (isCoach) {

            Text(
                "Create a League",
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 20.dp, bottom = 12.dp)
            )

            OutlinedTextField(
                value = leagueName,
                onValueChange = { leagueName = it },
                label = { Text("League Name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = startDate,
                onValueChange = { startDate = it },
                label = { Text("Start Date (DD/MM/YYYY)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(Modifier.height(20.dp))

            // Player selection
            Text(
                "Select Players",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "${selectedPlayerIds.size} players selected",
                color = Color(0xFF64B5F6),
                modifier = Modifier.padding(vertical = 6.dp)
            )

            if (isLoadingPlayers) {
                CircularProgressIndicator(color = Color(0xFF64B5F6))
            } else if (academyPlayers.isEmpty()) {
                Text(
                    "No players found in this academy.",
                    color = Color.LightGray
                )
            } else {
                academyPlayers.forEach { player ->

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = player.first in selectedPlayerIds,
                            onCheckedChange = { checked ->
                                selectedPlayerIds =
                                    if (checked) {
                                        selectedPlayerIds + player.first
                                    } else {
                                        selectedPlayerIds - player.first
                                    }
                            }
                        )

                        Text(
                            player.second,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = {
                    val currentUid = auth.currentUser?.uid

                    if (
                        leagueName.isBlank() ||
                        startDate.isBlank() ||
                        academyName.isBlank() ||
                        currentUid == null ||
                        selectedPlayerIds.isEmpty()
                    ) {
                        message = when {
                            selectedPlayerIds.isEmpty() ->
                                "Select at least one player."
                            else -> "Complete all required fields."
                        }
                    } else {
                        isCreating = true
                        message = ""

                        if (selectedPlayerIds.isEmpty()) {
                            message = "Select at least one player."
                            isCreating = false
                            return@Button
                        }
                        val league = hashMapOf(
                            "name" to leagueName.trim(),
                            "description" to description.trim(),
                            "academy" to academyName,
                            "createdBy" to currentUid,
                            "coachName" to coachName,
                            "startDate" to startDate.trim(),
                            "status" to "Upcoming",
                            "playerIds" to selectedPlayerIds.toList(),
                            "createdAt" to FieldValue.serverTimestamp()
                        )

                        db.collection("academyLeagues")
                            .add(league)
                            .addOnSuccessListener {
                                leagueName = ""
                                description = ""
                                startDate = ""
                                selectedPlayerIds = emptySet()
                                message = "League created successfully!"
                                isCreating = false
                            }
                            .addOnFailureListener {
                                message = "Could not create league."
                                isCreating = false
                            }
                    }
                },
                enabled = !isCreating &&
                        !isLoadingPlayers &&
                        academyName.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (isCreating) "Creating..." else "Create League"
                )
            }

            if (message.isNotBlank()) {
                Text(
                    message,
                    color = Color.White,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        // Available leagues
        Text(
            if (isCoach) "Academy Leagues" else "My Leagues",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        if (leagues.isEmpty()) {
            Text(
                if (isCoach) {
                    "No leagues created yet."
                } else {
                    "You haven't been added to any leagues yet."
                },
                color = Color.LightGray,
                modifier = Modifier.padding(top = 12.dp)
            )
        } else {
            leagues.forEach { league ->

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF17243A)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            league.name,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "Created by: ${league.coachName}",
                            color = Color.LightGray,
                            fontSize = 13.sp
                        )

                        Text(
                            league.description,
                            color = Color.LightGray
                        )

                        Text(
                            "Start: ${league.startDate}",
                            color = Color.LightGray
                        )

                        Text(
                            "Status: ${league.status}",
                            color = Color(0xFF64B5F6)
                        )
                    }
                }
            }
        }
    }
}


@Composable
fun MatchRecordsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showDeleteDialog by remember {
        mutableStateOf(false)
    }

    var selectedRecord by remember {
        mutableStateOf<MatchRecord?>(null)
    }

    var isDeleting by remember {
        mutableStateOf(false)
    }
    var selectedFile by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf("") }
    var extractedText by remember { mutableStateOf("") }
    var playerName by remember { mutableStateOf("") }
    var matchedPlayerLine by remember { mutableStateOf("") }
    var battingStats by remember {
        mutableStateOf<BattingStats?>(null)
    }
    var fieldingStats by remember { mutableStateOf(FieldingStats())}
    var matchRecord by remember {
        mutableStateOf<MatchRecord?>(null)
    }
    var bowlingStats by remember {
        mutableStateOf<BowlingStats?>(null)
    }
    var matchMetadata by remember {
        mutableStateOf<MatchMetadata?>(null)
    }
    LaunchedEffect(extractedText) {
        matchMetadata = parseMatchMetadata(extractedText)
    }
    var isSaving by remember {
        mutableStateOf(false)
    }
    var isExtracting by remember { mutableStateOf(false) }
    var savedRecords by remember {
        mutableStateOf<List<MatchRecord>>(emptyList())
    }

    var isLoadingRecords by remember {
        mutableStateOf(true)
    }
    var showMatchHistory by remember {
        mutableStateOf(false)
    }


    // Load registered player name from Firebase
    LaunchedEffect(Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid

        if (uid != null) {
            FirebaseFirestore.getInstance()
                .collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener { document ->
                    playerName = document.getString("name") ?: ""
                }
                .addOnFailureListener {
                    message = "Could not load player profile."
                }
        } else {
            message = "Please log in first."
        }
    }

    // Initialize PDFBox
    LaunchedEffect(Unit) {
        PDFBoxResourceLoader.init(context)
    }

    LaunchedEffect(extractedText, playerName) {

        matchedPlayerLine = ""

        if (extractedText.isNotBlank() && playerName.isNotBlank()) {

            val lines = extractedText.lines()

            val battingHeaderIndex = lines.indexOfLast {
                it.contains("Batsman Status", ignoreCase = true)
            }

            if (battingHeaderIndex != -1) {

                val battingLines = lines.drop(battingHeaderIndex + 1)

                fieldingStats = parseFieldingStats(
                    battingLines = battingLines,
                    playerName = playerName
                )

                val playerRow = battingLines.firstOrNull {
                    Regex(
                        """^\s*\d+\s+${Regex.escape(playerName)}\b""",
                        RegexOption.IGNORE_CASE
                    ).containsMatchIn(it)
                }

                matchedPlayerLine = playerRow?.trim() ?: ""
            }
        }
    }

    LaunchedEffect(matchedPlayerLine, playerName) {
        battingStats = if (matchedPlayerLine.isNotBlank()) {
            parseBattingStats(matchedPlayerLine, playerName)
        } else {
            null
        }
    }

    LaunchedEffect(extractedText, playerName) {
        bowlingStats = null

        if (extractedText.isNotBlank() && playerName.isNotBlank()) {

            val lines = extractedText.lines()

            val bowlingHeaderIndexes = lines.indices.filter { index ->
                lines[index].contains("Bowler", ignoreCase = true) &&
                        lines[index].contains("Eco", ignoreCase = true)
            }

            for (headerIndex in bowlingHeaderIndexes) {

                    val bowlingLines = lines.drop(headerIndex + 1)

                val playerRow = bowlingLines.firstOrNull { line ->
                    parseBowlingStats(line, playerName) != null
                }

                if (playerRow != null) {
                    bowlingStats = parseBowlingStats(playerRow, playerName)
                    break
                }
            }
        }

    }

    LaunchedEffect(
        matchMetadata,
        battingStats,
        bowlingStats,
        playerName
    ) {
        val metadata = matchMetadata

        if (metadata != null && playerName.isNotBlank()) {
            matchRecord = MatchRecord(
                playerName = playerName,
                matchDate = metadata.date,
                team1 = metadata.team1,
                team2 = metadata.team2,
                ground = metadata.ground,

                battingRuns = battingStats?.runs ?: 0,
                battingBalls = battingStats?.balls ?: 0,
                fours = battingStats?.fours ?: 0,
                sixes = battingStats?.sixes ?: 0,
                strikeRate = battingStats?.strikeRate ?: 0.0,

                overs = bowlingStats?.overs,
                wickets = bowlingStats?.wickets,
                runsConceded = bowlingStats?.runsConceded,
                economy = bowlingStats?.economy,
                catches = fieldingStats.catches,
                stumpings = fieldingStats.stumpings
            )
        } else {
            matchRecord = null
        }
    }

    LaunchedEffect(matchRecord) {
        android.util.Log.d(
            "MatchRecord",
            "Combined record: $matchRecord"
        )
    }

    LaunchedEffect(Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid

        if (uid != null) {
            FirebaseFirestore.getInstance()
                .collection("matchRecords")
                .whereEqualTo("userId", uid)
                .get()
                .addOnSuccessListener { documents ->
                    savedRecords = documents.documents.mapNotNull {
                        it.toObject(MatchRecord::class.java)
                    }
                    isLoadingRecords = false
                }
                .addOnFailureListener {
                    isLoadingRecords = false
                    message = "Could not load match history."
                }
        } else {
            isLoadingRecords = false
        }
    }

    // PDF picker
    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {

            matchedPlayerLine = ""
            fieldingStats = FieldingStats()
            battingStats = null
            bowlingStats = null
            matchMetadata = null
            matchRecord = null
            message = ""
            extractedText = ""
            selectedFile = uri.toString()

            scope.launch {
                isExtracting = true
                message = "Reading scorecard..."

                val result = withContext(Dispatchers.IO) {
                    extractPdfText(context, uri)
                }

                extractedText = result
                val metadataLines = result.lines()

                val matchIndex = metadataLines.indexOfFirst {
                    it.contains("Match", ignoreCase = true)
                }

                if (matchIndex != -1) {
                    android.util.Log.d(
                        "MatchMetadata",
                        metadataLines.drop(matchIndex).take(6).joinToString("\n")
                    )
                } else {
                    android.util.Log.d(
                        "MatchMetadata",
                        "Match header not found in metadata lines."
                    )
                }

                isExtracting = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF081426))
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onBack
            ) {
                Text("← Back")
            }

            Spacer(modifier = Modifier.weight(1f))

            TextButton(
                onClick = {
                    showMatchHistory = !showMatchHistory
                }
            ) {
                Text(
                    if (showMatchHistory) "Upload Match" else "Match History"
                )
            }
        }

        if (showMatchHistory) {

            Text(
                "YOUR MATCH HISTORY",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (isLoadingRecords) {

                CircularProgressIndicator()

            } else if (savedRecords.isEmpty()) {

                Text(
                    "No saved matches yet.",
                    color = Color.LightGray
                )

            } else {

                savedRecords.forEach { record ->

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF172C47)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                "${record.team1} vs ${record.team2}",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            )

                            Text(
                                "Date: ${record.matchDate}",
                                color = Color.LightGray
                            )

                            Text(
                                "Ground: ${record.ground}",
                                color = Color.LightGray
                            )

                            Divider(
                                modifier = Modifier.padding(vertical = 8.dp)
                            )

                            Text(
                                "BATTING",
                                color = Color(0xFF42A5F5),
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                "${record.battingRuns} runs off ${record.battingBalls} balls",
                                color = Color.White
                            )

                            Text(
                                "${record.fours} fours | ${record.sixes} sixes",
                                color = Color.White
                            )

                            Text(
                                "Strike Rate: ${record.strikeRate}",
                                color = Color.White
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                "BOWLING",
                                color = Color(0xFF42A5F5),
                                fontWeight = FontWeight.Bold
                            )

                            if (record.overs != null) {
                                Text(
                                    "${record.overs} overs | ${record.wickets} wickets",
                                    color = Color.White
                                )
                                Text(
                                    "Runs conceded: ${record.runsConceded}",
                                    color = Color.White
                                )
                                Text(
                                    "Economy: ${record.economy}",
                                    color = Color.White
                                )
                            } else {
                                Text(
                                    "No bowling figures recorded.",
                                    color = Color.LightGray
                                )
                            }
                            Text("Dialog state: $showDeleteDialog", color = Color.White)
                            if (showDeleteDialog) {
                                AlertDialog(
                                    onDismissRequest = {
                                        if (!isDeleting) {
                                            showDeleteDialog = false
                                            selectedRecord = null
                                        }
                                    },
                                    title = {
                                        Text("Delete Match Record?")
                                    },
                                    text = {
                                        Text("This match will be permanently removed from your match history.")
                                    },
                                    confirmButton = {
                                        TextButton(
                                            enabled = !isDeleting,
                                            onClick = {
                                                val record = selectedRecord
                                                val uid = FirebaseAuth.getInstance()
                                                    .currentUser?.uid

                                                if (record != null && uid != null) {
                                                    isDeleting = true

                                                    deleteMatchRecord(
                                                        record = record,
                                                        uid = uid,
                                                        onSuccess = {
                                                            savedRecords = savedRecords.filterNot {
                                                                it.matchDate == record.matchDate &&
                                                                        it.team1 == record.team1 &&
                                                                        it.team2 == record.team2
                                                            }

                                                            isDeleting = false
                                                            showDeleteDialog = false
                                                            selectedRecord = null
                                                            message = "Match deleted successfully."
                                                        },
                                                        onFailure = { error: String ->
                                                            isDeleting = false
                                                            message = "Delete failed: $error"
                                                        }
                                                    )
                                                }
                                            }
                                        ) {
                                            Text(if (isDeleting) "Deleting..." else "Delete")
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(
                                            enabled = !isDeleting,
                                            onClick = {
                                                showDeleteDialog = false
                                                selectedRecord = null
                                            }
                                        ) {
                                            Text("Cancel")
                                        }
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                selectedRecord = record
                                showDeleteDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFB3261E)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Delete Match")
                        }
                    }
                }
            }
        }


        if (!showMatchHistory) {

            Text(
                text = "Match Records",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Upload your completed match scorecard.",
                color = Color.LightGray,
                fontSize = 15.sp
            )

            // Upload card
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF142944)
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.UploadFile,
                        contentDescription = null,
                        tint = Color(0xFF42A5F5),
                        modifier = Modifier.size(45.dp)
                    )

                    Text(
                        "Upload Scorecard",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Registered player: $playerName",
                        color = Color.Yellow
                    )

                    Button(
                        onClick = {
                            pdfPicker.launch("application/pdf")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isExtracting
                    ) {
                        Icon(
                            Icons.Default.FileOpen,
                            contentDescription = null
                        )

                        Spacer(Modifier.width(8.dp))

                        Text(
                            if (isExtracting) {
                                "Reading PDF..."
                            } else {
                                "Choose Scorecard PDF"
                            }
                        )
                    }

                    if (selectedFile != null) {
                        Text(
                            "File selected successfully",
                            color = Color(0xFF81C784)
                        )
                    }
                }
            }

            // Player matching result
            if (matchedPlayerLine.isNotBlank()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF151C2A)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "PLAYER FOUND",
                            color = Color(0xFF81C784),
                            fontWeight = FontWeight.Bold
                        )

                        battingStats?.let { stats ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFF142944)
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "BATTING PERFORMANCE",
                                        color = Color(0xFF42A5F5),
                                        fontWeight = FontWeight.Bold
                                    )

                                    Text("Runs: ${stats.runs}", color = Color.White)
                                    Text("Balls: ${stats.balls}", color = Color.White)
                                    Text("Fours: ${stats.fours}", color = Color.White)
                                    Text("Sixes: ${stats.sixes}", color = Color.White)
                                    Text("Strike Rate: ${stats.strikeRate}", color = Color.White)
                                }
                            }
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFF172C47)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text(
                                    "BOWLING PERFORMANCE",
                                    color = Color(0xFF42A5F5),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                if (bowlingStats != null) {
                                    Text("Overs: ${bowlingStats!!.overs}")
                                    Text("Maidens: ${bowlingStats!!.maidens}")
                                    Text("Runs conceded: ${bowlingStats!!.runsConceded}")
                                    Text("Wickets: ${bowlingStats!!.wickets}")
                                    Text("Economy: ${bowlingStats!!.economy}")
                                    Text("Dot balls: ${bowlingStats!!.dotBalls}")
                                } else {
                                    Text(
                                        "No bowling figures recorded for this match.",
                                        color = Color.LightGray
                                    )
                                }
                            }
                        }

                        if (matchRecord != null) {
                            Spacer(modifier = Modifier.height(16.dp))

                            Button(
                                onClick = {
                                    val uid = FirebaseAuth.getInstance()
                                        .currentUser?.uid

                                    if (uid != null && !isSaving) {
                                        isSaving = true

                                        saveMatchRecord(
                                            record = matchRecord!!,
                                            uid = uid,
                                            onSuccess = {
                                                isSaving = false

                                                savedRecords = (
                                                        savedRecords.filterNot {
                                                            it.matchDate == matchRecord!!.matchDate &&
                                                                    it.team1 == matchRecord!!.team1 &&
                                                                    it.team2 == matchRecord!!.team2
                                                        } + matchRecord!!
                                                        )

                                                message = "Match record saved successfully!"
                                            },
                                            onFailure = { error ->
                                                isSaving = false
                                                message = "Save failed: $error"
                                            }
                                        )

                                        fun deleteMatchRecord(
                                            record: MatchRecord,
                                            uid: String,
                                            onSuccess: () -> Unit,
                                            onFailure: (String) -> Unit
                                        ) {
                                            val matchId = listOf(
                                                uid,
                                                record.matchDate,
                                                record.team1,
                                                record.team2
                                            ).joinToString("_")
                                                .replace(Regex("[^A-Za-z0-9_]"), "_")

                                            FirebaseFirestore.getInstance()
                                                .collection("matchRecords")
                                                .document(matchId)
                                                .delete()
                                                .addOnSuccessListener {
                                                    onSuccess()
                                                }
                                                .addOnFailureListener { exception ->
                                                    onFailure(
                                                        exception.message
                                                            ?: "Could not delete match record."
                                                    )
                                                }
                                        }
                                    }
                                },
                                enabled = !isSaving &&
                                        matchRecord != null &&
                                        matchedPlayerLine.isNotBlank()
                            ) {
                                Text(
                                    if (isSaving) "Saving..." else "Save Match Record"
                                )
                            }
                        }
                    }

                    Text(
                        matchedPlayerLine,
                        color = Color.White
                    )
                }
            }
            if (extractedText.isNotBlank()) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF142944)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Extracted Scorecard",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            extractedText,
                            color = Color.LightGray,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        } else if (extractedText.isNotBlank()) {
            Text(
                text = if (playerName.isBlank()) {
                    "Waiting for registered player name..."
                } else {
                    "Player not found. Registered name: $playerName"
                },
                color = Color(0xFFFFB74D)
            )
        }

        // Extraction message
        if (message.isNotBlank()) {
            Text(
                message,
                color = Color(0xFF81C784)
            )
        }

        // Extracted PDF text


        // Back button
        Button(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF263B55)
            )
        ) {
            Text("Back")
        }
    }
}


data class BattingStats(
    val playerName: String = "",
    val runs: Int = 0,
    val balls: Int = 0,
    val minutes: Int = 0,
    val fours: Int = 0,
    val sixes: Int = 0,
    val strikeRate: Double = 0.0,
    val dismissal: String = ""
)
data class FieldingStats(
    val catches: Int = 0,
    val stumpings: Int = 0
)

fun parseBattingStats(
    line: String,
    playerName: String
): BattingStats? {

    val regex = Regex(
        """^\s*\d+\s+.*?\s+(.+?)\s+(\d+)\s+(\d+)\s+(\d+)\s+(\d+)\s+(\d+)\s+([\d.]+)\s*$"""
    )

    val match = regex.find(line) ?: return null

    val values = match.groupValues

    return BattingStats(
        playerName = playerName,
        dismissal = values[1].trim(),
        runs = values[2].toInt(),
        balls = values[3].toInt(),
        minutes = values[4].toInt(),
        fours = values[5].toInt(),
        sixes = values[6].toInt(),
        strikeRate = values[7].toDouble()
    )
}

fun parseFieldingStats(
    battingLines: List<String>,
    playerName: String
): FieldingStats {

    var catches = 0
    var stumpings = 0

    battingLines.forEach { line ->

        val dismissal = parseBattingStats(line, "")
            ?.dismissal
            ?.trim()
            ?: return@forEach

        val escapedName = Regex.escape(playerName)

        when {
            Regex(
                """\bc\s+(?:†)?$escapedName\b""",
                RegexOption.IGNORE_CASE
            ).containsMatchIn(dismissal) -> {
                catches++
            }

            Regex(
                """\bc\s*&\s*b\s+$escapedName\b""",
                RegexOption.IGNORE_CASE
            ).containsMatchIn(dismissal) -> {
                catches++
            }

            Regex(
                """\bst\s+(?:†)?$escapedName\b""",
                RegexOption.IGNORE_CASE
            ).containsMatchIn(dismissal) -> {
                stumpings++
            }
        }
    }

    return FieldingStats(
        catches = catches,
        stumpings = stumpings
    )
}

data class BowlingStats(
    val playerName: String = "",
    val overs: String = "",
    val maidens: Int = 0,
    val runsConceded: Int = 0,
    val wickets: Int = 0,
    val dotBalls: Int = 0,
    val foursConceded: Int = 0,
    val sixesConceded: Int = 0,
    val wides: Int = 0,
    val noBalls: Int = 0,
    val economy: Double = 0.0
)

fun parseBowlingStats(
    line: String,
    playerName: String
): BowlingStats? {

    val regex = Regex(
        """^\s*\d+\s+(.+?)\s+(\d+(?:\.\d+)?)\s+(\d+)\s+(\d+)\s+(\d+)\s+(\d+)\s+(\d+)\s+(\d+)\s+(\d+)\s+(\d+)\s+([\d.]+)\s*$"""
    )

    val match = regex.find(line) ?: return null
    val values = match.groupValues

    if (!values[1].trim().equals(playerName, ignoreCase = true)) {
        return null
    }

    return BowlingStats(
        playerName = playerName,
        overs = values[2],
        maidens = values[3].toInt(),
        runsConceded = values[4].toInt(),
        wickets = values[5].toInt(),
        dotBalls = values[6].toInt(),
        foursConceded = values[7].toInt(),
        sixesConceded = values[8].toInt(),
        wides = values[9].toInt(),
        noBalls = values[10].toInt(),
        economy = values[11].toDouble()
    )
}

fun findBowlingStats(
    extractedText: String,
    playerName: String
): BowlingStats? {

    val lines = extractedText.lines()

    val headerIndexes = lines.indices.filter { index ->
        lines[index].contains("Bowler", ignoreCase = true) &&
                lines[index].contains("Eco", ignoreCase = true)
    }

    for (headerIndex in headerIndexes) {
        for (line in lines.drop(headerIndex + 1)) {

            val result = parseBowlingStats(line, playerName)

            if (result != null) {
                return result
            }
        }
    }

    return null
}


data class MatchRecord(
    val playerName: String = "",
    val matchDate: String = "",
    val team1: String = "",
    val team2: String = "",
    val ground: String = "",

    // Batting
    val battingRuns: Int = 0,
    val battingBalls: Int = 0,
    val fours: Int = 0,
    val sixes: Int = 0,
    val strikeRate: Double = 0.0,

    // Bowling
    val overs: String? = null,
    val wickets: Int? = null,
    val runsConceded: Int? = null,
    val economy: Double? = null,

    // Fielding
    val catches: Int = 0,
    val stumpings: Int = 0
)


data class MatchMetadata(
    val team1: String = "",
    val team2: String = "",
    val ground: String = "",
    val date: String = ""
)


fun parseMatchMetadata(text: String): MatchMetadata? {
    val lines = text.lines().map { it.trim() }

    val matchIndex = lines.indexOfFirst {
        it.startsWith("Match ", ignoreCase = true) &&
                it.contains("vs", ignoreCase = true)
    }

    if (matchIndex == -1) return null

    var matchLine = lines[matchIndex]

    // Join the second team name if it is on the next line.
    if (matchLine.endsWith("vs", ignoreCase = true)) {
        val nextLine = lines.getOrNull(matchIndex + 1) ?: return null
        matchLine = "$matchLine $nextLine"
    }

    val teams = matchLine
        .removePrefix("Match ")
        .split(Regex("\\s+vs\\s+", RegexOption.IGNORE_CASE))

    if (teams.size != 2) return null

    val groundIndex = lines.indexOfFirst {
        it.startsWith("Ground ", ignoreCase = true)
    }

    val dateIndex = lines.indexOfFirst {
        it.startsWith("Date ", ignoreCase = true)
    }

    val ground = if (groundIndex != -1) {
        lines.subList(
            groundIndex,
            if (dateIndex > groundIndex) dateIndex else groundIndex + 1
        ).joinToString(" ")
            .removePrefix("Ground ")
            .trim()
            .trimEnd(',')
    } else ""

    val date = if (dateIndex != -1) {
        Regex("""\d{4}-\d{2}-\d{2}""")
            .find(lines[dateIndex])?.value ?: ""
    } else ""

    return MatchMetadata(
        team1 = teams[0].trim(),
        team2 = teams[1].trim(),
        ground = ground,
        date = date
    )
}

fun saveMatchRecord(
    record: MatchRecord,
    uid: String,
    onSuccess: () -> Unit,
    onFailure: (String) -> Unit
) {

    val db = FirebaseFirestore.getInstance()

    db.collection("users")
        .document(uid)
        .get()
        .addOnSuccessListener { userDocument ->

            val academy = userDocument.getString("academy") ?: ""

            val matchId = listOf(
                uid,
                record.matchDate,
                record.team1,
                record.team2
            ).joinToString("_")
                .replace(Regex("[^A-Za-z0-9_]"), "_")

            val data = hashMapOf(
                "userId" to uid,
                "playerName" to record.playerName,
                "academy" to academy,
                "matchDate" to record.matchDate,
                "team1" to record.team1,
                "team2" to record.team2,
                "ground" to record.ground,
                "battingRuns" to record.battingRuns,
                "battingBalls" to record.battingBalls,
                "fours" to record.fours,
                "sixes" to record.sixes,
                "strikeRate" to record.strikeRate,
                "overs" to record.overs,
                "wickets" to record.wickets,
                "runsConceded" to record.runsConceded,
                "economy" to record.economy,
                "catches" to record.catches,
                "stumpings" to record.stumpings,
                "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
            )

            db.collection("matchRecords")
                .document(matchId)
                .set(data)
                .addOnSuccessListener {
                    onSuccess()
                }
                .addOnFailureListener { exception ->
                    onFailure(exception.message ?: "Could not save match record.")
                }
        }
        .addOnFailureListener { exception ->
            onFailure(exception.message ?: "Could not retrieve player academy.")
        }


}

fun deleteMatchRecord(
    record: MatchRecord,
    uid: String,
    onSuccess: () -> Unit,
    onFailure: (String) -> Unit
) {
    val matchId = listOf(
        uid,
        record.matchDate,
        record.team1,
        record.team2
    ).joinToString("_")
        .replace(Regex("[^A-Za-z0-9_]"), "_")

    FirebaseFirestore.getInstance()
        .collection("matchRecords")
        .document(matchId)
        .delete()
        .addOnSuccessListener {
            onSuccess()
        }
        .addOnFailureListener { exception ->
            onFailure(
                exception.message ?: "Could not delete match record."
            )
        }
}

fun extractPdfText(
    context: Context,
    uri: Uri
): String {
    return try {
        val inputStream = context.contentResolver
            .openInputStream(uri) ?: return ""

        val document = PDDocument.load(inputStream)
        val stripper = PDFTextStripper()
        val text = stripper.getText(document)

        document.close()
        inputStream.close()

        text
    } catch (e: Exception) {
        ""
    }
}

fun extractBattingStats(text: String, playerName: String): Map<String, String> {
    val lines = text.lines()
    val playerLine = lines.firstOrNull {
        it.contains(playerName, ignoreCase = true)
    } ?: return emptyMap()

    val values = playerLine.trim().split(Regex("\\s+"))

    return mapOf(
        "player" to playerName,
        "rawLine" to playerLine,
        "values" to values.joinToString(" | ")
    )
}

data class ImportedPlayerStats(
    val playerName: String,
    val runs: Int? = null,
    val balls: Int? = null,
    val fours: Int? = null,
    val sixes: Int? = null,
    val strikeRate: Double? = null,
    val dismissal: String? = null,
    val overs: String? = null,
    val runsConceded: Int? = null,
    val wickets: Int? = null,
    val economy: Double? = null
)

fun parseCricsHeroesScorecard(
    text: String,
    playerName: String
): ImportedPlayerStats? {

    if (playerName.isBlank()) return null

    val lines = text.lines()

    val playerPrefix = Regex(
        """^\s*\d+\s+${Regex.escape(playerName)}(?:\s|\()""",
        RegexOption.IGNORE_CASE
    )

    var batting: ImportedPlayerStats? = null
    var bowling: ImportedPlayerStats? = null

    for (line in lines) {

        if (!playerPrefix.containsMatchIn(line)) continue

        val battingMatch = Regex(
            """\s+(\d+)\s+(\d+)\s+\d+\s+(\d+)\s+(\d+)\s+([\d.]+)\s*$"""
        ).find(line)

        if (battingMatch != null) {
            val match = battingMatch

            batting = ImportedPlayerStats(
                playerName = playerName,
                runs = match.groupValues[1].toInt(),
                balls = match.groupValues[2].toInt(),
                fours = match.groupValues[3].toInt(),
                sixes = match.groupValues[4].toInt(),
                strikeRate = match.groupValues[5].toDouble(),
                dismissal = line.substringBefore(
                    match.value
                ).trim()
            )
        }

        val bowlingMatch = Regex(
            """\s+(\d+(?:\.\d+)?)\s+\d+\s+(\d+)\s+(\d+)\s+\d+\s+\d+\s+\d+\s+\d+\s+\d+\s+([\d.]+)\s*$"""
        ).find(line)

        if (bowlingMatch != null) {
            val match = bowlingMatch

            bowling = ImportedPlayerStats(
                playerName = playerName,
                overs = match.groupValues[1],
                runsConceded = match.groupValues[2].toInt(),
                wickets = match.groupValues[3].toInt(),
                economy = match.groupValues[4].toDouble()
            )
        }
    }

    return if (batting != null || bowling != null) {
        (batting ?: ImportedPlayerStats(playerName))
            .copy(
                overs = bowling?.overs,
                runsConceded = bowling?.runsConceded,
                wickets = bowling?.wickets,
                economy = bowling?.economy
            )
    } else {
        null
    }
}


@Composable
fun CoachPlayersScreen(
    academyName: String,
    onBack: () -> Unit,
    onPlayerClick: (String) -> Unit
) {
    val db = FirebaseFirestore.getInstance()

    var players by remember {
        mutableStateOf<List<Map<String, String>>>(emptyList())
    }
    var isLoading by remember {
        mutableStateOf(true)
    }
    var searchQuery by remember {
        mutableStateOf("")
    }
    var errorMessage by remember {
        mutableStateOf("")
    }

    LaunchedEffect(academyName) {
        if (academyName.isBlank()) {
            isLoading = false
            errorMessage = "Academy information is missing."
        } else {
            db.collection("users")
                .whereEqualTo("role", "Player")
                .whereEqualTo("academy", academyName)
                .get()
                .addOnSuccessListener { documents ->
                    players = documents.documents.map { document ->
                        mapOf(
                            "id" to document.id,
                            "name" to (document.getString("name") ?: "Unnamed Player"),
                            "email" to (document.getString("email") ?: ""),
                            "role" to (document.getString("playerRole") ?: "Player")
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

    val filteredPlayers = players.filter {
        it["name"].orEmpty().contains(searchQuery, ignoreCase = true)
    }

    val navy = Color(0xFF0B1220)
    val card = Color(0xFF151F32)
    val blue = Color(0xFF3985FF)
    val muted = Color(0xFF9AAAC2)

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
            "My Players",
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            academyName,
            color = muted,
            fontSize = 14.sp
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search players") },
            singleLine = true
        )

        when {
            isLoading -> {
                CircularProgressIndicator(color = blue)
            }

            errorMessage.isNotBlank() -> {
                Text(errorMessage, color = Color.Red)
            }

            filteredPlayers.isEmpty() -> {
                Text(
                    if (players.isEmpty())
                        "No players registered in this academy yet."
                    else
                        "No players match your search.",
                    color = muted
                )
            }

            else -> {
                filteredPlayers.forEach { player ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onPlayerClick(player["id"].orEmpty())
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = card
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                player["name"].orEmpty(),
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                player["email"].orEmpty(),
                                color = muted,
                                fontSize = 13.sp
                            )

                            Text(
                                "Player",
                                color = blue,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CoachPlayerProfileScreen(
    playerId: String,
    academyName: String,
    onBack: () -> Unit
) {
    val db = FirebaseFirestore.getInstance()

    var playerData by remember {
        mutableStateOf<Map<String, Any>?>(null)
    }
    var isLoading by remember {
        mutableStateOf(true)
    }
    var errorMessage by remember {
        mutableStateOf("")
    }

    var playerMatches by remember {
        mutableStateOf<List<MatchRecord>>(emptyList())
    }

    var isLoadingMatches by remember {
        mutableStateOf(true)
    }

    LaunchedEffect(playerId) {
        db.collection("users")
            .document(playerId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    playerData = document.data
                } else {
                    errorMessage = "Player profile not found."
                }
                isLoading = false
            }
            .addOnFailureListener { exception ->
                errorMessage = exception.message ?: "Could not load profile."
                isLoading = false
            }
    }

    LaunchedEffect(playerId) {
        db.collection("matchRecords")
            .whereEqualTo("userId", playerId)
            .whereEqualTo("academy", academyName)
            .get()
            .addOnSuccessListener { documents ->
                playerMatches = documents.documents.mapNotNull {
                    it.toObject(MatchRecord::class.java)
                }
                isLoadingMatches = false
            }
            .addOnFailureListener {
                isLoadingMatches = false
                errorMessage = "Could not load player match records."
            }
    }

    val navy = Color(0xFF0B1220)
    val card = Color(0xFF151F32)
    val blue = Color(0xFF3985FF)
    val muted = Color(0xFF9AAAC2)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(navy)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("← Back", color = blue)
        }

        Text(
            "Player Profile",
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        when {
            isLoading -> CircularProgressIndicator(color = blue)

            errorMessage.isNotBlank() ->
                Text(errorMessage, color = Color.Red)

            playerData != null -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = card
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            playerData?.get("name")?.toString()
                                ?: "Unnamed Player",
                            color = Color.White,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            playerData?.get("email")?.toString() ?: "No email",
                            color = muted
                        )

                        Text(
                            "Academy: ${playerData?.get("academy") ?: "Not specified"}",
                            color = muted
                        )

                        Text(
                            "Role: ${playerData?.get("role") ?: "Player"}",
                            color = blue
                        )
                    }
                }



                Text(
                    "CAREER PERFORMANCE",
                    color = muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                if (isLoadingMatches) {
                    CircularProgressIndicator(color = blue)
                } else {
                    val totalRuns = playerMatches.sumOf { it.battingRuns }
                    val totalBalls = playerMatches.sumOf { it.battingBalls }
                    val totalFours = playerMatches.sumOf { it.fours }
                    val totalSixes = playerMatches.sumOf { it.sixes }

                    val strikeRate = if (totalBalls > 0) {
                        totalRuns * 100.0 / totalBalls
                    } else {
                        0.0
                    }

                    val bowlingMatches = playerMatches.filter { it.overs != null }

                    val totalWickets = bowlingMatches.sumOf { it.wickets ?: 0 }
                    val totalRunsConceded = bowlingMatches.sumOf { it.runsConceded ?: 0 }

                    val totalBowlingBalls = bowlingMatches.sumOf {
                        val parts = it.overs?.split(".")
                        val overs = parts?.getOrNull(0)?.toIntOrNull() ?: 0
                        val balls = parts?.getOrNull(1)?.toIntOrNull() ?: 0
                        overs * 6 + balls
                    }

                    val totalOvers = "${totalBowlingBalls / 6}.${totalBowlingBalls % 6}"

                    val economy = if (totalBowlingBalls > 0) {
                        totalRunsConceded * 6.0 / totalBowlingBalls
                    } else {
                        0.0
                    }

                    val bestBatting = playerMatches.maxByOrNull { it.battingRuns }

                    val bestBowling = bowlingMatches.maxWithOrNull(
                        compareBy<MatchRecord> { it.wickets ?: 0 }
                            .thenBy { -(it.runsConceded ?: 0) }
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("BATTING", color = blue, fontWeight = FontWeight.Bold)
                                Text("Matches: ${playerMatches.size}")
                                Text("Runs: $totalRuns")
                                Text("Balls faced: $totalBalls")
                                Text("Fours: $totalFours")
                                Text("Sixes: $totalSixes")
                                Text("Strike Rate: ${"%.2f".format(strikeRate)}")
                            }
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("BOWLING", color = blue, fontWeight = FontWeight.Bold)
                                Text("Overs: $totalOvers")
                                Text("Wickets: $totalWickets")
                                Text("Runs Conceded: $totalRunsConceded")
                                Text("Economy: ${"%.2f".format(economy)}")
                            }
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("BEST BATTING", color = blue, fontWeight = FontWeight.Bold)

                                if (bestBatting != null) {
                                    Text("${bestBatting.battingRuns} runs (${bestBatting.battingBalls} balls)")
                                    Text("Fours: ${bestBatting.fours} | Sixes: ${bestBatting.sixes}")
                                } else {
                                    Text("No batting records yet")
                                }
                            }
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("BEST BOWLING", color = blue, fontWeight = FontWeight.Bold)

                                if (bestBowling != null) {
                                    Text("${bestBowling.wickets ?: 0}/${bestBowling.runsConceded ?: 0}")
                                    Text("Overs: ${bestBowling.overs}")
                                } else {
                                    Text("No bowling records yet")
                                }
                            }
                        }
                    }
                }

            }
        }
    }

}


@Composable
fun LeaderboardScreen(
    academyName: String,
    onBack: () -> Unit
) {
    var selectedCategory by remember {
        mutableStateOf("Overall")
    }

    val db = FirebaseFirestore.getInstance()

    var leaderboardEntries by remember {
        mutableStateOf<List<LeaderboardEntry>>(emptyList())
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var errorMessage by remember {
        mutableStateOf("")
    }
    val categories = listOf(
        "Batting",
        "Bowling",
        "Fielding",
        "Captaincy",
        "Overall"
    )


    LaunchedEffect(academyName) {
        isLoading = true
        errorMessage = ""

        db.collection("matchRecords")
            .whereEqualTo("academy", academyName)
            .get()
            .addOnSuccessListener { recordsSnapshot ->

                val groupedRecords = recordsSnapshot.documents
                    .groupBy { it.getString("userId") ?: "" }
                    .filterKeys { it.isNotBlank() }

                val entries = groupedRecords.map { (playerId, playerRecords) ->

                    val totalRuns = playerRecords.sumOf {
                        it.getLong("battingRuns") ?: 0L
                    }.toInt()

                    val totalBalls = playerRecords.sumOf {
                        it.getLong("battingBalls") ?: 0L
                    }.toInt()

                    val totalWickets = playerRecords.sumOf {
                        it.getLong("wickets") ?: 0L
                    }.toInt()
                    val totalCatches = playerRecords.sumOf {
                        it.getLong("catches") ?: 0L
                    }.toInt()

                    val totalStumpings = playerRecords.sumOf {
                        it.getLong("stumpings") ?: 0L
                    }.toInt()

                    val totalConceded = playerRecords.sumOf {
                        it.getLong("runsConceded") ?: 0L
                    }.toInt()

                    val totalOvers = playerRecords.sumOf {
                        val overs = it.getString("overs")
                            ?.toDoubleOrNull() ?: 0.0
                        val whole = overs.toInt()
                        val balls = ((overs - whole) * 10).toInt()
                        whole * 6 + balls
                    }

                    LeaderboardEntry(
                        playerId = playerId,
                        playerName = playerRecords.first()
                            .getString("playerName") ?: "Player",
                        matches = playerRecords.size,
                        runs = totalRuns,
                        balls = totalBalls,
                        wickets = totalWickets,
                        runsConceded = totalConceded,
                        fours = playerRecords.sumOf {
                            (it.getLong("fours") ?: 0L).toInt()
                        },
                        sixes = playerRecords.sumOf {
                            (it.getLong("sixes") ?: 0L).toInt()
                        },
                        strikeRate = if (totalBalls > 0)
                            totalRuns * 100.0 / totalBalls else 0.0,
                        economy = if (totalOvers > 0)
                            totalConceded * 6.0 / totalOvers else 0.0,
                        catches = totalCatches,
                        stumpings = totalStumpings
                    )
                }

                leaderboardEntries = entries
                isLoading = false
            }
            .addOnFailureListener { e ->
                errorMessage = e.localizedMessage
                    ?: "Could not load match records"
                isLoading = false
            }
    }


    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("← Back", color = ElectricBlue)
            }

            Spacer(Modifier.width(12.dp))

            Text(
                "LEADERBOARD",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Spacer(Modifier.height(8.dp))

        Text(
            academyName,
            color = ElectricBlue,
            fontSize = 14.sp
        )

        Spacer(Modifier.height(24.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEach { category ->
                val selected = selectedCategory == category

                Surface(
                    modifier = Modifier.clickable {
                        selectedCategory = category
                    },
                    shape = RoundedCornerShape(20.dp),
                    color = if (selected) ElectricBlue else DarkCard
                ) {
                    Text(
                        category,
                        modifier = Modifier.padding(
                            horizontal = 12.dp,
                            vertical = 10.dp
                        ),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(28.dp))

        Text(
            selectedCategory.uppercase(),
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        Text(
            when (selectedCategory) {
                "Batting" -> "Rank players by batting performance."
                "Bowling" -> "Rank players by bowling performance."
                "Fielding" -> "Rank players by fielding contributions."
                "Captaincy" -> "Rank players by captaincy performance."
                else -> "AI-powered ranking based on overall match impact."
            },
            color = LightGrey,
            fontSize = 14.sp
        )

        Spacer(Modifier.height(20.dp))


        when {
            isLoading -> {
                CircularProgressIndicator(color = ElectricBlue)
            }

            errorMessage.isNotBlank() -> {
                Text(
                    errorMessage,
                    color = Color.Red,
                    fontSize = 13.sp
                )
            }

                    selectedCategory == "Captaincy" ||
                    selectedCategory == "Overall" -> {
                Text(
                    when (selectedCategory) {
                        "Fielding" -> "Fielding rankings will appear when catches and run-outs are recorded."
                        "Captaincy" -> "Captaincy rankings will appear when captaincy results are recorded."
                        else -> "AI overall rankings will be introduced after all performance categories are available."
                    },
                    color = LightGrey,
                    fontSize = 14.sp
                )
            }

            leaderboardEntries.none { it.matches > 0 } -> {
                Text(
                    "No match performances recorded yet.",
                    color = LightGrey,
                    fontSize = 14.sp
                )
            }

            else -> {
                val rankedPlayers = when (selectedCategory) {
                    "Batting" -> leaderboardEntries
                        .filter { it.matches > 0 }
                        .sortedByDescending { it.runs }

                    "Bowling" -> leaderboardEntries
                        .filter { it.matches > 0 }
                        .sortedWith(
                            compareByDescending<LeaderboardEntry> { it.wickets }
                                .thenBy { it.economy }
                        )

                    "Fielding" -> leaderboardEntries
                        .filter { it.catches > 0 || it.stumpings > 0 }
                        .sortedWith(
                            compareByDescending<LeaderboardEntry> {
                                it.catches + it.stumpings
                            }.thenByDescending {
                                it.catches
                            }
                        )

                    else -> emptyList()
                }

                if (rankedPlayers.isEmpty()) {
                    Text(
                        if (selectedCategory == "Fielding") {
                            "No fielding contributions recorded yet."
                        } else {
                            "No match performances recorded yet."
                        },
                        color = LightGrey,
                        fontSize = 14.sp
                    )
                } else {
                    rankedPlayers.forEachIndexed { index, entry ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = DarkCard
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(15.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "#${index + 1}",
                                    color = ElectricBlue,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Spacer(Modifier.width(14.dp))

                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        entry.playerName,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )

                                    Text(
                                        "${entry.matches} match(es)",
                                        color = LightGrey,
                                        fontSize = 12.sp
                                    )
                                }

                                Column(
                                    horizontalAlignment = Alignment.End
                                ) {
                                    when (selectedCategory) {
                                        "Batting" -> {
                                            Text("${entry.runs} runs")
                                            Text("SR ${"%.2f".format(entry.strikeRate)}")
                                        }

                                        "Bowling" -> {
                                            Text("${entry.wickets} wickets")
                                            Text("Econ ${"%.2f".format(entry.economy)}")
                                        }

                                        "Fielding" -> {
                                            Text("${entry.catches} catches")
                                            Text("${entry.stumpings} stumpings")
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
}


data class LeaderboardEntry(
    val playerId: String = "",
    val playerName: String = "",
    val matches: Int = 0,

    // Batting
    val runs: Int = 0,
    val balls: Int = 0,
    val fours: Int = 0,
    val sixes: Int = 0,
    val strikeRate: Double = 0.0,

    // Bowling
    val wickets: Int = 0,
    val runsConceded: Int = 0,
    val economy: Double = 0.0,

    // Fielding
    val catches: Int = 0,
    val stumpings: Int = 0
)


@Composable
fun CoachPerformanceReportsScreen(
    academyName: String,
    onBack: () -> Unit
) {
    val db = FirebaseFirestore.getInstance()

    var players by remember {
        mutableStateOf<List<Map<String, String>>>(emptyList())
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var searchQuery by remember {
        mutableStateOf("")
    }

    var selectedPlayer by remember {
        mutableStateOf<Map<String, String>?>(null)
    }

    var playerMatches by remember {
        mutableStateOf<List<MatchRecord>>(emptyList())
    }

    var isLoadingReport by remember {
        mutableStateOf(false)
    }

    var errorMessage by remember {
        mutableStateOf("")
    }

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
                            "name" to (document.getString("name") ?: "Unnamed Player"),
                            "role" to (document.getString("playerRole") ?: "Player")
                        )
                    }
                    isLoading = false
                }
                .addOnFailureListener {
                    errorMessage = it.message ?: "Could not load players."
                    isLoading = false
                }
        }
    }

    LaunchedEffect(selectedPlayer) {
        val playerId = selectedPlayer?.get("id")

        if (playerId != null) {
            isLoadingReport = true

            db.collection("matchRecords")
                .whereEqualTo("userId", playerId)
                .whereEqualTo("academy", academyName)
                .get()
                .addOnSuccessListener { documents ->
                    playerMatches = documents.documents.mapNotNull {
                        it.toObject(MatchRecord::class.java)
                    }
                    isLoadingReport = false
                }
                .addOnFailureListener {
                    isLoadingReport = false
                    errorMessage = "Could not load performance records."
                }
        } else {
            playerMatches = emptyList()
        }
    }

    val filteredPlayers = players.filter {
        it["name"].orEmpty().contains(searchQuery, ignoreCase = true)
    }

    val navy = Color(0xFF0B1220)
    val card = Color(0xFF151F32)
    val blue = Color(0xFF3985FF)
    val muted = Color(0xFF9AAAC2)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(navy)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("← Back", color = blue)
        }

        Text(
            "PERFORMANCE REPORTS",
            color = Color.White,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Player scouting and performance analysis",
            color = muted,
            fontSize = 14.sp
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = {
                searchQuery = it
                selectedPlayer = null
            },
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text("Search academy players...")
            },
            singleLine = true
        )

        when {
            isLoading -> {
                CircularProgressIndicator(color = blue)
            }

            errorMessage.isNotBlank() -> {
                Text(errorMessage, color = Color.Red)
            }

            filteredPlayers.isEmpty() -> {
                Text(
                    "No matching players found.",
                    color = muted
                )
            }

            else -> {
                filteredPlayers.forEach { player ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedPlayer = player
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = card
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    player["name"].orEmpty(),
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    player["role"].orEmpty(),
                                    color = muted,
                                    fontSize = 13.sp
                                )
                            }

                            Text(
                                "VIEW REPORT →",
                                color = blue,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }


        selectedPlayer?.let { player ->

            val totalRuns = playerMatches.sumOf { it.battingRuns }
            val totalWickets = playerMatches.sumOf { it.wickets ?: 0 }
            val totalCatches = playerMatches.sumOf { it.catches }
            val totalStumpings = playerMatches.sumOf { it.stumpings }
            val totalMatches = playerMatches.size

            val totalBalls = playerMatches.sumOf { it.battingBalls }

            val strikeRate = if (totalBalls > 0)
                totalRuns * 100.0 / totalBalls else 0.0

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

                Text(
                    "PLAYER PERFORMANCE",
                    color = blue,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = card
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {

                        Text(
                            player["name"].orEmpty(),
                            color = Color.White,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "${player["role"]}  •  $totalMatches Matches",
                            color = muted
                        )

                        HorizontalDivider(color = muted.copy(alpha = 0.3f))

                        Text("BATTING", color = blue, fontWeight = FontWeight.Bold)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("$totalRuns", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                Text("Runs", color = muted)
                            }
                            Column {
                                Text(String.format("%.2f", strikeRate), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                Text("Strike Rate", color = muted)
                            }
                        }

                        HorizontalDivider(color = muted.copy(alpha = 0.3f))

                        Text("BOWLING", color = blue, fontWeight = FontWeight.Bold)

                        Text(
                            "$totalWickets Wickets",
                            color = Color.White,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold
                        )

                        HorizontalDivider(color = muted.copy(alpha = 0.3f))

                        Text("FIELDING", color = blue, fontWeight = FontWeight.Bold)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("$totalCatches Catches", color = Color.White)
                            Text("$totalStumpings Stumpings", color = Color.White)
                        }
                    }
                }
            }
        }

    }
}

@Composable
fun CoachMatchesScreen(
    academyName: String,
    onBack: () -> Unit
) {
    var selectedSection by remember {
        mutableStateOf("Matches")
    }

    var showCreateForm by remember {
        mutableStateOf(false)
    }
    var isEditingEvent by remember {
        mutableStateOf(false)
    }

    var editingEventId by remember {
        mutableStateOf("")
    }

    var showDeleteDialog by remember {
        mutableStateOf(false)
    }

    var selectedEventId by remember {
        mutableStateOf("")
    }

    var eventTitle by remember { mutableStateOf("") }
    var opponentOrLevel by remember { mutableStateOf("") }
    var eventVenue by remember { mutableStateOf("") }
    var eventDate by remember { mutableStateOf("") }
    var registrationDeadline by remember { mutableStateOf("") }
    var eventDescription by remember { mutableStateOf("") }

    val db = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()
    val currentUid = auth.currentUser?.uid

    var isSaving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf("") }
    var deleteError by remember { mutableStateOf("") }

    var events by remember {
        mutableStateOf<List<Map<String, String>>>(emptyList())
    }
    var academyPlayers by remember {
        mutableStateOf<List<Map<String, String>>>(emptyList())
    }

    var selectedPlayerIds by remember {
        mutableStateOf(setOf<String>())
    }
    var eventPlayerIds by remember {
        mutableStateOf<Map<String, List<String>>>(emptyMap())
    }

    var showPlayerDropdown by remember {
        mutableStateOf(false)
    }

    var isLoadingEvents by remember {
        mutableStateOf(true)
    }

    val navy = Color(0xFF0B1220)
    val card = Color(0xFF151F32)
    val blue = Color(0xFF3985FF)
    val muted = Color(0xFF9AAAC2)

    // LOAD MATCHES AND TRIALS

    LaunchedEffect(academyName, selectedSection) {

        events = emptyList()

        db.collection("users")
            .whereEqualTo("academy", academyName)
            .whereEqualTo("role", "Player")
            .get()
            .addOnSuccessListener { documents ->
                academyPlayers = documents.documents.map { document ->
                    mapOf(
                        "id" to document.id,
                        "name" to (
                                document.getString("name")
                                    ?: document.getString("fullName")
                                    ?: "Player"
                                )
                    )
                }
            }

        if (academyName.isBlank()) {
            isLoadingEvents = false
        } else {
            isLoadingEvents = true

            val eventType = if (selectedSection == "Matches") {
                "MATCH"
            } else {
                "TRIAL"
            }

            db.collection("academyEvents")
                .whereEqualTo("academy", academyName)
                .whereEqualTo("type", eventType)
                .get()
                .addOnSuccessListener { documents ->

                    events = documents.documents.map { document ->
                        mapOf(
                            "id" to document.id,
                            "title" to (document.getString("title") ?: ""),
                            "opponentOrLevel" to (document.getString("opponentOrLevel") ?: ""),
                            "venue" to (document.getString("venue") ?: ""),
                            "eventDate" to (document.getString("eventDate") ?: ""),
                            "registrationDeadline" to (document.getString("registrationDeadline") ?: ""),
                            "description" to (document.getString("description") ?: "")
                        )
                    }

                    eventPlayerIds = documents.documents.associate { document ->
                        document.id to (
                                document.get("playerIds") as? List<String>
                                    ?: emptyList()
                                )
                    }

                    isLoadingEvents = false
                }
                .addOnFailureListener { exception ->
                    saveError = exception.message ?: "Could not load events."
                    isLoadingEvents = false
                }
        }
    }

    // MAIN SCREEN

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(navy)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {

        TextButton(onClick = onBack) {
            Text("← Back", color = blue)
        }

        Text(
            "Matches & Trials",
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            academyName,
            color = muted,
            fontSize = 14.sp
        )

        // SECTION SELECTOR

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf("Matches", "Trials").forEach { section ->

                Button(
                    onClick = {
                        selectedSection = section
                        saveError = ""
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedSection == section) {
                            blue
                        } else {
                            card
                        }
                    )
                ) {
                    Text(section)
                }
            }
        }

        // CREATE EVENT BUTTON

        Button(
            onClick = {
                isEditingEvent = false
                editingEventId = ""

                eventTitle = ""
                opponentOrLevel = ""
                eventVenue = ""
                eventDate = ""
                registrationDeadline = ""
                eventDescription = ""

                showCreateForm = true
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = blue
            )
        ) {
            Text("+ Create ${selectedSection.removeSuffix("s")}")
        }

        // EVENT LIST

        Text(
            if (selectedSection == "Matches") {
                "Upcoming Matches"
            } else {
                "District, State & Cluster Trials"
            },
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        when {
            isLoadingEvents -> {
                CircularProgressIndicator(color = blue)
            }

            events.isEmpty() -> {
                Text(
                    if (selectedSection == "Matches") {
                        "No matches added yet."
                    } else {
                        "No trials added yet."
                    },
                    color = muted
                )
            }

            else -> {

                events.forEach { event ->

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = card
                        )
                    ) {

                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {

                            Text(
                                event["title"].orEmpty(),
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )

                            if (selectedSection == "Matches") {

                                Text(
                                    "Opponent: ${event["opponentOrLevel"]}",
                                    color = muted
                                )

                                Text(
                                    "Venue: ${event["venue"]}",
                                    color = muted
                                )

                                Text(
                                    "Date: ${event["eventDate"]}",
                                    color = blue
                                )

                            } else {

                                Text(
                                    "Level: ${event["opponentOrLevel"]}",
                                    color = muted
                                )

                                Text(
                                    "Venue: ${event["venue"]}",
                                    color = muted
                                )

                                Text(
                                    "Trial Date: ${event["eventDate"]}",
                                    color = blue
                                )

                                Text(
                                    "Registration Deadline: ${event["registrationDeadline"]}",
                                    color = Color.Yellow
                                )
                            }

                            if (event["description"].orEmpty().isNotBlank()) {
                                Text(
                                    event["description"].orEmpty(),
                                    color = muted
                                )
                            }
                            TextButton(
                                onClick = {
                                    editingEventId = event["id"].orEmpty()
                                    selectedPlayerIds = eventPlayerIds[editingEventId]?.toSet()
                                        ?: emptySet()

                                    isEditingEvent = true

                                    eventTitle = event["title"].orEmpty()
                                    opponentOrLevel = event["opponentOrLevel"].orEmpty()
                                    eventVenue = event["venue"].orEmpty()
                                    eventDate = event["eventDate"].orEmpty()
                                    registrationDeadline = event["registrationDeadline"].orEmpty()
                                    eventDescription = event["description"].orEmpty()

                                    showCreateForm = true
                                }
                            ) {
                                Text("Edit", color = blue)
                            }

                            TextButton(
                                onClick = {
                                    selectedEventId = event["id"].orEmpty()
                                    deleteError = ""
                                    showDeleteDialog = true
                                }
                            ) {
                                Text(
                                    "Delete Event",
                                    color = Color.Red
                                )
                            }
                        }
                    }
                }
            }
        }

        // CREATE EVENT FORM

        if (showCreateForm) {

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
                        if (isEditingEvent) "Edit Event" else "Create Event",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = eventTitle,
                        onValueChange = { eventTitle = it },
                        label = { Text("Event name") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = opponentOrLevel,
                        onValueChange = { opponentOrLevel = it },
                        label = {
                            Text(
                                if (selectedSection == "Matches") {
                                    "Opponent / Team"
                                } else {
                                    "Level (District / State / Cluster)"
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = eventVenue,
                        onValueChange = { eventVenue = it },
                        label = { Text("Venue") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        "Select Academy Players",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )

                    Box {
                        OutlinedButton(
                            onClick = {
                                showPlayerDropdown = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (selectedPlayerIds.isEmpty()) {
                                    "Choose players"
                                } else {
                                    "${selectedPlayerIds.size} players selected"
                                }
                            )
                        }

                        DropdownMenu(
                            expanded = showPlayerDropdown,
                            onDismissRequest = {
                                showPlayerDropdown = false
                            }
                        ) {
                            academyPlayers.forEach { player ->
                                val playerId = player["id"].orEmpty()
                                val playerName = player["name"].orEmpty()

                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = playerId in selectedPlayerIds,
                                                onCheckedChange = null
                                            )
                                            Text(playerName)
                                        }
                                    },
                                    onClick = {
                                        selectedPlayerIds =
                                            if (playerId in selectedPlayerIds) {
                                                selectedPlayerIds - playerId
                                            } else {
                                                selectedPlayerIds + playerId
                                            }
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = eventDate,
                        onValueChange = { eventDate = it },
                        label = { Text("Event date (DD/MM/YYYY)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (selectedSection == "Trials") {
                        OutlinedTextField(
                            value = registrationDeadline,
                            onValueChange = { registrationDeadline = it },
                            label = { Text("Registration deadline") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = eventDescription,
                        onValueChange = { eventDescription = it },
                        label = { Text("Additional details") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )

                    if (saveError.isNotBlank()) {
                        Text(
                            saveError,
                            color = Color.Red,
                            fontSize = 13.sp
                        )
                    }

                    Button(

                        onClick = {

                            if (
                                eventTitle.isBlank() ||
                                opponentOrLevel.isBlank() ||
                                eventVenue.isBlank() ||
                                eventDate.isBlank()
                            ) {
                                saveError = "Please fill in all required fields."

                            } else if (
                                selectedSection == "Trials" &&
                                registrationDeadline.isBlank()
                            ) {
                                saveError = "Enter the registration deadline."

                            } else if (currentUid == null) {
                                saveError = "Please sign in again."

                            } else {

                                saveError = ""
                                isSaving = true

                                val eventId = if (isEditingEvent) {
                                    editingEventId
                                } else {
                                    db.collection("academyEvents").document().id
                                }

                                val eventData = hashMapOf<String, Any>(
                                    "title" to eventTitle.trim(),
                                    "opponentOrLevel" to opponentOrLevel.trim(),
                                    "venue" to eventVenue.trim(),
                                    "eventDate" to eventDate.trim(),
                                    "registrationDeadline" to registrationDeadline.trim(),
                                    "description" to eventDescription.trim(),
                                    "playerIds" to selectedPlayerIds.toList(),
                                )

                                val eventRef = db.collection("academyEvents")
                                    .document(eventId)

                                val saveTask = if (isEditingEvent) {
                                    eventRef.update(eventData)
                                } else {
                                    val newEventData = hashMapOf(
                                        "id" to eventId,
                                        "academy" to academyName,
                                        "createdBy" to currentUid,
                                        "type" to if (selectedSection == "Matches") "MATCH" else "TRIAL",
                                        "title" to eventTitle.trim(),
                                        "opponentOrLevel" to opponentOrLevel.trim(),
                                        "venue" to eventVenue.trim(),
                                        "eventDate" to eventDate.trim(),
                                        "registrationDeadline" to registrationDeadline.trim(),
                                        "description" to eventDescription.trim(),
                                        "createdAt" to System.currentTimeMillis(),
                                        "playerIds" to selectedPlayerIds.toList(),
                                    )
                                    eventRef.set(newEventData)
                                }

                                saveTask
                                    .addOnSuccessListener {

                                        isSaving = false
                                        showCreateForm = false

                                        val updatedEvent = mapOf(
                                            "id" to eventId,
                                            "title" to eventTitle.trim(),
                                            "opponentOrLevel" to opponentOrLevel.trim(),
                                            "venue" to eventVenue.trim(),
                                            "eventDate" to eventDate.trim(),
                                            "registrationDeadline" to registrationDeadline.trim(),
                                            "description" to eventDescription.trim()
                                        )

                                        events = if (isEditingEvent) {
                                            events.map {
                                                if (it["id"] == eventId) updatedEvent else it
                                            }
                                        } else {
                                            events + updatedEvent
                                        }
                                        eventPlayerIds = eventPlayerIds + (
                                                eventId to selectedPlayerIds.toList()
                                                )
                                        isEditingEvent = false
                                        editingEventId = ""
                                        eventTitle = ""
                                        opponentOrLevel = ""
                                        eventVenue = ""
                                        eventDate = ""
                                        registrationDeadline = ""
                                        eventDescription = ""
                                        selectedPlayerIds = emptySet()
                                    }
                                    .addOnFailureListener { exception ->

                                        isSaving = false
                                        saveError = exception.message
                                            ?: "Could not save event."
                                    }
                            }
                        }
,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isSaving,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = blue
                        )
                    ) {
                        Text(
                            if (isSaving) "Saving..." else "Save Event"
                        )
                    }

                    TextButton(
                        onClick = {
                            showCreateForm = false
                        }
                    ) {
                        Text("Cancel", color = muted)
                    }
                }
            }
        }
    }

    // DELETE CONFIRMATION DIALOG
    // IMPORTANT: This is outside the main Column and Create Form.

    if (showDeleteDialog) {

        AlertDialog(
            onDismissRequest = {
                showDeleteDialog = false
                selectedEventId = ""
                deleteError = ""
            },

            title = {
                Text("Delete Event?")
            },

            text = {
                Column {
                    Text("Are you sure you want to delete this event?")

                    if (deleteError.isNotBlank()) {
                        Text(
                            deleteError,
                            color = Color.Red
                        )
                    }
                }
            },

            confirmButton = {
                TextButton(
                    onClick = {

                        if (selectedEventId.isNotBlank()) {

                            db.collection("academyEvents")
                                .document(selectedEventId)
                                .delete()
                                .addOnSuccessListener {

                                    events = events.filterNot {
                                        it["id"] == selectedEventId
                                    }

                                    showDeleteDialog = false
                                    selectedEventId = ""
                                    deleteError = ""
                                }
                                .addOnFailureListener { exception ->

                                    deleteError = exception.message
                                        ?: "Could not delete event."
                                }
                        }
                    }
                ) {
                    Text("Delete", color = Color.Red)
                }
            },

            dismissButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        selectedEventId = ""
                        deleteError = ""
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}



