package com.example.sproutly.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.sproutly.network.RetrofitClient
import com.example.sproutly.network.UserRemote
import com.example.sproutly.utils.FileUtils
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateGardenScreen(
    currentUser: UserRemote,
    navController: NavController
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()

    var name by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var motivation by remember { mutableStateOf("") }

    var pickedImageUri by remember { mutableStateOf<Uri?>(null) }
    var submitting by remember { mutableStateOf(false) }

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> pickedImageUri = uri }

    fun submit() {
        scope.launch {
            submitting = true
            try {
                val text = "text/plain".toMediaTypeOrNull()

                val photoPart = pickedImageUri?.let { uri ->
                    FileUtils.getMultipartFromUri(context, uri, "photo")
                }

                val res = RetrofitClient.api.createGarden(
                    name = name.trim().toRequestBody(text),
                    location = location.trim().toRequestBody(text),
                    description = description.trim().toRequestBody(text),
                    motivation = motivation.trim().toRequestBody(text),
                    managerUserId = currentUser.id.toString().toRequestBody(text),
                    photo = photoPart
                )

                if (res.status.equals("success", true)) {
                    toast(res.message ?: "Horta criada (pendente de aprovação)")
                    navController.popBackStack() // volta para Home
                } else {
                    toast(res.message ?: "Falha ao criar horta")
                }
            } catch (e: HttpException) {
                toast("HTTP ${e.code()}: ${e.response()?.errorBody()?.string() ?: "sem body"}")
            } catch (e: Exception) {
                toast("Erro: ${e.message ?: "desconhecido"}")
            } finally {
                submitting = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Criar Horta") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                }
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nome") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Localização") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Descrição") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = motivation,
                onValueChange = { motivation = it },
                label = { Text("Motivação") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )

            Spacer(Modifier.height(14.dp))

            Row {
                OutlinedButton(
                    onClick = { pickImageLauncher.launch("image/*") },
                    enabled = !submitting
                ) { Text("Escolher foto") }

                Spacer(Modifier.width(12.dp))

                Text(
                    text = pickedImageUri?.lastPathSegment ?: "Sem foto",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }

            Spacer(Modifier.height(18.dp))

            Button(
                onClick = { submit() },
                enabled = !submitting && name.trim().isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (submitting) "A criar..." else "Criar horta")
            }

            if (submitting) {
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        }
    }
}
