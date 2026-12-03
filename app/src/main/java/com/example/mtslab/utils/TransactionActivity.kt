package com.example.mtslab.utils

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mtslab.R
import com.example.mtslab.database.DatabaseHelper
import com.example.mtslab.models.Transaction
import android.app.AlertDialog
import android.widget.EditText
import android.widget.ImageButton

class TransactionActivity : AppCompatActivity() {

    private lateinit var databaseHelper: DatabaseHelper
    private lateinit var sessionManager: SessionManager
    private lateinit var transactionAdapter: TransactionAdapter

    private lateinit var rvTransactions: RecyclerView
    private lateinit var tvEmptyTransaction: View

    private var userID: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_transaction)

        databaseHelper = DatabaseHelper(this)
        sessionManager = SessionManager(this)

        userID = sessionManager.getUserID()

        rvTransactions = findViewById(R.id.rvTransactions)
        tvEmptyTransaction = findViewById(R.id.tvEmptyTransaction)

        findViewById<ImageButton>(R.id.btnBackTransaction).setOnClickListener {
            finish()
        }

        setupRecyclerView()
        loadTransactions()
    }

    override fun onResume() {
        super.onResume()
        loadTransactions()
    }

    private fun setupRecyclerView() {
        transactionAdapter = TransactionAdapter(
            emptyList(),
            onUpdate = { transaction, newQuantity ->
                updateTransaction(transaction, newQuantity)
            },
            onDelete = { transaction ->
                confirmDeleteTransaction(transaction)
            }
        )

        rvTransactions.layoutManager = LinearLayoutManager(this)
        rvTransactions.adapter = transactionAdapter
    }

    private fun loadTransactions() {
        if (userID == -1) {
            Toast.makeText(
                this,
                "Please login first.",
                Toast.LENGTH_SHORT
            ).show()
            finish()
            return
        }

        val transactions = databaseHelper.getTransactionsByUser(userID)

        transactionAdapter.updateData(transactions)

        if (transactions.isEmpty()) {
            tvEmptyTransaction.visibility = View.VISIBLE
            rvTransactions.visibility = View.GONE
        } else {
            tvEmptyTransaction.visibility = View.GONE
            rvTransactions.visibility = View.VISIBLE
        }
    }


    private fun updateTransaction(transaction: Transaction, newQuantity: Int) {
        val updated = databaseHelper.updateTransactionQuantity(
            transaction.transactionID,
            userID,
            newQuantity
        )

        if (updated) {
            Toast.makeText(
                this,
                "Transaction updated successfully.",
                Toast.LENGTH_SHORT
            ).show()
            loadTransactions()
        } else {
            Toast.makeText(
                this,
                "Failed to update transaction. Stock might be insufficient.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun confirmDeleteTransaction(transaction: Transaction) {
        AlertDialog.Builder(this)
            .setTitle("Delete Transaction")
            .setMessage("Are you sure you want to delete this transaction?")
            .setPositiveButton("Confirm") { _, _ ->
                deleteTransaction(transaction)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }


    private fun deleteTransaction(transaction: Transaction) {
        val deleted = databaseHelper.deleteTransaction(
            transaction.transactionID,
            userID
        )

        if (deleted) {
            Toast.makeText(
                this,
                "Transaction deleted successfully.",
                Toast.LENGTH_SHORT
            ).show()

            loadTransactions()
        } else {
            Toast.makeText(
                this,
                "Failed to delete transaction.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
