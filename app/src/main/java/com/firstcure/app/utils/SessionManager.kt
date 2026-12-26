package com.firstcure.app.utils

import android.content.Context
import android.content.SharedPreferences
import com.google.firebase.auth.FirebaseAuth

class SessionManager(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("firstcure_prefs", Context.MODE_PRIVATE)

    fun isLoggedIn(): Boolean = FirebaseAuth.getInstance().currentUser != null

    fun getUserEmail(): String? = FirebaseAuth.getInstance().currentUser?.email

    fun logout() {
        FirebaseAuth.getInstance().signOut()
        prefs.edit().clear().apply()
    }
}
