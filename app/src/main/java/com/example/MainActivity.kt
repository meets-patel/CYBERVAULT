package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.crypto.BiometricAuthHelper
import com.example.ui.CyberVaultApp
import com.example.viewmodel.CyberVaultViewModel
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private val viewModel: CyberVaultViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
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

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    if (state.settings.blockScreenshots) {
                        window.setFlags(
                            WindowManager.LayoutParams.FLAG_SECURE,
                            WindowManager.LayoutParams.FLAG_SECURE
                        )
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
            }
        }

        setContent {
            CyberVaultApp(
                viewModel = viewModel,
                onRequestBiometricPrompt = {
                    BiometricAuthHelper.authenticate(
                        activity = this@MainActivity,
                        onSuccess = { viewModel.unlockAfterBiometricPrompt() },
                        onError = { err -> viewModel.postAuthError(err) }
                    )
                },
                onVerifyBiometricSensitiveAction = { title, subtitle, onVerified, onFallbackRequired ->
                    val caps = BiometricAuthHelper.checkCapabilities(this@MainActivity)
                    if (caps.canAuthenticate) {
                        BiometricAuthHelper.authenticate(
                            activity = this@MainActivity,
                            title = title,
                            subtitle = subtitle,
                            negativeButtonText = "Use Master Password",
                            onSuccess = onVerified,
                            onError = { onFallbackRequired() }
                        )
                    } else {
                        onFallbackRequired()
                    }
                }
            )
        }
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        viewModel.onUserInteraction()
    }
}
