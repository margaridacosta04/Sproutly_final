package com.example.sproutly

object Session {
    var userId: Int = 0
    var userName: String = ""
    var userEmail: String = ""
    var userRole: String = ""

    fun isLoggedIn(): Boolean = userId > 0

    fun clear() {
        userId = 0
        userName = ""
        userEmail = ""
        userRole = ""
    }
}
