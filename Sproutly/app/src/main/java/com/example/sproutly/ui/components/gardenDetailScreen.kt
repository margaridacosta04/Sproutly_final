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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.sproutly.network.*
import com.example.sproutly.utils.FileUtils
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException

@OptIn(ExperimentalMaterial3Api::class)
@Composable

fun GardenDetailRoute(
    navController: NavController,
    gardenId: Int,
    currentUser: UserRemote
)
 {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()

    // ---------- state ----------
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var detail by remember { mutableStateOf<GardenDetailResponse?>(null) }

    var postsLoading by remember { mutableStateOf(false) }
    var postsError by remember { mutableStateOf<String?>(null) }
    var posts by remember { mutableStateOf<List<FeedPostRemote>>(emptyList()) }

    // edit dialog
    var showEditDialog by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf("") }
    var editLocation by remember { mutableStateOf("") }
    var editDescription by remember { mutableStateOf("") }
    var editMotivation by remember { mutableStateOf("") }
    var pickedImageUri by remember { mutableStateOf<Uri?>(null) }
    var savingGarden by remember { mutableStateOf(false) }

    // remove member dialog
    var showRemoveDialog by remember { mutableStateOf(false) }
    var removeTarget by remember { mutableStateOf<MemberRemote?>(null) }
    var removeReason by remember { mutableStateOf("") }
    var removingMember by remember { mutableStateOf(false) }

    fun fullUrl(path: String?): String? {
        if (path.isNullOrBlank()) return null
        return if (path.startsWith("http")) path else "http://10.0.2.2/sproutly/$path"
    }

    fun loadDetail() {
        scope.launch {
            loading = true
            error = null
            try {
                detail = RetrofitClient.api.getGardenDetail(
                    gardenId = gardenId,
                    viewerUserId = currentUser.id
                )
            } catch (e: Exception) {
                error = e.message ?: "Erro a carregar detalhes."
            } finally {
                loading = false
            }
        }
    }

    fun loadPosts() {
        scope.launch {
            postsLoading = true
            postsError = null
            try {
                val res = RetrofitClient.api.getGardenPosts(
                    gardenId = gardenId,
                    viewerUserId = currentUser.id
                )
                if (res.status.equals("success", true)) posts = res.posts
                else postsError = res.message ?: "Erro a carregar publicações."
            } catch (e: Exception) {
                postsError = e.message ?: "Erro a carregar publicações."
            } finally {
                postsLoading = false
            }
        }
    }

    LaunchedEffect(gardenId) {
        loadDetail()
        loadPosts()
    }

    val g = detail?.garden
    val members = detail?.members ?: emptyList()
    val isMember = detail?.isMember ?: false
    val isManager = (g?.managerUserId ?: -1) == currentUser.id

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> pickedImageUri = uri }

    fun openEditDialog() {
        val garden = detail?.garden ?: return
        editName = garden.name
        editLocation = garden.location.orEmpty()
        editDescription = garden.description.orEmpty()
        editMotivation = garden.motivation.orEmpty()
        pickedImageUri = null
        showEditDialog = true
    }

    fun submitEditGarden() {
        val garden = detail?.garden ?: return
        scope.launch {
            savingGarden = true
            try {
                val text = "text/plain".toMediaTypeOrNull()

                val res = RetrofitClient.api.updateGarden(
                    gardenId = garden.id.toString().toRequestBody(text),
                    managerUserId = currentUser.id.toString().toRequestBody(text),
                    name = editName.trim().toRequestBody(text),
                    location = editLocation.trim().toRequestBody(text),
                    description = editDescription.trim().toRequestBody(text),
                    motivation = editMotivation.trim().toRequestBody(text),
                    photo = pickedImageUri?.let { FileUtils.getMultipartFromUri(context, it, "photo") }
                )

                if (res.status.equals("success", true)) {
                    toast("Horta atualizada")
                    showEditDialog = false
                    loadDetail()
                } else {
                    toast(res.message ?: "Falha ao atualizar")
                }
            } catch (e: HttpException) {
                toast("HTTP ${e.code()}: ${e.response()?.errorBody()?.string() ?: "sem body"}")
            } catch (e: Exception) {
                toast("Erro: ${e.message ?: "desconhecido"}")
            } finally {
                savingGarden = false
            }
        }
    }

    fun submitRemoveMember() {
        val target = removeTarget ?: return
        scope.launch {
            removingMember = true
            try {
                val res = RetrofitClient.api.removeMember(
                    RemoveMemberBody(
                        gardenId = gardenId,
                        managerUserId = currentUser.id,
                        memberUserId = target.userId,
                        reason = removeReason.trim().ifBlank { null }
                    )
                )
                if (res.status.equals("success", true)) {
                    toast(res.message ?: "Membro removido")
                    showRemoveDialog = false
                    removeTarget = null
                    removeReason = ""
                    loadDetail()
                } else {
                    toast(res.message ?: "Falha ao remover")
                }
            } catch (e: HttpException) {
                toast("HTTP ${e.code()}: ${e.response()?.errorBody()?.string() ?: "sem body"}")
            } catch (e: Exception) {
                toast("Erro: ${e.message ?: "desconhecido"}")
            } finally {
                removingMember = false
            }
        }
    }

    // ================= UI =================
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalhes da Horta") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                }
            )
        }
    ) { padding ->

        when {
            loading -> Box(
                Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            error != null -> Column(Modifier.padding(padding).padding(16.dp)) {
                Text("Erro: $error", color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(12.dp))
                Button(onClick = { loadDetail(); loadPosts() }) { Text("Tentar novamente") }
            }

            g == null -> Box(
                Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) { Text("Sem dados da horta.") }

            else -> Column(
                Modifier.padding(padding).verticalScroll(rememberScrollState())
            ) {
                // imagem
                fullUrl(g.photoUrl)?.let { img ->
                    AsyncImage(
                        model = img,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(220.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                }

                // info
                Card(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            g.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (!g.location.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(g.location!!, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        if (!g.description.isNullOrBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(g.description!!)
                        }

                        if (!g.motivation.isNullOrBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text("Motivação: ${g.motivation}")
                        }

                        Spacer(Modifier.height(14.dp))

                        if (!isMember) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        try {
                                            val res = RetrofitClient.api.requestJoin(
                                                JoinRequestBody(gardenId = gardenId, userId = currentUser.id)
                                            )
                                            toast(res.message ?: "Pedido enviado")
                                            if (res.status.equals("success", true)) loadDetail()
                                        } catch (e: HttpException) {
                                            toast("HTTP ${e.code()}: ${e.response()?.errorBody()?.string() ?: "sem body"}")
                                        } catch (e: Exception) {
                                            toast("Erro: ${e.message ?: "desconhecido"}")
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Pedir para entrar") }
                        } else {
                            AssistChip(
                                onClick = { },
                                enabled = false,
                                label = { Text("Já és membro desta horta") }
                            )
                        }

                        if (isManager) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { openEditDialog() },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Editar horta") }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // membros
                Text(
                    "Membros",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(8.dp))

                if (members.isEmpty()) {
                    Text(
                        "Sem membros para mostrar.",
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    members.forEach { m ->
                        Card(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(m.name, fontWeight = FontWeight.Bold)
                                    Text(m.email, style = MaterialTheme.typography.bodySmall)
                                }

                                if (isManager && m.userId != currentUser.id) {
                                    TextButton(onClick = {
                                        removeTarget = m
                                        removeReason = ""
                                        showRemoveDialog = true
                                    }) { Text("Remover") }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // posts
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Publicações", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = { loadPosts() }) { Text("Atualizar") }
                }

                Spacer(Modifier.height(8.dp))

                when {
                    postsLoading -> Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }

                    postsError != null -> Column(Modifier.padding(horizontal = 16.dp)) {
                        Text(postsError!!, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = { loadPosts() }) { Text("Tentar novamente") }
                    }

                    posts.isEmpty() -> Text(
                        "Ainda não há publicações nesta horta.",
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    else -> posts.forEach { p ->
                        Card(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                var liked by remember(p.id) { mutableStateOf(p.likedByMe) }
                                var likeCount by remember(p.id) { mutableStateOf(p.likeCount) }

                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        p.userName,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    TextButton(onClick = {
                                        scope.launch {
                                            try {
                                                val res = RetrofitClient.api.toggleLike(
                                                    ToggleLikeBody(postId = p.id, userId = currentUser.id)
                                                )
                                                if (res.status.equals("success", true)) {
                                                    liked = res.liked
                                                    likeCount = res.likeCount
                                                } else toast(res.message ?: "Erro ao votar")
                                            } catch (e: HttpException) {
                                                toast("HTTP ${e.code()}: ${e.response()?.errorBody()?.string() ?: "sem body"}")
                                            } catch (e: Exception) {
                                                toast("Erro: ${e.message ?: "desconhecido"}")
                                            }
                                        }
                                    }) {
                                        Text(if (liked) "❤️ $likeCount" else "🤍 $likeCount")
                                    }
                                }

                                p.caption?.takeIf { it.isNotBlank() }?.let {
                                    Spacer(Modifier.height(6.dp))
                                    Text(it)
                                }

                                fullUrl(p.imageUrl)?.let { img ->
                                    Spacer(Modifier.height(10.dp))
                                    AsyncImage(
                                        model = img,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth().height(220.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // ============ Dialog Edit ============
    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { if (!savingGarden) showEditDialog = false },
            title = { Text("Editar horta") },
            text = {
                Column {
                    OutlinedTextField(editName, { editName = it }, label = { Text("Nome") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(editLocation, { editLocation = it }, label = { Text("Localização") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(editDescription, { editDescription = it }, label = { Text("Descrição") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(editMotivation, { editMotivation = it }, label = { Text("Motivação") }, modifier = Modifier.fillMaxWidth())

                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { pickImageLauncher.launch("image/*") }, enabled = !savingGarden) {
                            Text("Escolher foto")
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            pickedImageUri?.lastPathSegment ?: "Sem alteração",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (savingGarden) {
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { submitEditGarden() },
                    enabled = !savingGarden && editName.trim().isNotBlank()
                ) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { if (!savingGarden) showEditDialog = false }, enabled = !savingGarden) {
                    Text("Cancelar")
                }
            }
        )
    }

    // ============ Dialog Remove Member ============
    if (showRemoveDialog && removeTarget != null) {
        AlertDialog(
            onDismissRequest = { if (!removingMember) showRemoveDialog = false },
            title = { Text("Remover membro") },
            text = {
                Column {
                    Text("Queres remover ${removeTarget?.name}?")
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = removeReason,
                        onValueChange = { removeReason = it },
                        label = { Text("Motivo (opcional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (removingMember) {
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                Button(onClick = { submitRemoveMember() }, enabled = !removingMember) { Text("Remover") }
            },
            dismissButton = {
                TextButton(onClick = { if (!removingMember) showRemoveDialog = false }, enabled = !removingMember) { Text("Cancelar") }
            }
        )
    }
}
