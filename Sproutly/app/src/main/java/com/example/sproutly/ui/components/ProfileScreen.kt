package com.example.sproutly.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.sproutly.Session
import com.example.sproutly.network.FeedPostRemote
import com.example.sproutly.network.RetrofitClient
import com.example.sproutly.network.UserRemote
import com.example.sproutly.ui.theme.ForestBackground
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    currentUser: UserRemote,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showCreatePost by remember { mutableStateOf(false) }

    // ✅ NOVO
    var showEditProfile by remember { mutableStateOf(false) }

    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    var profile by remember { mutableStateOf<UserRemote?>(null) }
    var posts by remember { mutableStateOf<List<FeedPostRemote>>(emptyList()) }

    fun loadAll() {
        scope.launch {
            loading = true
            error = null
            try {
                val pRes = RetrofitClient.api.getProfile(userId = currentUser.id)
                if (pRes.status.equals("success", true)) profile = pRes.user

                val postsRes = RetrofitClient.api.getMyPosts(userId = currentUser.id)
                if (postsRes.status.equals("success", true)) posts = postsRes.posts
                else error = postsRes.message ?: "Erro a carregar publicações"

            } catch (e: Exception) {
                error = e.message ?: "Erro desconhecido"
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(currentUser.id) { loadAll() }

    val u = profile ?: currentUser
    val avatarUrl = u.profileImageUrl?.takeIf { it.isNotBlank() }?.let { "http://10.0.2.2/sproutly/$it" }
    val postsCount = posts.size

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreatePost = true }) { Text("+") }
        }
    ) { padding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(ForestBackground)
                .padding(padding),
            contentPadding = PaddingValues(bottom = 90.dp)
        ) {
            item {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = u.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        Session.clear()
                        onLogout()
                    }) { Text("Logout") }
                }

                // Avatar + stats
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Card(
                        modifier = Modifier.size(84.dp),
                        shape = CircleShape
                    ) {
                        if (avatarUrl != null) {
                            AsyncImage(
                                model = avatarUrl,
                                contentDescription = "Foto de perfil",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = u.name.take(1).uppercase(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(18.dp))

                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StatItem(value = postsCount.toString(), label = "Publicações")
                        StatItem(value = "—", label = "Seguidores")
                        StatItem(value = "—", label = "A seguir")
                    }
                }

                // Bio + actions
                Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(u.name, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(u.bio?.takeIf { it.isNotBlank() } ?: "Sem descrição")

                    Spacer(Modifier.height(10.dp))

                    // ✅ AQUI: Atualizar + Editar perfil
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { loadAll() }) { Text("Atualizar") }
                        OutlinedButton(onClick = { showEditProfile = true }) { Text("Editar perfil") }
                    }
                }

                Divider()
            }

            item {
                when {
                    loading -> Box(
                        Modifier.fillMaxWidth().padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) { CircularProgressIndicator() }

                    error != null -> Text("Erro: $error", modifier = Modifier.padding(16.dp))

                    posts.isEmpty() -> Text("Ainda não publicaste nada.", modifier = Modifier.padding(16.dp))
                }
            }

            if (!loading && error == null && posts.isNotEmpty()) {
                items(posts, key = { it.id }) { p ->
                    PostFeedItem(
                        post = p,
                        avatarUrl = avatarUrl,
                        onClick = {
                            Toast.makeText(context, "Post #${p.id}", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }

    if (showCreatePost) {
        CreatePostDialog(
            onDismiss = { showCreatePost = false },
            onPosted = {
                showCreatePost = false
                Toast.makeText(context, "Publicado ✅", Toast.LENGTH_SHORT).show()
                loadAll()
            }
        )
    }

    // ✅ NOVO: diálogo editar perfil
    if (showEditProfile) {
        EditProfileDialog(
            initialBio = u.bio ?: "",
            onDismiss = { showEditProfile = false },
            onSaved = {
                showEditProfile = false
                loadAll()
            }
        )
    }
}

@Composable
private fun StatItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun PostFeedItem(
    post: FeedPostRemote,
    avatarUrl: String?,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Card(
                modifier = Modifier.size(34.dp),
                shape = CircleShape
            ) {
                if (avatarUrl != null) {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = "Avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(post.userName.take(1).uppercase(), fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.width(10.dp))

            Column(Modifier.weight(1f)) {
                Text(post.userName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(post.gardenName, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        val img = post.imageUrl?.takeIf { it.isNotBlank() }
        if (img != null) {
            AsyncImage(
                model = "http://10.0.2.2/sproutly/$img",
                contentDescription = "Post",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(0.dp))
            )
        }

        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            if (!post.caption.isNullOrBlank()) {
                Text(
                    text = "${post.userName} ${post.caption!!}",
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
            }
            Text(post.createdAt, style = MaterialTheme.typography.bodySmall)
        }

        Divider()
    }
}
