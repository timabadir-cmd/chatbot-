package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.AiLegalRepository
import com.example.data.firestore.ZemeniFirestoreRepository
import com.example.data.model.AppLanguage
import com.example.data.preferences.UserPreferencesRepository
import com.example.firebase.configureAppCheck
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.ZemeniWorkspaceScreen
import com.example.ui.theme.ZemeniTheme
import com.example.ui.viewmodel.ZemeniViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        setContent {
            ZemeniTheme {
                ZemeniAppRoot()
            }
        }
    }
}

@Composable
fun ZemeniAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsRepo = remember(context) { UserPreferencesRepository(context.applicationContext) }
    var preAuthLanguage by remember { mutableStateOf(AppLanguage.AMHARIC) }

    LaunchedEffect(prefsRepo) {
        prefsRepo.preferencesFlow.collect { local ->
            preAuthLanguage = local.language
        }
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var allowAutoSignIn by remember { mutableStateOf(true) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(currentUser?.uid) {
        val u = currentUser
        if (u != null) {
            prefsRepo.recordSignedInAccount(u.uid, u.email, u.displayName)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            selectedLanguage = preAuthLanguage,
            allowAutoSignIn = allowAutoSignIn,
            onSelectLanguage = { lang ->
                preAuthLanguage = lang
                scope.launch { prefsRepo.setLanguage(lang) }
            },
            onAuthSuccess = {
                allowAutoSignIn = true
                currentUser = Firebase.auth.currentUser
            },
        )
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: ZemeniViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        ZemeniViewModel(
                            firestoreRepo = ZemeniFirestoreRepository(db),
                            aiRepo = AiLegalRepository(),
                            prefsRepo = UserPreferencesRepository(app.applicationContext),
                            currentUserId = uid,
                            appContext = app.applicationContext,
                        )
                    }
                }
            )
            ZemeniWorkspaceScreen(
                viewModel = viewModel,
                onSignedOut = { allowAutoSignIn = false },
            )
        }
    }
}
