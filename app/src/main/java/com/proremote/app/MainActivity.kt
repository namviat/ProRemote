package com.proremote.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.proremote.app.ui.ProRemoteRoot
import com.proremote.app.ui.RemoteViewModel
import com.proremote.app.ui.theme.ProRemoteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Hand the system splash over to the theme immediately. The Compose
        // launch surface takes over on the first frame and leaves on isReady.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        val container = (application as ProRemoteApplication).container
        setContent {
            val factory = remember(container) { RemoteViewModel.Factory(container) }
            val remoteViewModel: RemoteViewModel = viewModel(factory = factory)
            ProRemoteTheme {
                ProRemoteRoot(viewModel = remoteViewModel)
            }
        }
    }
}
