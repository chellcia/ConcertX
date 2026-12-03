package com.example.mtslab.utils

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.example.mtslab.R
import com.example.mtslab.models.Concert
import com.example.mtslab.models.Transaction

class TransactionAdapter(
    private var transactions: List<Pair<Transaction, Concert>>,
    private val onUpdate: (Transaction, Int) -> Unit,
    private val onDelete: (Transaction) -> Unit
) : RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder>() {

    private val editingTransactionIds = mutableSetOf<Int>()

    class TransactionViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val ivConcertPoster: ImageView =
            itemView.findViewById(R.id.ivConcertPoster)

        val tvConcertTitle: TextView =
            itemView.findViewById(R.id.tvConcertTitle)

        val tvConcertVenue: TextView =
            itemView.findViewById(R.id.tvConcertVenue)

        val tvConcertDate: TextView =
            itemView.findViewById(R.id.tvConcertDate)

        val tvTransactionQuantity: TextView =
            itemView.findViewById(R.id.tvTransactionQuantity)

        val etQuantity: EditText =
            itemView.findViewById(R.id.etQuantity)

        val btnEditOrUpdate: Button =
            itemView.findViewById(R.id.btnEditTransaction)

        val btnDeleteOrCancel: Button =
            itemView.findViewById(R.id.btnDeleteTransaction)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): TransactionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_transaction, parent, false)

        return TransactionViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: TransactionViewHolder,
        position: Int
    ) {
        val (transaction, concert) = transactions[position]
        val context = holder.itemView.context

        val imageName = concert.image?.lowercase()?.trim()
        val imageResource = context.resources
            .getIdentifier(
                imageName,
                "drawable",
                context.packageName
            )
        if (imageResource != 0) {
            holder.ivConcertPoster.setImageResource(imageResource)
        } else {
            holder.ivConcertPoster.setImageResource(R.mipmap.ic_launcher)
        }

        holder.tvConcertTitle.text = concert.title
        holder.tvConcertVenue.text = concert.venue
        holder.tvConcertDate.text = concert.date

        holder.tvTransactionQuantity.text =
            context.getString(
                R.string.transaction_quantity,
                transaction.quantity
            )

        val isEditing = editingTransactionIds.contains(transaction.transactionID)

        if (isEditing) {
            holder.tvTransactionQuantity.visibility = View.GONE
            holder.etQuantity.visibility = View.VISIBLE
            holder.etQuantity.setText(transaction.quantity.toString())
            holder.etQuantity.error = null
            holder.btnEditOrUpdate.text = "Update"
            holder.btnDeleteOrCancel.text = "Cancel"
        } else {
            holder.tvTransactionQuantity.visibility = View.VISIBLE
            holder.etQuantity.visibility = View.GONE
            holder.etQuantity.error = null
            holder.btnEditOrUpdate.text = context.getString(R.string.edit)
            holder.btnDeleteOrCancel.text = context.getString(R.string.delete)
        }

        holder.btnEditOrUpdate.setOnClickListener {
            val adapterPos = holder.bindingAdapterPosition
            if (adapterPos == RecyclerView.NO_POSITION) return@setOnClickListener

            if (!isEditing) {
                editingTransactionIds.add(transaction.transactionID)
                notifyItemChanged(adapterPos)
            } else {
                val rawInput = holder.etQuantity.text.toString().trim()
                if (rawInput.isEmpty()) {
                    holder.etQuantity.error = "Quantity is required"
                    return@setOnClickListener
                }

                val newQuantity = rawInput.toIntOrNull()
                if (newQuantity == null) {
                    holder.etQuantity.error = "Quantity must be a valid number"
                    return@setOnClickListener
                }

                if (newQuantity <= 0) {
                    holder.etQuantity.error = "Quantity must be greater than 0"
                    return@setOnClickListener
                }

                if (newQuantity == transaction.quantity) {
                    holder.etQuantity.error = null
                    Toast.makeText(
                        context,
                        "No changes detected",
                        Toast.LENGTH_SHORT
                    ).show()
                    editingTransactionIds.remove(transaction.transactionID)
                    notifyItemChanged(adapterPos)
                    return@setOnClickListener
                }

                holder.etQuantity.error = null
                editingTransactionIds.remove(transaction.transactionID)
                onUpdate(transaction, newQuantity)
            }
        }

        holder.btnDeleteOrCancel.setOnClickListener {
            val adapterPos = holder.bindingAdapterPosition
            if (adapterPos == RecyclerView.NO_POSITION) return@setOnClickListener

            if (isEditing) {
                holder.etQuantity.error = null
                editingTransactionIds.remove(transaction.transactionID)
                notifyItemChanged(adapterPos)
            } else {
                onDelete(transaction)
            }
        }
    }

    override fun getItemCount(): Int {
        return transactions.size
    }

    fun updateData(newTransactions: List<Pair<Transaction, Concert>>) {
        transactions = newTransactions
        notifyDataSetChanged()
    }
}
