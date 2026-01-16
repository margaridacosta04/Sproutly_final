// app/src/main/java/com/example/sproutly/ui/components/RankingScreen.kt
package com.example.sproutly.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.sproutly.network.RankingRowRemote
import com.example.sproutly.network.RetrofitClient
import com.example.sproutly.network.UserRemote
import kotlinx.coroutines.launch

@Composable
fun RankingScreen(currentUser: UserRemote?) {
    val scope = rememberCoroutineScope()

    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var rows by remember { mutableStateOf<List<RankingRowRemote>>(emptyList()) }

    fun load() {
        scope.launch {
            loading = true
            error = null
            try {
                val res = RetrofitClient.api.getRanking()
                if (res.status.equals("success", true)) {
                    rows = res.ranking
                } else {
                    error = res.message ?: "Erro a carregar ranking."
                }
            } catch (e: Exception) {
                error = e.message ?: "Erro a carregar ranking."
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) { load() }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Ranking", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))

        if (currentUser != null) {
            Text(
                text = "Utilizador: ${currentUser.name}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
        }

        when {
            loading -> {
                CircularProgressIndicator()
            }

            error != null -> {
                Text(error!!, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(8.dp))
                Button(onClick = { load() }) { Text("Tentar novamente") }
            }

            rows.isEmpty() -> {
                Text(
                    "Ainda não há ranking para mostrar.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            else -> {
                LazyColumn {
                    itemsIndexed(rows) { index, r ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = "#${index + 1}",
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(52.dp),
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = r.name,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = r.email,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }

                                Text(
                                    text = "❤️ ${r.likeScore}",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
