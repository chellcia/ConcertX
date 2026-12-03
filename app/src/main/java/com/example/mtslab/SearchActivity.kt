package com.example.mtslab

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mtslab.adapter.ConcertAdapter
import com.example.mtslab.database.DatabaseHelper
import com.example.mtslab.models.Concert

class SearchActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var concertAdapter: ConcertAdapter
    private lateinit var rvSearchResults: RecyclerView
    private lateinit var tvEmptySearch: TextView
    private lateinit var etSearch: EditText

    private val allConcerts = ArrayList<Concert>()
    private val filteredConcerts = ArrayList<Concert>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search)

        dbHelper = DatabaseHelper(this)
        rvSearchResults = findViewById(R.id.rvSearchResults)
        tvEmptySearch = findViewById(R.id.tvEmptySearch)
        etSearch = findViewById(R.id.etSearch)

        findViewById<ImageButton>(R.id.btnBackSearch).setOnClickListener {
            finish()
        }

        allConcerts.addAll(dbHelper.getAllConcerts())
        filteredConcerts.addAll(allConcerts)

        concertAdapter = ConcertAdapter(filteredConcerts) { concert ->
            val intent = Intent(this, ConcertDetailActivity::class.java)
            intent.putExtra("concert_id", concert.concertID)
            startActivity(intent)
        }

        rvSearchResults.layoutManager = LinearLayoutManager(this)
        rvSearchResults.adapter = concertAdapter
        updateEmptyState()

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                filterConcerts(s?.toString() ?: "")
            }
        })
    }

    private fun filterConcerts(rawQuery: String) {
        val query = rawQuery.trim()
        filteredConcerts.clear()

        if (query.isEmpty()) {
            filteredConcerts.addAll(allConcerts)
        } else {
            for (concert in allConcerts) {
                if (concert.title.contains(query, ignoreCase = true) ||
                    concert.artist.contains(query, ignoreCase = true) ||
                    concert.city.contains(query, ignoreCase = true)
                ) {
                    filteredConcerts.add(concert)
                }
            }
        }

        concertAdapter.notifyDataSetChanged()
        updateEmptyState()
    }

    private fun updateEmptyState() {
        if (filteredConcerts.isEmpty()) {
            tvEmptySearch.visibility = View.VISIBLE
            rvSearchResults.visibility = View.GONE
        } else {
            tvEmptySearch.visibility = View.GONE
            rvSearchResults.visibility = View.VISIBLE
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        dbHelper.close()
    }
}
