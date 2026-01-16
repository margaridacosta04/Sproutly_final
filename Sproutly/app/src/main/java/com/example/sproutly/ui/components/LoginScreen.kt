package com.example.sproutly.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.sproutly.Session
import com.example.sproutly.network.LoginRequest
import com.example.sproutly.network.RetrofitClient
import com.example.sproutly.network.UserRemote
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    onLoginSuccess: (UserRemote) -> Unit,
    onGoRegister: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()

    Scaffold(
        topBar = { TopAppBar(title = { Text("Login") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxWidth()
        ) {
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = {
                    scope.launch {
                        loading = true
                        try {
                            val resp = RetrofitClient.api.login(
                                LoginRequest(email.trim(), password.trim())
                            )

                            val u = resp.user
                            if (resp.status.equals("success", true) && u != null && u.id > 0) {
                                // ✅ Session consistente
                                Session.userId = u.id
                                Session.userName = u.name
                                Session.userEmail = u.email
                                Session.userRole = u.role

                                toast("Bem-vindo, ${u.name}")
                                onLoginSuccess(u)
                            } else {
                                toast(resp.message ?: "Dados inválidos")
                            }
                        } catch (e: Exception) {
                            toast("Erro: ${e.message ?: "desconhecido"}")
                        } finally {
                            loading = false
                        }
                    }
                },
                enabled = !loading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (loading) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("A entrar…")
                } else {
                    Text("Entrar")
                }
            }

            Spacer(Modifier.height(10.dp))

            TextButton(
                onClick = onGoRegister,
                enabled = !loading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Criar conta")
            }
        }
    }
}
