package com.example.mtslab.network

import android.content.Context
import com.android.volley.Request
import com.android.volley.toolbox.JsonArrayRequest
import com.android.volley.toolbox.Volley
import com.example.mtslab.database.DatabaseHelper
import com.example.mtslab.models.Concert

class ConcertApiService(context: Context) {

    private val requestQueue = Volley.newRequestQueue(context.applicationContext)

    companion object {
        private const val API_URL =
            "https://gist.githubusercontent.com/axelkrnwn/31139c9cfee4aca4acee3a36907a8c7e/raw/f4be1d6783d4331363e92b1bc450bf77259ea07c/concertx.json"
    }

    fun fetchConcerts(
        dbHelper: DatabaseHelper,
        onSuccess: (List<Concert>) -> Unit,
        onError: (String) -> Unit
    ) {
        val request = JsonArrayRequest(
            Request.Method.GET,
            API_URL,
            null,
            { response ->
                try {
                    for (i in 0 until response.length()) {
                        val item = response.getJSONObject(i)

                        val concert = Concert(
                            concertID = item.getInt("concertId"),
                            title = item.getString("title"),
                            artist = item.getString("artist"),
                            venue = item.getString("venue"),
                            city = item.getString("city"),
                            latitude = item.getDouble("latitude"),
                            longitude = item.getDouble("longitude"),
                            date = item.getString("date"),
                            price = item.getInt("price"),
                            image = item.optString("image"),
                            description = item.optString("description"),
                            stock = item.getInt("stock")
                        )

                        dbHelper.insertConcert(concert)
                    }

                    onSuccess(dbHelper.getAllConcerts())

                } catch (e: Exception) {
                    onError(e.message ?: "Gagal memproses data konser")
                }
            },
            { error ->
                onError(error.message ?: "Gagal mengambil data dari API")
            }
        )

        requestQueue.add(request)
    }
}
