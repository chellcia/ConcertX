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

class MainActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var concertApiService: ConcertApiService
    private lateinit var rvConcerts: RecyclerView
    private lateinit var concertAdapter: ConcertAdapter

    private val concertList = ArrayList<Concert>()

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

        val tabHome = findViewById<View>(R.id.tabHome)
        val tabProfile = findViewById<View>(R.id.tabProfile)

        val tvIconHome = findViewById<TextView>(R.id.tvIconHome)
        val tvLabelHome = findViewById<TextView>(R.id.tvLabelHome)
        val tvIconProfile = findViewById<TextView>(R.id.tvIconProfile)
        val tvLabelProfile = findViewById<TextView>(R.id.tvLabelProfile)

        val activeColor = Color.parseColor("#F45B00")
        val inactiveColor = Color.parseColor("#111111")

        tabHome.setOnClickListener {
            fragmentContainer.visibility = View.GONE
            homeContentContainer.visibility = View.VISIBLE

            tvIconHome.setTextColor(activeColor)
            tvLabelHome.setTextColor(activeColor)
            tvIconProfile.setTextColor(inactiveColor)
            tvLabelProfile.setTextColor(inactiveColor)
        }

        tabProfile.setOnClickListener {
            homeContentContainer.visibility = View.GONE
            fragmentContainer.visibility = View.VISIBLE

            tvIconHome.setTextColor(inactiveColor)
            tvLabelHome.setTextColor(inactiveColor)
            tvIconProfile.setTextColor(activeColor)
            tvLabelProfile.setTextColor(activeColor)

            supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, ProfileFragment())
                .commit()
        }
    }

    private fun loadConcertsFromDatabase() {
        concertList.clear()
        concertList.addAll(dbHelper.getAllConcerts())
        concertAdapter.notifyDataSetChanged()
    }

    private fun syncConcerts() {
        concertApiService.fetchConcerts(
            dbHelper = dbHelper,
            onSuccess = { concerts ->
                concertList.clear()
                concertList.addAll(concerts)
                concertAdapter.notifyDataSetChanged()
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

    override fun onDestroy() {
        super.onDestroy()
        dbHelper.close()
    }
}