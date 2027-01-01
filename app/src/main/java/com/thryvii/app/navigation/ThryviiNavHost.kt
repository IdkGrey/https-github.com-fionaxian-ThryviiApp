package com.thryvii.app.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.thryvii.app.data.model.Profile
import com.thryvii.app.ui.screens.AvatarScreen
import com.thryvii.app.ui.screens.EmailScreen
import com.thryvii.app.ui.screens.MainScreen
import com.thryvii.app.ui.screens.MakeGardenScreen
import com.thryvii.app.ui.screens.PasswordScreen
import com.thryvii.app.ui.screens.StarterScreen
import com.thryvii.app.ui.screens.SignInScreen
import com.thryvii.app.ui.screens.WelcomeScreen
import com.thryvii.app.ui.theme.BackgroundGreen
import com.thryvii.app.ui.viewmodel.SessionViewModel
import com.thryvii.app.ui.viewmodel.rememberViewModelFactory

object Routes {
    const val WELCOME = "welcome"
    const val EMAIL = "email"
    const val PASSWORD = "password"
    const val SIGN_IN = "sign_in"
    const val MAKE_GARDEN = "make_garden"
    const val STARTER = "starter"
    const val AVATAR = "avatar"
    const val MAIN = "main"
}

/** Signed-in players go to their garden, or back to setup if they never finished it. */
private fun routeAfterSignIn(profile: Profile): String =
    if (profile.onboardingComplete) Routes.MAIN else Routes.MAKE_GARDEN

@Composable
fun ThryviiNavHost() {
    // Shared by the whole graph, because it holds the email between the two sign-up screens.
    val sessionViewModel: SessionViewModel = viewModel(factory = rememberViewModelFactory())
    val session by sessionViewModel.session.collectAsState()
    val authUi by sessionViewModel.authUi.collectAsState()

    // Wait for saved data so returning players don't see the Welcome screen first.
    if (!session.loaded) {
        Box(modifier = Modifier.fillMaxSize().background(BackgroundGreen))
        return
    }

    // Chosen once. Later profile changes must not restart navigation.
    val startDestination = remember {
        session.profile?.let(::routeAfterSignIn) ?: Routes.WELCOME
    }
    val navController = rememberNavController()

    // Clears the back stack so Back can't return to the sign-up or login form.
    val enterApp: (Profile) -> Unit = { profile ->
        navController.navigate(routeAfterSignIn(profile)) {
            popUpTo(navController.graph.id) { inclusive = true }
        }
    }

    NavHost(navController = navController, startDestination = startDestination) {

        composable(Routes.WELCOME) {
            WelcomeScreen(
                // "CREATE ACCOUNT" -> Email page
                onCreateAccountClick = { navController.navigate(Routes.EMAIL) },
                // "LOGIN" -> Sign In page
                onLoginClick = { navController.navigate(Routes.SIGN_IN) }
            )
        }

        composable(Routes.EMAIL) {
            LaunchedEffect(Unit) { sessionViewModel.clearAuthError() }
            EmailScreen(
                error = authUi.error,
                // "CONTINUE" -> Password page, if the email looks valid
                onContinueClick = { email ->
                    if (sessionViewModel.onEmailEntered(email)) {
                        navController.navigate(Routes.PASSWORD)
                    }
                }
            )
        }

        composable(Routes.PASSWORD) {
            LaunchedEffect(Unit) { sessionViewModel.clearAuthError() }
            PasswordScreen(
                isLoading = authUi.isLoading,
                error = authUi.error,
                // "SIGN UP" -> creates the account and signs in -> Make Garden page
                onSignUpClick = { password, confirmPassword ->
                    sessionViewModel.signUp(password, confirmPassword, onSuccess = enterApp)
                }
            )
        }

        composable(Routes.SIGN_IN) {
            LaunchedEffect(Unit) { sessionViewModel.clearAuthError() }
            SignInScreen(
                isLoading = authUi.isLoading,
                error = authUi.error,
                message = authUi.message,
                onForgotPasswordClick = { email -> sessionViewModel.resetPassword(email) },
                // "LOG IN" -> Main page, or Make Garden if setup was never finished
                onLoginClick = { email, password ->
                    sessionViewModel.signIn(email, password, onSuccess = enterApp)
                }
            )
        }

        composable(Routes.MAKE_GARDEN) {
            MakeGardenScreen(
                // "START MY GARDEN!" -> Starter page
                onStartGardenClick = { gardenName, username, trackLocation ->
                    sessionViewModel.saveGarden(gardenName, username, trackLocation)
                    navController.navigate(Routes.STARTER)
                }
            )
        }

        composable(Routes.STARTER) {
            StarterScreen(
                // checkmark -> Avatar page
                onCheckmarkClick = { seed ->
                    sessionViewModel.saveStarterSeed(seed)
                    navController.navigate(Routes.AVATAR)
                }
            )
        }

        // Fade between Avatar and Main.
        composable(
            route = Routes.AVATAR,
            enterTransition = { fadeIn(animationSpec = tween(350)) },
            exitTransition = { fadeOut(animationSpec = tween(350)) },
            popEnterTransition = { fadeIn(animationSpec = tween(350)) },
            popExitTransition = { fadeOut(animationSpec = tween(350)) }
        ) {
            AvatarScreen(
                initialHairstyleIndex = session.profile?.hairstyleIndex ?: 2,
                initialColorIndex = session.profile?.colorIndex ?: 1,
                // checkmark -> save avatar (this also finishes onboarding) -> Main page
                onCheckmarkClick = { hairstyleIndex, colorIndex ->
                    sessionViewModel.saveAvatar(hairstyleIndex, colorIndex)
                    navController.navigate(Routes.MAIN)
                }
            )
        }

        composable(
            route = Routes.MAIN,
            enterTransition = { fadeIn(animationSpec = tween(350)) },
            exitTransition = { fadeOut(animationSpec = tween(350)) },
            popEnterTransition = { fadeIn(animationSpec = tween(350)) },
            popExitTransition = { fadeOut(animationSpec = tween(350)) }
        ) {
            val returnToWelcome = {
                navController.navigate(Routes.WELCOME) {
                    popUpTo(navController.graph.id) { inclusive = true }
                }
            }
            // Edit Garden is a mode inside MainScreen, not a route.
            MainScreen(
                profile = session.profile,
                // Settings panel's "Avatar" row -> Avatar page
                onAvatarClick = { navController.navigate(Routes.AVATAR) },
                // Settings panel's "Log out" row -> back to Welcome, clearing the back stack
                onLogoutClick = {
                    sessionViewModel.signOut()
                    returnToWelcome()
                },
                isDeletingAccount = authUi.isLoading,
                deleteAccountError = authUi.error,
                onDeleteAccountOpen = { sessionViewModel.clearAuthError() },
                onDeleteAccount = { password ->
                    sessionViewModel.deleteAccount(password, onSuccess = returnToWelcome)
                }
            )
        }
    }
}
