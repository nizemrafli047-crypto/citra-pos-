package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AuthHelper
import com.example.data.PosRepository
import com.example.data.ViewPrefsStore
import com.example.ui.MainPosApp
import com.example.ui.PosViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.CitraAbadiTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CitraAbadiTheme {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
                var authLoading by remember { mutableStateOf(false) }
                var authError by remember { mutableStateOf<String?>(null) }

                DisposableEffect(Unit) {
                    val listener = FirebaseAuth.AuthStateListener { auth ->
                        currentUser = auth.currentUser
                    }
                    Firebase.auth.addAuthStateListener(listener)
                    onDispose { Firebase.auth.removeAuthStateListener(listener) }
                }

                LaunchedEffect(Unit) {
                    if (currentUser == null) {
                        authLoading = true
                        AuthHelper.attemptAutoSignIn(context)
                        authLoading = false
                    }
                }

                val user = currentUser
                if (user == null) {
                    AuthScreen(
                        isLoading = authLoading,
                        errorMessage = authError,
                        onGoogleSignIn = {
                            scope.launch {
                                authLoading = true
                                authError = null
                                AuthHelper.onGoogleSignInClicked(context)
                                    .onFailure { authError = it.message }
                                authLoading = false
                            }
                        }
                    )
                } else {
                    key(user.uid) {
                        val vm: PosViewModel = viewModel(
                            key = user.uid,
                            factory = viewModelFactory {
                                initializer {
                                    val db = PosRepository.createFirestore(context.applicationContext)
                                    val repo = PosRepository(db, user.uid)
                                    val prefs = ViewPrefsStore(context.applicationContext)
                                    PosViewModel(
                                        repository = repo,
                                        prefsStore = prefs,
                                        appContext = context.applicationContext,
                                        userId = user.uid,
                                        googleEmail = user.email.orEmpty(),
                                        googleDisplayName = user.displayName.orEmpty()
                                    )
                                }
                            }
                        )
                        MainPosApp(
                            viewModel = vm,
                            onSignOutGoogle = {
                                scope.launch {
                                    AuthHelper.signOut(context)
                                    currentUser = null
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
