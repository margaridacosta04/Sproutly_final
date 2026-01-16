package com.example.sproutly.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.sproutly.network.RegisterRequest
import com.example.sproutly.network.RetrofitClient
import kotlinx.coroutines.launch

@Composable
fun RegisterScreen(
    onRegistered: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Criar conta", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Nome") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = pass,
            onValueChange = { pass = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = {
                val n = name.trim()
                val e = email.trim()
                val p = pass.trim()

                if (n.isBlank() || e.isBlank() || p.isBlank()) {
                    Toast.makeText(context, "Preenche tudo", Toast.LENGTH_SHORT).show()
                    return@Button
                }

                scope.launch {
                    loading = true
                    try {
                        val res = RetrofitClient.api.register(RegisterRequest(n, e, p))
                        Toast.makeText(context, res.message ?: res.status, Toast.LENGTH_SHORT).show()
                        if (res.status.equals("success", true)) {
                            onRegistered()
                        }
                    } catch (ex: Exception) {
                        Toast.makeText(context, "Erro: ${ex.message}", Toast.LENGTH_SHORT).show()
                    } finally {
                        loading = false
                    }
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (loading) "A criar..." else "Criar conta")
        }

        Spacer(Modifier.height(8.dp))

        TextButton(onClick = onBack, enabled = !loading) {
            Text("Voltar")
        }
    }
}
