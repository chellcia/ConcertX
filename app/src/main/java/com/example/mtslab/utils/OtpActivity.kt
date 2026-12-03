package com.example.mtslab.utils

import android.content.Intent
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.os.Bundle
import android.os.CountDownTimer
import android.telephony.SmsManager
import android.text.Editable
import android.text.SpannableString
import android.text.Spanned
import android.text.TextWatcher
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.util.Log
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.mtslab.MainActivity
import com.example.mtslab.R
import java.util.Locale

class OtpActivity : AppCompatActivity() {

    private var currentOtpCode: String = ""
    private var otpTime: Long = 0L
    private var resendAttempts: Int = 0
    private var isCooldown: Boolean = false
    private var cooldownEndTime: Long = 0L
    private var expiryTimer: CountDownTimer? = null
    private var resendCooldownTimer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_otp)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val userId = intent.getIntExtra("USER_ID", -1)
        val phoneNumber = intent.getStringExtra("PHONE_NUMBER") ?: ""
        currentOtpCode = savedInstanceState?.getString("KEY_OTP_CODE")
            ?: intent.getStringExtra("OTP_CODE") ?: ""
        otpTime = savedInstanceState?.getLong("KEY_OTP_TIME")
            ?: intent.getLongExtra("OTP_TIME", System.currentTimeMillis())
        resendAttempts = savedInstanceState?.getInt("KEY_RESEND_ATTEMPTS", 0) ?: 0
        cooldownEndTime = savedInstanceState?.getLong("KEY_COOLDOWN_END_TIME", 0L) ?: 0L

        val llOtpDots = findViewById<LinearLayout>(R.id.llOtpDots)
        val etOtpCode = findViewById<EditText>(R.id.etOtpCode)
        val tvOtpTimer = findViewById<TextView>(R.id.tvOtpTimer)
        val btnContinue = findViewById<Button>(R.id.btnContinueOtp)
        val tvResend = findViewById<TextView>(R.id.tvResendCode)
        val dots = listOf<View>(
            findViewById(R.id.otpDot1),
            findViewById(R.id.otpDot2),
            findViewById(R.id.otpDot3),
            findViewById(R.id.otpDot4),
            findViewById(R.id.otpDot5),
            findViewById(R.id.otpDot6)
        )

        styleResendText(tvResend, "Didn't receive the code? Send again", "Send again")
        updateDots(dots, 0)
        startExpiryTimer(tvOtpTimer, otpTime)

        val remainingCooldown = cooldownEndTime - System.currentTimeMillis()
        if (remainingCooldown > 0L) {
            startCooldownTimer(tvResend, remainingCooldown)
        }

        llOtpDots.setOnClickListener {
            etOtpCode.requestFocus()
            val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
            @Suppress("DEPRECATION")
            imm?.showSoftInput(etOtpCode, InputMethodManager.SHOW_IMPLICIT)
        }

        etOtpCode.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                updateDots(dots, s?.length ?: 0)
            }
        })

        btnContinue.setOnClickListener {
            val inputCode = etOtpCode.text.toString().trim()

            if (inputCode.isEmpty()) {
                Toast.makeText(this, "OTP code must be filled", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (System.currentTimeMillis() - otpTime > 3 * 60 * 1000) {
                Toast.makeText(this, "OTP code has expired", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (inputCode == currentOtpCode) {
                SessionManager(this).createLoginSession(userId)

                val intent = Intent(this, MainActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
            } else {
                Toast.makeText(this, "Invalid OTP code", Toast.LENGTH_SHORT).show()
            }
        }

        tvResend.setOnClickListener {
            if (isCooldown) return@setOnClickListener
            if (resendAttempts >= 3) {
                Toast.makeText(this, "Maximum resend attempts reached", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            resendAttempts++
            currentOtpCode = (100000..999999).random().toString()
            otpTime = System.currentTimeMillis()
            etOtpCode.text.clear()

            try {
                val smsManager = getSystemService(SmsManager::class.java)
                smsManager?.sendTextMessage(
                    phoneNumber,
                    null,
                    "Your ConcertX OTP code is: $currentOtpCode",
                    null,
                    null
                )
                Toast.makeText(this, "New OTP code sent via SMS", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(this, "Failed to send SMS OTP", Toast.LENGTH_SHORT).show()
            }

            startExpiryTimer(tvOtpTimer, otpTime)
            cooldownEndTime = System.currentTimeMillis() + 30000L
            startCooldownTimer(tvResend, 30000L)
        }
    }

    private fun updateDots(dots: List<View>, filledCount: Int) {
        val activeColor = Color.parseColor("#F75F06")
        val inactiveColor = Color.parseColor("#D9D9D9")
        dots.forEachIndexed { index, view ->
            val color = if (index < filledCount) activeColor else inactiveColor
            view.background?.mutate()?.setColorFilter(color, PorterDuff.Mode.SRC_IN)
        }
    }

    private fun styleResendText(textView: TextView, fullText: String, boldPart: String) {
        val spannable = SpannableString(fullText)
        val boldTypeface = ResourcesCompat.getFont(this, R.font.poppins_bold)
            ?: ResourcesCompat.getFont(this, R.font.poppins_semibold)
        val start = fullText.indexOf(boldPart)
        if (start != -1) {
            spannable.setSpan(
                StyleSpan(Typeface.BOLD),
                start,
                start + boldPart.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            if (boldTypeface != null) {
                spannable.setSpan(
                    TypefaceSpan(boldTypeface),
                    start,
                    start + boldPart.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }
        textView.text = spannable
    }

    private fun startExpiryTimer(tvTimer: TextView, startTimeMillis: Long) {
        expiryTimer?.cancel()
        val totalDuration = 3 * 60 * 1000L
        val elapsed = System.currentTimeMillis() - startTimeMillis
        val remaining = (totalDuration - elapsed).coerceAtLeast(0L)

        expiryTimer = object : CountDownTimer(remaining, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                val totalSeconds = millisUntilFinished / 1000
                val minutes = totalSeconds / 60
                val seconds = totalSeconds % 60
                tvTimer.text = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
            }

            override fun onFinish() {
                tvTimer.text = "00:00"
            }
        }.start()
    }

    private fun startCooldownTimer(tvResend: TextView, durationMs: Long = 30000L) {
        isCooldown = true
        tvResend.isEnabled = false
        resendCooldownTimer?.cancel()
        resendCooldownTimer = object : CountDownTimer(durationMs, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                val sec = (millisUntilFinished + 999L) / 1000L
                styleResendText(
                    tvResend,
                    "Didn't receive the code? Send again (${sec}s)",
                    "Send again (${sec}s)"
                )
            }

            override fun onFinish() {
                isCooldown = false
                cooldownEndTime = 0L
                tvResend.isEnabled = true
                styleResendText(tvResend, "Didn't receive the code? Send again", "Send again")
            }
        }.start()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("KEY_OTP_CODE", currentOtpCode)
        outState.putLong("KEY_OTP_TIME", otpTime)
        outState.putInt("KEY_RESEND_ATTEMPTS", resendAttempts)
        outState.putLong("KEY_COOLDOWN_END_TIME", cooldownEndTime)
    }

    override fun onDestroy() {
        super.onDestroy()
        expiryTimer?.cancel()
        resendCooldownTimer?.cancel()
    }
}