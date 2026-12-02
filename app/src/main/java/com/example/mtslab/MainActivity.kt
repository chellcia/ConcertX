package com.example.mtslab

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mtslab.adapter.ConcertAdapter
import com.example.mtslab.database.DatabaseHelper
import com.example.mtslab.models.Concert
import com.example.mtslab.network.ConcertApiService
import android.content.Intent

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

        // Tampilkan data yang sudah tersimpan di SQLite
        loadConcertsFromDatabase()

        // Ambil data dari API
        syncConcerts()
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
