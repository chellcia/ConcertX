package com.example.mtslab

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.mtslab.database.DatabaseHelper
import com.example.mtslab.utils.SessionManager
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import android.widget.FrameLayout

class ConcertDetailActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var dbHelper: DatabaseHelper

    private lateinit var etQuantity: EditText
    private lateinit var txtTotal: TextView
    private lateinit var txtStock: TextView
    private lateinit var btnBuy: Button

    private var concertId = -1
    private var currentStock = 0
    private var ticketPrice = 0
    private var quantity = 1
    private var venueLatitude = 0.0
    private var venueLongitude = 0.0
    private var venueName = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_concert_detail)

        dbHelper = DatabaseHelper(this)

        etQuantity = findViewById(R.id.etQuantity)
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

        venueLatitude = concert.latitude
        venueLongitude = concert.longitude
        venueName = concert.venue

        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.mapFragment) as? SupportMapFragment
        mapFragment?.getMapAsync(this)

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

        btnBuy.isEnabled = false
        btnBuy.alpha = 0.5f
        txtTotal.text = formatRupiah(0)

        etQuantity.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val qty = s?.toString()?.trim()?.toIntOrNull()
                val isValid = qty != null && qty > 0 && qty <= currentStock
                btnBuy.isEnabled = isValid
                btnBuy.alpha = if (isValid) 1f else 0.5f
                txtTotal.text = if (qty != null && qty > 0) formatRupiah(ticketPrice * qty) else formatRupiah(0)
            }
        })

        btnBuy.setOnClickListener {
            buyTickets()
        }
    }

    private fun buyTickets() {
        val rawInput = etQuantity.text.toString().trim()
        if (rawInput.isEmpty()) {
            Toast.makeText(this, "Quantity cannot be empty", Toast.LENGTH_SHORT).show()
            return
        }

        val qty = rawInput.toIntOrNull()
        if (qty == null || qty <= 0) {
            Toast.makeText(this, "Invalid ticket quantity", Toast.LENGTH_SHORT).show()
            return
        }

        if (qty > currentStock) {
            Toast.makeText(this, "Insufficient ticket stock", Toast.LENGTH_SHORT).show()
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
            quantity = qty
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

    override fun onMapReady(googleMap: GoogleMap) {
        val venueLocation = LatLng(venueLatitude, venueLongitude)
        googleMap.addMarker(
            MarkerOptions()
                .position(venueLocation)
                .title(venueName)
        )
        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(venueLocation, 15f))
    }

    override fun onDestroy() {
        super.onDestroy()
        dbHelper.close()
    }
}
