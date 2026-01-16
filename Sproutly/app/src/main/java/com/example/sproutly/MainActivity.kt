package com.example.sproutly

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import com.example.sproutly.network.UserRemote
import com.example.sproutly.ui.SproutlyApp
import com.example.sproutly.ui.theme.SproutlyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            SproutlyTheme {

                // ✅ estado do user (null = ainda não logado)
                var user by remember { mutableStateOf<UserRemote?>(null) }

                // ✅ se já houver Session preenchida, cria UserRemote dela
                LaunchedEffect(Unit) {
                    if (user == null && Session.isLoggedIn()) {
                        user = UserRemote(
                            id = Session.userId,
                            name = Session.userName,
                            email = Session.userEmail,
                            role = Session.userRole
                        )
                    }
                }

                // ✅ Agora deixamos o SproutlyApp gerir login/register/home
                // Passamos o user (pode ser null)
                SproutlyApp(currentUser = user)
            }
        }
    }
}
