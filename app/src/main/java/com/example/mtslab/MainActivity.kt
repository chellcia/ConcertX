package com.example.mtslab

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mtslab.adapter.ConcertAdapter
import com.example.mtslab.database.DatabaseHelper
import com.example.mtslab.models.Concert
import com.example.mtslab.network.ConcertApiService
import com.example.mtslab.utils.TransactionActivity
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var concertApiService: ConcertApiService
    private lateinit var rvConcerts: RecyclerView
    private lateinit var concertAdapter: ConcertAdapter

    private val allConcerts = ArrayList<Concert>()
    private val concertList = ArrayList<Concert>()
    private var selectedCity: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        dbHelper = DatabaseHelper(this)
        concertApiService = ConcertApiService(this)

        rvConcerts = findViewById(R.id.rvConcerts)
        rvConcerts.layoutManager = LinearLayoutManager(this)

        concertAdapter = ConcertAdapter(concertList) { concert ->
            val intent = Intent(this, ConcertDetailActivity::class.java)
            intent.putExtra("concert_id", concert.concertID)
            startActivity(intent)
        }

        rvConcerts.adapter = concertAdapter

        loadConcertsFromDatabase()
        syncConcerts()

        val homeContentContainer = findViewById<View>(R.id.homeContentContainer)
        val fragmentContainer = findViewById<View>(R.id.fragmentContainer)

        val bottomNavigation = findViewById<BottomNavigationView>(R.id.bottomNavigation)

        val chipAll = findViewById<TextView>(R.id.chipAll)
        val chipJakarta = findViewById<TextView>(R.id.chipJakarta)
        val chipSurabaya = findViewById<TextView>(R.id.chipSurabaya)
        val chipYogyakarta = findViewById<TextView>(R.id.chipYogyakarta)
        val chips = listOf(chipAll, chipJakarta, chipSurabaya, chipYogyakarta)

        fun selectCity(city: String?, activeChip: TextView) {
            selectedCity = city
            for (chip in chips) {
                if (chip == activeChip) {
                    chip.setBackgroundResource(R.drawable.bg_chip_selected)
                    chip.setTextColor(Color.parseColor("#FFFFFF"))
                } else {
                    chip.setBackgroundResource(R.drawable.bg_chip)
                    chip.setTextColor(Color.parseColor("#111111"))
                }
            }
            applyCityFilter()
        }

        chipAll.setOnClickListener { selectCity(null, chipAll) }
        chipJakarta.setOnClickListener { selectCity("Jakarta", chipJakarta) }
        chipSurabaya.setOnClickListener { selectCity("Surabaya", chipSurabaya) }
        chipYogyakarta.setOnClickListener { selectCity("Yogyakarta", chipYogyakarta) }

        findViewById<View>(R.id.btnSearch).setOnClickListener {
            startActivity(Intent(this, SearchActivity::class.java))
        }

        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    fragmentContainer.visibility = View.GONE
                    homeContentContainer.visibility = View.VISIBLE
                    true
                }
                R.id.nav_transaction -> {
                    startActivity(Intent(this, TransactionActivity::class.java))
                    false
                }
                R.id.nav_profile -> {
                    homeContentContainer.visibility = View.GONE
                    fragmentContainer.visibility = View.VISIBLE
                    supportFragmentManager.beginTransaction()
                        .replace(R.id.fragmentContainer, ProfileFragment())
                        .commit()
                    true
                }
                else -> false
            }
        }
    }

    private fun loadConcertsFromDatabase() {
        allConcerts.clear()
        allConcerts.addAll(dbHelper.getAllConcerts())
        applyCityFilter()
    }

    private fun syncConcerts() {
        concertApiService.fetchConcerts(
            dbHelper = dbHelper,
            onSuccess = { concerts ->
                allConcerts.clear()
                allConcerts.addAll(concerts)
                applyCityFilter()
                Log.d("ConcertAPI", "Jumlah konser: ${concerts.size}")
            },
            onError = { error ->
                Log.e("ConcertAPI", error)
                Toast.makeText(
                    this,
                    "Gagal mengambil data: $error",
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }

    private fun normalizeCity(city: String): String {
        return when (val normalized = city.trim().lowercase()) {
            "jogjakarta", "jogja", "yogyakarta" -> "yogyakarta"
            else -> normalized
        }
    }

    private fun applyCityFilter() {
        concertList.clear()
        val cityFilter = selectedCity
        if (cityFilter == null) {
            concertList.addAll(allConcerts)
        } else {
            val targetCity = normalizeCity(cityFilter)
            for (concert in allConcerts) {
                if (normalizeCity(concert.city) == targetCity) {
                    concertList.add(concert)
                }
            }
        }
        concertAdapter.notifyDataSetChanged()
    }

    override fun onDestroy() {
        super.onDestroy()
        dbHelper.close()
    }
}