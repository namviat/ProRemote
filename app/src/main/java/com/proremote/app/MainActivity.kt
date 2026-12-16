package com.proremote.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import com.proremote.app.ui.ProRemoteRoot
import com.proremote.app.ui.RemoteViewModel
import com.proremote.app.ui.theme.ProRemoteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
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
