package com.example.mtslab.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mtslab.R
import com.example.mtslab.models.Concert
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

class ConcertAdapter(
    private val concertList: List<Concert>,
    private val onItemClick: (Concert) -> Unit
) : RecyclerView.Adapter<ConcertAdapter.ConcertViewHolder>() {

    class ConcertViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val imgConcert: ImageView = itemView.findViewById(R.id.imgConcert)
        val txtTitle: TextView = itemView.findViewById(R.id.txtTitle)
        val txtVenue: TextView = itemView.findViewById(R.id.txtVenue)
        val txtDate: TextView = itemView.findViewById(R.id.txtDate)
        val txtPrice: TextView = itemView.findViewById(R.id.txtPrice)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ConcertViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_concert, parent, false)

        return ConcertViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: ConcertViewHolder,
        position: Int
    ) {
        val concert = concertList[position]

        holder.txtTitle.text = concert.title
        holder.txtVenue.text = "${concert.venue}, ${concert.city}"
        holder.txtDate.text = formatDate(concert.date)

        val formatter = NumberFormat.getNumberInstance(Locale.US)
        holder.txtPrice.text = "Rp ${formatter.format(concert.price)}"

        val imageName = concert.image?.lowercase()?.trim()

        val imageResource = holder.itemView.context.resources
            .getIdentifier(
                imageName,
                "drawable",
                holder.itemView.context.packageName
            )

        if (imageResource != 0) {
            holder.imgConcert.setImageResource(imageResource)
        } else {
            holder.imgConcert.setImageResource(R.mipmap.ic_launcher)
        }

        holder.itemView.setOnClickListener {
            onItemClick(concert)
        }
    }

    private fun formatDate(date: String): String {
        return try {
            val input = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val output = SimpleDateFormat("d MMMM yyyy", Locale.US)
            output.format(input.parse(date)!!)
        } catch (e: Exception) {
            date
        }
    }

    override fun getItemCount(): Int = concertList.size
}
