package com.duxtami.rapleify

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duxtami.rapleify.ui.RapleifyApp
import com.duxtami.rapleify.ui.theme.RapleifyTheme
import com.duxtami.rapleify.viewmodel.RapleifyViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: RapleifyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) {
                viewModel.onPhoneStatePermissionResult()
            }

            RapleifyTheme(
                themeMode = state.prefs.themeMode,
                iconStyle = state.prefs.iconStyle,
                appFont = state.prefs.appFont,
                customTypeface = state.customTypeface
            ) {
                RapleifyApp(
                    state = state,
                    viewModel = viewModel,
                    onRequestPhonePermission = {
                        permissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                    }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onStart()
    }

    override fun onStop() {
        viewModel.onStop()
        super.onStop()
    }
}
