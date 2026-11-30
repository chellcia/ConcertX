package com.example.mtslab.utils

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Bundle
import android.telephony.SmsManager
import android.text.SpannableString
import android.text.Spanned
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.mtslab.R
import com.example.mtslab.database.DatabaseHelper

class LoginActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private var isPasswordVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        dbHelper = DatabaseHelper(this)

        val etUsername = findViewById<EditText>(R.id.etUsername)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val ivTogglePassword = findViewById<ImageView>(R.id.ivToggleLoginPassword)
        val btnSignIn = findViewById<Button>(R.id.btnSignIn)
        val tvToRegister = findViewById<TextView>(R.id.tvToRegister)

        etPassword.transformationMethod = PasswordTransformationMethod.getInstance()
        ivTogglePassword.setImageResource(R.drawable.ic_eye_off)

        ivTogglePassword.setOnClickListener {
            isPasswordVisible = !isPasswordVisible
            if (isPasswordVisible) {
                etPassword.transformationMethod = HideReturnsTransformationMethod.getInstance()
                ivTogglePassword.setImageResource(R.drawable.ic_eye_on)
            } else {
                etPassword.transformationMethod = PasswordTransformationMethod.getInstance()
                ivTogglePassword.setImageResource(R.drawable.ic_eye_off)
            }
            etPassword.setSelection(etPassword.text.length)
        }

        val registerText = "Don't have an account? Register"
        val spannableRegister = SpannableString(registerText)
        val boldTypeface = ResourcesCompat.getFont(this, R.font.poppins_bold)
            ?: ResourcesCompat.getFont(this, R.font.poppins_semibold)
        val registerStart = registerText.indexOf("Register")
        if (registerStart != -1) {
            spannableRegister.setSpan(
                StyleSpan(Typeface.BOLD),
                registerStart,
                registerText.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            if (boldTypeface != null) {
                spannableRegister.setSpan(
                    TypefaceSpan(boldTypeface),
                    registerStart,
                    registerText.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }
        tvToRegister.text = spannableRegister

        btnSignIn.setOnClickListener {
            val username = etUsername.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (username.isEmpty()) {
                Toast.makeText(this, "Username must be filled", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (password.isEmpty()) {
                Toast.makeText(this, "Password must be filled", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val user = dbHelper.getUserByCredentials(username, password)
            if (user != null) {
                val otpCode = (100000..999999).random().toString()
                val otpTime = System.currentTimeMillis()

                sendSmsOtpSafe(user.phoneNumber, otpCode)
                Log.d("CONCERTX_OTP", "OTP untuk ${user.username}: $otpCode")

                val intent = Intent(this, OtpActivity::class.java).apply {
                    putExtra("USER_ID", user.userID)
                    putExtra("PHONE_NUMBER", user.phoneNumber)
                    putExtra("OTP_CODE", otpCode)
                    putExtra("OTP_TIME", otpTime)
                }
                startActivity(intent)
            } else {
                Toast.makeText(this, "Invalid username or password", Toast.LENGTH_SHORT).show()
            }
        }

        tvToRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun sendSmsOtpSafe(phone: String, code: String) {
        try {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
                == PackageManager.PERMISSION_GRANTED
            ) {
                val smsManager = getSystemService(SmsManager::class.java)
                smsManager?.sendTextMessage(phone, null, "Your ConcertX OTP code is: $code", null, null)
            } else {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.SEND_SMS), 101)
            }
        } catch (_: Exception) {
            // Aman diabaikan di emulator tanpa dukungan SMS
        }
    }
}