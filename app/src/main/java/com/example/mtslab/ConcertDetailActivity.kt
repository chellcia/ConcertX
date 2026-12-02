package com.example.mtslab

import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.mtslab.database.DatabaseHelper
import com.example.mtslab.utils.SessionManager
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import android.widget.FrameLayout

class ConcertDetailActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper

    private lateinit var txtQuantity: TextView
    private lateinit var txtTotal: TextView
    private lateinit var txtStock: TextView
    private lateinit var btnBuy: Button

    private var concertId = -1
    private var currentStock = 0
    private var ticketPrice = 0
    private var quantity = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_concert_detail)

        dbHelper = DatabaseHelper(this)

        txtQuantity = findViewById(R.id.txtQuantity)
        txtTotal = findViewById(R.id.txtTotal)
        txtStock = findViewById(R.id.txtDetailStock)
        btnBuy = findViewById(R.id.btnBuy)

        concertId = intent.getIntExtra("concert_id", -1)

        val concert = dbHelper.getConcertById(concertId)

        if (concert == null) {
            Toast.makeText(this, "Concert not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        currentStock = concert.stock
        ticketPrice = concert.price


        findViewById<TextView>(R.id.txtDetailTitle).text = concert.title
        findViewById<TextView>(R.id.txtDetailVenue).text = "${concert.venue}, ${concert.city}"
        findViewById<TextView>(R.id.txtDetailDate).text = formatDate(concert.date)

        val price = formatRupiah(ticketPrice)
        val priceText = "$price/ticket"
        val spannable = android.text.SpannableString(priceText)

        spannable.setSpan(
            android.text.style.ForegroundColorSpan(
                android.graphics.Color.parseColor("#F45B00")
            ),
            0,
            price.length,
            android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        spannable.setSpan(
            android.text.style.StyleSpan(android.graphics.Typeface.BOLD),
            0,
            price.length,
            android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        spannable.setSpan(
            android.text.style.ForegroundColorSpan(
                android.graphics.Color.BLACK
            ),
            price.length,
            priceText.length,
            android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        findViewById<TextView>(R.id.txtDetailPrice).text = spannable


        findViewById<TextView>(R.id.txtDetailDescription).text =
            concert.description ?: "No description available."

        txtStock.text = "Available Stock: $currentStock"

        val imageResource = resources.getIdentifier(
            concert.image?.lowercase(),
            "drawable",
            packageName
        )

        val poster = findViewById<ImageView>(R.id.imgDetailConcert)

        if (imageResource != 0) {
            poster.setImageResource(imageResource)
        }

        poster.post {
            val drawable = poster.drawable ?: return@post

            val viewWidth = poster.width.toFloat()
            val viewHeight = poster.height.toFloat()

            val scale = maxOf(
                viewWidth / drawable.intrinsicWidth,
                viewHeight / drawable.intrinsicHeight
            )

            val dx = (viewWidth - drawable.intrinsicWidth * scale) / 2f

            val matrix = android.graphics.Matrix()
            matrix.setScale(scale, scale)
            matrix.postTranslate(dx, 0f)

            poster.scaleType = ImageView.ScaleType.MATRIX
            poster.imageMatrix = matrix
        }

        val btnBack = findViewById<FrameLayout>(R.id.btnBack)

        btnBack.setOnClickListener {
            finish()
        }

        findViewById<Button>(R.id.btnMinus).setOnClickListener {
            if (quantity > 1) {
                quantity--
                updateQuantity()
            }
        }

        findViewById<Button>(R.id.btnPlus).setOnClickListener {
            if (quantity < currentStock) {
                quantity++
                updateQuantity()
            }
        }

        btnBuy.setOnClickListener {
            buyTickets()
        }

        updateQuantity()
    }

    private fun updateQuantity() {
        txtQuantity.text = quantity.toString()
        txtTotal.text = formatRupiah(ticketPrice * quantity)

        btnBuy.isEnabled = currentStock > 0
        btnBuy.alpha = if (currentStock > 0) 1f else 0.5f
    }

    private fun buyTickets() {
        if (quantity <= 0 || quantity > currentStock) {
            Toast.makeText(this, "Invalid ticket quantity", Toast.LENGTH_SHORT).show()
            return
        }

        val sessionManager = SessionManager(this)
        val userId = sessionManager.getUserID()

        if (userId <= 0) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show()
            return
        }

        val success = dbHelper.purchaseTicket(
            userId = userId,
            concertId = concertId,
            quantity = quantity
        )

        if (success) {
            Toast.makeText(this, "Purchase successful!", Toast.LENGTH_LONG).show()
            finish()
        } else {
            Toast.makeText(
                this,
                "Purchase failed. Please check ticket stock.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun formatRupiah(amount: Int): String {
        val localeID = Locale("in", "ID")
        return "Rp ${NumberFormat.getNumberInstance(localeID).format(amount)}"
    }

    private fun formatDate(date: String): String {
        return try {
            val localeID = Locale("in", "ID")
            val input = SimpleDateFormat("yyyy-MM-dd", localeID)
            val output = SimpleDateFormat("d MMMM yyyy", localeID)
            output.format(input.parse(date)!!)
        } catch (e: Exception) {
            date
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        dbHelper.close()
    }
}
