package com.example.sproutly.ui.components

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.sproutly.Session
import com.example.sproutly.network.*
import kotlinx.coroutines.launch

private enum class RejectTarget { GARDEN, JOIN }

@Composable
fun NotificationsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var loading by remember { mutableStateOf(false) }
    var busyAction by remember { mutableStateOf(false) }
    var notifications by remember { mutableStateOf<List<NotificationRemote>>(emptyList()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var showRejectDialog by remember { mutableStateOf(false) }
    var rejectReason by remember { mutableStateOf("") }
    var rejectGardenId by remember { mutableStateOf(0) }
    var rejectJoinGardenId by remember { mutableStateOf(0) } // join usa gardenId também
    var rejectTarget by remember { mutableStateOf(RejectTarget.GARDEN) }

    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()

    fun loadNotifications() {
        val uid = Session.userId
        if (uid <= 0) {
            notifications = emptyList()
            errorMsg = "Sessão inválida (userId=0). Faz login novamente."
            return
        }

        scope.launch {
            loading = true
            errorMsg = null
            try {
                val res = RetrofitClient.api.getNotifications(uid)
                if (res.status.equals("success", true)) {
                    notifications = res.notifications
                } else {
                    notifications = emptyList()
                    errorMsg = res.message ?: "Sem notificações."
                }
            } catch (e: Exception) {
                notifications = emptyList()
                errorMsg = e.message ?: "Erro ao carregar notificações."
            } finally {
                loading = false
            }
        }
    }

    fun approveGarden(gardenId: Int) {
        if (busyAction) return
        if (gardenId <= 0) { toast("Notificação sem gardenId."); return }

        scope.launch {
            busyAction = true
            try {
                val res = RetrofitClient.api.adminReviewGarden(
                    GardenReviewBody(
                        gardenId = gardenId,
                        action = "APPROVE",
                        reviewerUserId = Session.userId,
                        reason = null
                    )
                )
                toast(res.message ?: "Horta aprovada")
                loadNotifications()
            } catch (e: Exception) {
                toast("Erro: ${e.message ?: "desconhecido"}")
            } finally {
                busyAction = false
            }
        }
    }

    fun approveJoin(gardenId: Int) {
        if (busyAction) return
        if (gardenId <= 0) { toast("Notificação sem gardenId."); return }

        scope.launch {
            busyAction = true
            try {
                val res = RetrofitClient.api.respondJoinRequest(
                    JoinReviewBody(
                        gardenId = gardenId,
                        action = "APPROVE",
                        reviewerUserId = Session.userId,
                        reason = null
                    )
                )
                toast(res.message ?: "Pedido aceite")
                loadNotifications()
            } catch (e: Exception) {
                toast("Erro: ${e.message ?: "desconhecido"}")
            } finally {
                busyAction = false
            }
        }
    }

    fun openRejectGarden(gardenId: Int) {
        rejectTarget = RejectTarget.GARDEN
        rejectGardenId = gardenId
        rejectReason = ""
        showRejectDialog = true
    }

    fun openRejectJoin(gardenId: Int) {
        rejectTarget = RejectTarget.JOIN
        rejectJoinGardenId = gardenId
        rejectReason = ""
        showRejectDialog = true
    }

    fun rejectConfirm() {
        if (busyAction) return
        val reason = rejectReason.trim()
        if (reason.isBlank()) { toast("Escreve o motivo da recusa."); return }

        scope.launch {
            busyAction = true
            try {
                val res = when (rejectTarget) {
                    RejectTarget.GARDEN -> RetrofitClient.api.adminReviewGarden(
                        GardenReviewBody(
                            gardenId = rejectGardenId,
                            action = "REJECT",
                            reviewerUserId = Session.userId,
                            reason = reason
                        )
                    )

                    RejectTarget.JOIN -> RetrofitClient.api.respondJoinRequest(
                        JoinReviewBody(
                            gardenId = rejectJoinGardenId,
                            action = "REJECT",
                            reviewerUserId = Session.userId,
                            reason = reason
                        )
                    )
                }

                toast(res.message ?: "Atualizado")
                showRejectDialog = false
                loadNotifications()

            } catch (e: Exception) {
                toast("Erro: ${e.message ?: "desconhecido"}")
            } finally {
                busyAction = false
            }
        }
    }

    LaunchedEffect(Unit) { loadNotifications() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Atualizações", style = MaterialTheme.typography.titleLarge)
            IconButton(onClick = { loadNotifications() }, enabled = !loading) {
                Icon(Icons.Default.Refresh, contentDescription = "Atualizar")
            }
        }

        Spacer(Modifier.height(8.dp))

        if (loading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
        }

        if (errorMsg != null && notifications.isEmpty() && !loading) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("Não foi possível carregar.", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(errorMsg ?: "", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = { loadNotifications() }) { Text("Tentar novamente") }
                }
            }
            return@Column
        }

        if (notifications.isEmpty() && !loading) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("Não tens notificações.", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text("As atualizações vão aparecer aqui.")
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = { loadNotifications() }) { Text("Recarregar") }
                }
            }
            return@Column
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 90.dp)
        ) {
            items(notifications, key = { it.id }) { n ->
                val type = n.type.trim().uppercase() // INFO | ACTION

                // decide ação pela “referência”
                val canGarden = (type == "ACTION" && n.gardenId > 0 && n.joinRequestId == 0)
                val canJoin = (type == "ACTION" && n.joinRequestId > 0)

                NotificationCard(
                    notification = n,
                    busy = busyAction,
                    canGarden = canGarden,
                    canJoin = canJoin,
                    onApproveGarden = { approveGarden(n.gardenId) },
                    onRejectGarden = { openRejectGarden(n.gardenId) },
                    onApproveJoin = { approveJoin(n.gardenId) },
                    onRejectJoin = { openRejectJoin(n.gardenId) }
                )
            }
        }
    }

    if (showRejectDialog) {
        AlertDialog(
            onDismissRequest = { if (!busyAction) showRejectDialog = false },
            title = { Text("Recusar") },
            text = {
                Column {
                    Text("Escreve o motivo da recusa:")
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = rejectReason,
                        onValueChange = { rejectReason = it },
                        label = { Text("Motivo") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = { rejectConfirm() }, enabled = !busyAction) { Text("Rejeitar") }
            },
            dismissButton = {
                TextButton(onClick = { showRejectDialog = false }, enabled = !busyAction) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun NotificationCard(
    notification: NotificationRemote,
    busy: Boolean,
    canGarden: Boolean,
    canJoin: Boolean,
    onApproveGarden: () -> Unit,
    onRejectGarden: () -> Unit,
    onApproveJoin: () -> Unit,
    onRejectJoin: () -> Unit
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !busy) {
                if (!canGarden && !canJoin) {
                    Toast.makeText(
                        context,
                        "Sem ação. type='${notification.type}', gardenId=${notification.gardenId}, joinRequestId=${notification.joinRequestId}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
    ) {
        Column(Modifier.padding(12.dp)) {

            val title = notification.title?.takeIf { it.isNotBlank() } ?: "Notificação"
            val msg = notification.message?.takeIf { it.isNotBlank() } ?: "Tens uma nova notificação."

            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(msg, style = MaterialTheme.typography.bodyMedium)

            if (canGarden || canJoin) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { if (canJoin) onApproveJoin() else onApproveGarden() },
                        enabled = !busy
                    ) { Text("Aceitar") }

                    OutlinedButton(
                        onClick = { if (canJoin) onRejectJoin() else onRejectGarden() },
                        enabled = !busy
                    ) { Text("Rejeitar") }
                }
            }
        }
    }
}
