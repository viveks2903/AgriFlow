package com.vivek.agriflow.ui.screens.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PhoneInputScreen(
    onOtpSent: () -> Unit,
    viewModel: AuthViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(state.otpSent) {
        if (state.otpSent) onOtpSent()
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("AgriFlow", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Text("Farm Management Made Simple", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(48.dp))

        OutlinedTextField(
            value = state.phone,
            onValueChange = { if (it.length <= 10) viewModel.onAction(AuthAction.UpdatePhone(it.filter { c -> c.isDigit() })) },
            label = { Text("Phone Number") },
            prefix = { Text("+91 ") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            isError = state.error != null,
        )

        if (state.error != null) {
            Text(
                state.error!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = { viewModel.onAction(AuthAction.SendOtp) },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            enabled = state.phone.length == 10 && !state.isLoading,
        ) {
            if (state.isLoading) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
            else Text("Send OTP")
        }
    }
}
