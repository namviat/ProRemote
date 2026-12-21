package com.proremote.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.proremote.app.ui.ProRemoteRoot
import com.proremote.app.ui.RemoteViewModel
import com.proremote.app.ui.theme.ProRemoteTheme

class MainActivity : ComponentActivity() {

    private val remoteViewModel: RemoteViewModel by viewModels {
        RemoteViewModel.Factory((application as ProRemoteApplication).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        // Hold the single native splash strictly until DataStore delivers its
        // first snapshot. No timer, no minimum hold and no second Compose
        // launch screen: the splash exits natively straight into the matte UI.
        splashScreen.setKeepOnScreenCondition { !remoteViewModel.isReady.value }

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
        setContent {
            ProRemoteTheme {
                ProRemoteRoot(viewModel = remoteViewModel)
            }
        }
    }
}
