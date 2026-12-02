package com.example.mtslab

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.example.mtslab.database.DatabaseHelper
import com.example.mtslab.utils.LoginActivity
import com.example.mtslab.utils.SessionManager

class ProfileFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val ctx = requireContext()
        val dbHelper = DatabaseHelper(ctx)
        val sessionManager = SessionManager(ctx)

        val tvGreetingName = view.findViewById<TextView>(R.id.tvProfileGreetingName)
        val tvUsername = view.findViewById<TextView>(R.id.tvProfileUsername)
        val tvEmail = view.findViewById<TextView>(R.id.tvProfileEmail)
        val tvPhone = view.findViewById<TextView>(R.id.tvProfilePhone)
        val btnLogout = view.findViewById<Button>(R.id.btnLogout)

        val loggedInUserId = sessionManager.getUserID()
        val user = if (loggedInUserId != -1) dbHelper.getUserById(loggedInUserId) else null

        if (user != null) {
            tvGreetingName.text = user.username
            tvUsername.text = user.username
            tvEmail.text = user.email
            tvPhone.text = user.phoneNumber
        }

        btnLogout.setOnClickListener {
            AlertDialog.Builder(ctx)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Yes") { _, _ ->
                    sessionManager.logout()
                    val intent = Intent(ctx, LoginActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    startActivity(intent)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }
}