package com.example.mtslab.utils

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.mtslab.R

class DartActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_dart)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val boldTypeface = ResourcesCompat.getFont(this, R.font.poppins_bold)
            ?: ResourcesCompat.getFont(this, R.font.poppins_semibold)

        val tvTitle = findViewById<TextView>(R.id.tvWelcomeTitle)
        val titleText = "Welcome to\nConcertX"
        val spannableTitle = SpannableString(titleText)
        val xIndex = titleText.lastIndexOf('X')
        if (xIndex != -1) {
            spannableTitle.setSpan(
                ForegroundColorSpan(Color.parseColor("#F75F06")),
                xIndex,
                xIndex + 1,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        tvTitle.text = spannableTitle

        val tvSignIn = findViewById<TextView>(R.id.tvAlreadyHaveAccount)
        val signInText = "Already have an account? Sign in"
        val spannableSignIn = SpannableString(signInText)
        val signInStart = signInText.indexOf("Sign in")
        if (signInStart != -1) {
            spannableSignIn.setSpan(
                StyleSpan(Typeface.BOLD),
                signInStart,
                signInText.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            if (boldTypeface != null) {
                spannableSignIn.setSpan(
                    TypefaceSpan(boldTypeface),
                    signInStart,
                    signInText.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }
        tvSignIn.text = spannableSignIn

        val btnGetStarted = findViewById<Button>(R.id.btnGetStarted)

        btnGetStarted.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        tvSignIn.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
        }
    }
}