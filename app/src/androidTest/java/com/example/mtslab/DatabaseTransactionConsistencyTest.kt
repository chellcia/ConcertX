package com.example.mtslab

import android.content.Context
import android.content.ContextWrapper
import java.io.File
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.mtslab.database.DatabaseHelper
import com.example.mtslab.models.Concert
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseTransactionConsistencyTest {

    private lateinit var testContext: Context
    private lateinit var dbHelper: DatabaseHelper

    private var userId: Int = 1
    private var concertId: Int = -1
    private val initialStock = 10

    @Before
    fun setUp() {
        val targetContext = InstrumentationRegistry.getInstrumentation().targetContext
        testContext = object : ContextWrapper(targetContext) {
            override fun getDatabasePath(name: String): File {
                return super.getDatabasePath("test_$name")
            }

            override fun deleteDatabase(name: String): Boolean {
                return super.deleteDatabase("test_$name")
            }
        }
        testContext.deleteDatabase("ConcertX.db")
        dbHelper = DatabaseHelper(testContext)

        userId = dbHelper.insertUser(
            email = "test@example.com",
            username = "testuser",
            phoneNumber = "08123456789",
            password = "pass123"
        ).toInt()
        assertTrue(userId > 0)

        val concert = Concert(
            concertID = 1,
            title = "Test Concert",
            artist = "Test Artist",
            venue = "Test Venue",
            city = "Jakarta",
            latitude = -6.2,
            longitude = 106.8,
            date = "2026-12-31",
            price = 500000,
            image = "tulus",
            description = "Test Description",
            stock = initialStock
        )
        concertId = dbHelper.insertConcert(concert).toInt()
        assertTrue(concertId > 0)
    }

    @After
    fun tearDown() {
        dbHelper.close()
        testContext.deleteDatabase("ConcertX.db")
    }

    @Test
    fun testTicketPurchaseUpdateDeleteAndStockConsistency() {
        // 1. Pembelian 2 tiket mengurangi stok sebanyak 2
        val purchased = dbHelper.purchaseTicket(userId, concertId, 2)
        assertTrue(purchased)
        assertEquals(8, dbHelper.getConcertById(concertId)?.stock)

        var transactions = dbHelper.getTransactionsByUser(userId)
        assertEquals(1, transactions.size)
        val transactionId = transactions[0].first.transactionID
        assertEquals(2, transactions[0].first.quantity)

        // 2. Update quantity dari 2 menjadi 3 mengurangi stok 1 lagi
        val updatedTo3 = dbHelper.updateTransactionQuantity(transactionId, userId, 3)
        assertTrue(updatedTo3)
        assertEquals(7, dbHelper.getConcertById(concertId)?.stock)

        transactions = dbHelper.getTransactionsByUser(userId)
        assertEquals(3, transactions[0].first.quantity)

        // 3. Update quantity dari 3 menjadi 1 mengembalikan stok 2
        val updatedTo1 = dbHelper.updateTransactionQuantity(transactionId, userId, 1)
        assertTrue(updatedTo1)
        assertEquals(9, dbHelper.getConcertById(concertId)?.stock)

        transactions = dbHelper.getTransactionsByUser(userId)
        assertEquals(1, transactions[0].first.quantity)

        // 4. Delete transaksi mengembalikan stok sesuai quantity terakhir
        val deleted = dbHelper.deleteTransaction(transactionId, userId)
        assertTrue(deleted)
        assertEquals(initialStock, dbHelper.getConcertById(concertId)?.stock)
        assertTrue(dbHelper.getTransactionsByUser(userId).isEmpty())
    }

    @Test
    fun testPurchaseExceedingStockIsRejectedAtomically() {
        val purchased = dbHelper.purchaseTicket(userId, concertId, initialStock + 1)
        assertFalse(purchased)
        assertEquals(initialStock, dbHelper.getConcertById(concertId)?.stock)
        assertTrue(dbHelper.getTransactionsByUser(userId).isEmpty())
    }

    @Test
    fun testUpdateExceedingAvailableStockIsRejectedAtomically() {
        assertTrue(dbHelper.purchaseTicket(userId, concertId, 2))
        assertEquals(8, dbHelper.getConcertById(concertId)?.stock)

        val transactionId = dbHelper.getTransactionsByUser(userId)[0].first.transactionID

        // Total tersedia = 8 + 2 = 10; mencoba update menjadi 11 harus ditolak
        val updated = dbHelper.updateTransactionQuantity(transactionId, userId, 11)
        assertFalse(updated)
        assertEquals(8, dbHelper.getConcertById(concertId)?.stock)
        assertEquals(2, dbHelper.getTransactionsByUser(userId)[0].first.quantity)
    }
}
