package com.example.sproutly.ui.components

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.sproutly.Session
import com.example.sproutly.network.MemberGardenRemote
import com.example.sproutly.network.RetrofitClient
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePostDialog(
    onDismiss: () -> Unit,
    onPosted: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var caption by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    // dropdown state
    var gardens by remember { mutableStateOf<List<MemberGardenRemote>>(emptyList()) }
    var selectedGarden by remember { mutableStateOf<MemberGardenRemote?>(null) }
    var expanded by remember { mutableStateOf(false) }

    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()

    // picker
    val pickImage = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> selectedImageUri = uri }

    // load member gardens when opening dialog
    LaunchedEffect(Unit) {
        val userId = Session.userId
        if (userId <= 0) {
            error = "Sessão inválida"
            return@LaunchedEffect
        }

        try {
            val res = RetrofitClient.api.getMyMemberGardens(userId = userId)
            if (res.status.equals("success", true)) {
                gardens = res.gardens
                selectedGarden = res.gardens.firstOrNull()
            } else {
                error = res.message ?: "Erro a carregar hortas"
            }
        } catch (e: Exception) {
            error = e.message ?: "Erro a carregar hortas"
        }
    }

    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        title = { Text("Nova publicação") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {

                if (error != null) {
                    Text("Erro: $error", color = MaterialTheme.colorScheme.error)
                }

                // Dropdown hortas membro
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { if (!loading && gardens.isNotEmpty()) expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = selectedGarden?.name ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Publicar na horta") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )

                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        gardens.forEach { g ->
                            DropdownMenuItem(
                                text = { Text(g.name) },
                                onClick = {
                                    selectedGarden = g
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Legenda") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { pickImage.launch("image/*") },
                        enabled = !loading
                    ) {
                        Text(if (selectedImageUri == null) "Escolher foto" else "Trocar foto")
                    }

                    if (selectedImageUri != null) {
                        Text("✅ Foto selecionada", style = MaterialTheme.typography.bodySmall)
                    }
                }

                if (gardens.isEmpty() && error == null) {
                    Text("Não és membro de nenhuma horta ativa.", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !loading && selectedGarden != null && Session.userId > 0,
                onClick = {
                    val userId = Session.userId
                    val gardenId = selectedGarden?.id ?: 0
                    val cap = caption.trim()

                    if (userId <= 0) {
                        toast("Sessão inválida.")
                        return@Button
                    }
                    if (gardenId <= 0) {
                        toast("Seleciona uma horta.")
                        return@Button
                    }

                    scope.launch {
                        loading = true
                        try {
                            val userIdPart = userId.toString().toRequestBody("text/plain".toMediaTypeOrNull())
                            val gardenIdPart = gardenId.toString().toRequestBody("text/plain".toMediaTypeOrNull())
                            val captionPart = cap.toRequestBody("text/plain".toMediaTypeOrNull())

                            val photoPart: MultipartBody.Part? = selectedImageUri?.let { uri ->
                                val file = uriToTempFile(context, uri)
                                val rb = file.asRequestBody("image/*".toMediaTypeOrNull())
                                MultipartBody.Part.createFormData("photo", file.name, rb)
                            }

                            val res = RetrofitClient.api.createPost(
                                userId = userIdPart,
                                gardenId = gardenIdPart,
                                caption = captionPart,
                                photo = photoPart
                            )

                            if (res.status.equals("success", true)) {
                                onPosted()
                            } else {
                                toast(res.message ?: "Erro a criar publicação")
                            }

                        } catch (e: retrofit2.HttpException) {
                            val body = e.response()?.errorBody()?.string()
                            toast(body ?: "Erro HTTP ${e.code()}")
                        } catch (e: Exception) {
                            toast("Erro: ${e.message ?: "desconhecido"}")
                        } finally {
                            loading = false
                        }
                    }
                }
            ) {
                if (loading) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("A publicar…")
                } else {
                    Text("Publicar")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { if (!loading) onDismiss() }, enabled = !loading) {
                Text("Cancelar")
            }
        }
    )
}

private fun uriToTempFile(context: Context, uri: Uri): File {
    val input = context.contentResolver.openInputStream(uri) ?: error("Não consegui abrir a imagem")
    val file = File.createTempFile("upload_", ".jpg", context.cacheDir)
    FileOutputStream(file).use { output ->
        input.use { it.copyTo(output) }
    }
    return file
}
