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
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.example.sproutly.Session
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
fun EditProfileDialog(
    initialBio: String,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var bio by remember { mutableStateOf(TextFieldValue(initialBio)) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var loading by remember { mutableStateOf(false) }

    val pickImage = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> selectedImageUri = uri }

    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()

    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        title = { Text("Editar perfil") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {

                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Descrição") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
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
            }
        },
        confirmButton = {
            Button(
                enabled = !loading,
                onClick = {
                    val userId = Session.userId
                    if (userId <= 0) {
                        toast("Sessão inválida. Faz login.")
                        return@Button
                    }

                    scope.launch {
                        loading = true
                        try {
                            val userIdPart = userId.toString()
                                .toRequestBody("text/plain".toMediaTypeOrNull())
                            val bioPart = bio.text.trim()
                                .toRequestBody("text/plain".toMediaTypeOrNull())

                            val photoPart: MultipartBody.Part? = selectedImageUri?.let { uri ->
                                val file = uriToTempFile(context, uri)
                                val rb = file.asRequestBody("image/*".toMediaTypeOrNull())
                                MultipartBody.Part.createFormData("photo", file.name, rb)
                            }

                            val res = RetrofitClient.api.updateProfile(
                                userId = userIdPart,
                                bio = bioPart,
                                photo = photoPart
                            )

                            if (res.status.equals("success", true)) {
                                toast("Perfil atualizado ✅")
                                onSaved()
                            } else {
                                toast(res.message ?: "Erro ao atualizar perfil")
                            }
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
                    Text("A guardar…")
                } else {
                    Text("Guardar")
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
    val file = File.createTempFile("avatar_", ".jpg", context.cacheDir)
    FileOutputStream(file).use { output ->
        input.use { it.copyTo(output) }
    }
    return file
}
