package com.example.mtslab.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.mtslab.models.User
import com.example.mtslab.models.Concert
import com.example.mtslab.models.Transaction

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        const val COL_CONCERT_ID = "ConcertID"
        const val COL_TITLE = "Title"
        const val COL_ARTIST = "Artist"
        const val COL_VENUE = "Venue"
        const val COL_CITY = "City"
        const val COL_LATITUDE = "Latitude"
        const val COL_LONGITUDE = "Longitude"
        const val COL_DATE = "Date"
        const val COL_PRICE = "Price"
        const val COL_IMAGE = "Image"
        const val COL_DESCRIPTION = "Description"
        const val COL_STOCK = "Stock"
        private const val DATABASE_NAME = "ConcertX.db"
        private const val DATABASE_VERSION = 1

        const val TABLE_USERS = "Users"
        const val TABLE_CONCERTS = "Concerts"
        const val TABLE_TRANSACTION = "Transactions"

        const val COL_USER_ID = "UserID"
        const val COL_EMAIL = "Email"
        const val COL_USERNAME = "Username"
        const val COL_PHONE_NUMBER = "PhoneNumber"
        const val COL_PASSWORD = "Password"
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createUsersTable = """
            CREATE TABLE $TABLE_USERS (
                $COL_USER_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_EMAIL TEXT NOT NULL,
                $COL_USERNAME TEXT NOT NULL UNIQUE,
                $COL_PHONE_NUMBER TEXT NOT NULL,
                $COL_PASSWORD TEXT NOT NULL
            )
        """.trimIndent()

        val createConcertsTable = """
            CREATE TABLE $TABLE_CONCERTS (
                ConcertID INTEGER PRIMARY KEY AUTOINCREMENT,
                Title TEXT NOT NULL,
                Artist TEXT NOT NULL,
                Venue TEXT NOT NULL,
                City TEXT NOT NULL,
                Latitude REAL NOT NULL,
                Longitude REAL NOT NULL,
                Date TEXT NOT NULL,
                Price INTEGER NOT NULL,
                Image TEXT,
                Description TEXT,
                Stock INTEGER NOT NULL
            )
        """.trimIndent()

        val createTransactionTable = """
            CREATE TABLE $TABLE_TRANSACTION (
                TransactionID INTEGER PRIMARY KEY AUTOINCREMENT,
                UserID INTEGER NOT NULL,
                ConcertID INTEGER NOT NULL,
                Quantity INTEGER NOT NULL,
                FOREIGN KEY (UserID) REFERENCES Users(UserID),
                FOREIGN KEY (ConcertID) REFERENCES Concerts(ConcertID)
            )
        """.trimIndent()

        db.execSQL(createUsersTable)
        db.execSQL(createConcertsTable)
        db.execSQL(createTransactionTable)
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_TRANSACTION")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_CONCERTS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_USERS")

        onCreate(db)
    }

    fun isUsernameExists(username: String): Boolean {
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT 1 FROM $TABLE_USERS WHERE $COL_USERNAME = ? LIMIT 1",
            arrayOf(username)
        )
        val exists = cursor.moveToFirst()
        cursor.close()
        return exists
    }

    fun insertUser(
        email: String,
        username: String,
        phoneNumber: String,
        password: String
    ): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_EMAIL, email)
            put(COL_USERNAME, username)
            put(COL_PHONE_NUMBER, phoneNumber)
            put(COL_PASSWORD, password)
        }
        return db.insert(TABLE_USERS, null, values)
    }

    fun getUserByCredentials(username: String, password: String): User? {
        val db = readableDatabase
        val cursor = db.rawQuery(
            """
                SELECT $COL_USER_ID, $COL_EMAIL, $COL_USERNAME, $COL_PHONE_NUMBER, $COL_PASSWORD
                FROM $TABLE_USERS
                WHERE $COL_USERNAME = ? AND $COL_PASSWORD = ?
                LIMIT 1
            """.trimIndent(),
            arrayOf(username, password)
        )
        var user: User? = null
        if (cursor.moveToFirst()) {
            user = User(
                userID = cursor.getInt(cursor.getColumnIndexOrThrow(COL_USER_ID)),
                email = cursor.getString(cursor.getColumnIndexOrThrow(COL_EMAIL)),
                username = cursor.getString(cursor.getColumnIndexOrThrow(COL_USERNAME)),
                phoneNumber = cursor.getString(cursor.getColumnIndexOrThrow(COL_PHONE_NUMBER)),
                password = cursor.getString(cursor.getColumnIndexOrThrow(COL_PASSWORD))
            )
        }
        cursor.close()
        return user
    }

    fun getUserById(userID: Int): User? {
        val db = readableDatabase
        val cursor = db.rawQuery(
            """
                SELECT $COL_USER_ID, $COL_EMAIL, $COL_USERNAME, $COL_PHONE_NUMBER, $COL_PASSWORD
                FROM $TABLE_USERS
                WHERE $COL_USER_ID = ?
                LIMIT 1
            """.trimIndent(),
            arrayOf(userID.toString())
        )
        var user: User? = null
        if (cursor.moveToFirst()) {
            user = User(
                userID = cursor.getInt(cursor.getColumnIndexOrThrow(COL_USER_ID)),
                email = cursor.getString(cursor.getColumnIndexOrThrow(COL_EMAIL)),
                username = cursor.getString(cursor.getColumnIndexOrThrow(COL_USERNAME)),
                phoneNumber = cursor.getString(cursor.getColumnIndexOrThrow(COL_PHONE_NUMBER)),
                password = cursor.getString(cursor.getColumnIndexOrThrow(COL_PASSWORD))
            )
        }
        cursor.close()
        return user
    }

    fun purchaseTicket(userId: Int, concertId: Int, quantity: Int): Boolean {
        if (quantity <= 0) return false

        val db = writableDatabase
        db.beginTransaction()

        return try {
            val statement = db.compileStatement(
                """
            UPDATE $TABLE_CONCERTS
            SET $COL_STOCK = $COL_STOCK - ?
            WHERE $COL_CONCERT_ID = ? AND $COL_STOCK >= ?
            """.trimIndent()
            )

            statement.bindLong(1, quantity.toLong())
            statement.bindLong(2, concertId.toLong())
            statement.bindLong(3, quantity.toLong())

            val updatedRows = statement.executeUpdateDelete()
            statement.close()

            if (updatedRows != 1) return false

            val values = ContentValues().apply {
                put(COL_USER_ID, userId)
                put(COL_CONCERT_ID, concertId)
                put("Quantity", quantity)
            }

            val result = db.insert(TABLE_TRANSACTION, null, values)

            if (result == -1L) return false

            db.setTransactionSuccessful()
            true

        } catch (e: Exception) {
            e.printStackTrace()
            false
        } finally {
            db.endTransaction()
        }
    }
    fun insertConcert(concert: Concert): Long {
        val db = writableDatabase

        val cursor = db.rawQuery(
            "SELECT 1 FROM $TABLE_CONCERTS WHERE ConcertID = ?",
            arrayOf(concert.concertID.toString())
        )

        val alreadyExists = cursor.moveToFirst()
        cursor.close()

        if (alreadyExists) {
            return -1L
        }

        val values = ContentValues().apply {
            put(COL_CONCERT_ID, concert.concertID)
            put(COL_TITLE, concert.title)
            put(COL_ARTIST, concert.artist)
            put(COL_VENUE, concert.venue)
            put(COL_CITY, concert.city)
            put(COL_LATITUDE, concert.latitude)
            put(COL_LONGITUDE, concert.longitude)
            put(COL_DATE, concert.date)
            put(COL_PRICE, concert.price)
            put(COL_IMAGE, concert.image)
            put(COL_DESCRIPTION, concert.description)
            put(COL_STOCK, concert.stock)
        }

        return db.insert(TABLE_CONCERTS, null, values)
    }

    fun getAllConcerts(): ArrayList<Concert> {
        val concertList = ArrayList<Concert>()
        val db = readableDatabase

        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE_CONCERTS ORDER BY ConcertID ASC",
            null
        )

        if (cursor.moveToFirst()) {
            do {
                val concert = Concert(
                    concertID = cursor.getInt(cursor.getColumnIndexOrThrow(COL_CONCERT_ID)),
                    title = cursor.getString(cursor.getColumnIndexOrThrow(COL_TITLE)),
                    artist = cursor.getString(cursor.getColumnIndexOrThrow(COL_ARTIST)),
                    venue = cursor.getString(cursor.getColumnIndexOrThrow(COL_VENUE)),
                    city = cursor.getString(cursor.getColumnIndexOrThrow(COL_CITY)),
                    latitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LATITUDE)),
                    longitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LONGITUDE)),
                    date = cursor.getString(cursor.getColumnIndexOrThrow(COL_DATE)),
                    price = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PRICE)),
                    image = cursor.getString(cursor.getColumnIndexOrThrow(COL_IMAGE)),
                    description = cursor.getString(cursor.getColumnIndexOrThrow(COL_DESCRIPTION)),
                    stock = cursor.getInt(cursor.getColumnIndexOrThrow(COL_STOCK))
                )

                concertList.add(concert)

            } while (cursor.moveToNext())
        }

        cursor.close()
        return concertList
    }

    fun getConcertById(concertId: Int): Concert? {
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE_CONCERTS WHERE $COL_CONCERT_ID = ?",
            arrayOf(concertId.toString())
        )

        val concert = if (cursor.moveToFirst()) {
            Concert(
                concertID = cursor.getInt(cursor.getColumnIndexOrThrow(COL_CONCERT_ID)),
                title = cursor.getString(cursor.getColumnIndexOrThrow(COL_TITLE)),
                artist = cursor.getString(cursor.getColumnIndexOrThrow(COL_ARTIST)),
                venue = cursor.getString(cursor.getColumnIndexOrThrow(COL_VENUE)),
                city = cursor.getString(cursor.getColumnIndexOrThrow(COL_CITY)),
                latitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LATITUDE)),
                longitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LONGITUDE)),
                date = cursor.getString(cursor.getColumnIndexOrThrow(COL_DATE)),
                price = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PRICE)),
                image = cursor.getString(cursor.getColumnIndexOrThrow(COL_IMAGE)),
                description = cursor.getString(cursor.getColumnIndexOrThrow(COL_DESCRIPTION)),
                stock = cursor.getInt(cursor.getColumnIndexOrThrow(COL_STOCK))
            )
        } else null

        cursor.close()
        return concert
    }

    fun getTransactionsByUser(userID: Int): List<Pair<Transaction, Concert>> {
        val db = readableDatabase
        val transactions = mutableListOf<Pair<Transaction, Concert>>()

        val query = """
        SELECT
            t.TransactionID,
            t.UserID,
            t.ConcertID,
            t.Quantity,
            c.Title,
            c.Artist,
            c.Venue,
            c.City,
            c.Latitude,
            c.Longitude,
            c.Date,
            c.Price,
            c.Image,
            c.Description,
            c.Stock
        FROM Transactions t
        INNER JOIN Concerts c ON t.ConcertID = c.ConcertID
        WHERE t.UserID = ?
    """.trimIndent()

        val cursor = db.rawQuery(query, arrayOf(userID.toString()))

        if (cursor.moveToFirst()) {
            do {
                val transaction = Transaction(
                    transactionID = cursor.getInt(cursor.getColumnIndexOrThrow("TransactionID")),
                    userID = cursor.getInt(cursor.getColumnIndexOrThrow("UserID")),
                    concertID = cursor.getInt(cursor.getColumnIndexOrThrow("ConcertID")),
                    quantity = cursor.getInt(cursor.getColumnIndexOrThrow("Quantity"))
                )

                val concert = Concert(
                    concertID = transaction.concertID,
                    title = cursor.getString(cursor.getColumnIndexOrThrow("Title")),
                    artist = cursor.getString(cursor.getColumnIndexOrThrow("Artist")),
                    venue = cursor.getString(cursor.getColumnIndexOrThrow("Venue")),
                    city = cursor.getString(cursor.getColumnIndexOrThrow("City")),
                    latitude = cursor.getDouble(cursor.getColumnIndexOrThrow("Latitude")),
                    longitude = cursor.getDouble(cursor.getColumnIndexOrThrow("Longitude")),
                    date = cursor.getString(cursor.getColumnIndexOrThrow("Date")),
                    price = cursor.getInt(cursor.getColumnIndexOrThrow("Price")),
                    image = cursor.getString(cursor.getColumnIndexOrThrow("Image")),
                    description = cursor.getString(cursor.getColumnIndexOrThrow("Description")),
                    stock = cursor.getInt(cursor.getColumnIndexOrThrow("Stock"))
                )

                transactions.add(Pair(transaction, concert))

            } while (cursor.moveToNext())
        }

        cursor.close()
        return transactions
    }

    fun updateTransactionQuantity(
        transactionID: Int,
        userID: Int,
        newQuantity: Int
    ): Boolean {
        if (newQuantity <= 0) return false

        val db = writableDatabase
        db.beginTransaction()

        return try {
            val cursor = db.rawQuery(
                "SELECT ConcertID, Quantity FROM $TABLE_TRANSACTION WHERE TransactionID = ? AND UserID = ?",
                arrayOf(transactionID.toString(), userID.toString())
            )

            if (!cursor.moveToFirst()) {
                cursor.close()
                return false
            }

            val concertID = cursor.getInt(0)
            val oldQuantity = cursor.getInt(1)
            cursor.close()

            val difference = newQuantity - oldQuantity

            if (difference > 0) {
                val stockResult = db.compileStatement(
                    "UPDATE $TABLE_CONCERTS SET Stock = Stock - ? WHERE ConcertID = ? AND Stock >= ?"
                ).apply {
                    bindLong(1, difference.toLong())
                    bindLong(2, concertID.toLong())
                    bindLong(3, difference.toLong())
                }.executeUpdateDelete()

                if (stockResult == 0) return false

            } else if (difference < 0) {
                db.execSQL(
                    "UPDATE $TABLE_CONCERTS SET Stock = Stock + ? WHERE ConcertID = ?",
                    arrayOf(-difference, concertID)
                )
            }

            val values = ContentValues().apply {
                put("Quantity", newQuantity)
            }

            val result = db.update(
                TABLE_TRANSACTION,
                values,
                "TransactionID = ? AND UserID = ?",
                arrayOf(transactionID.toString(), userID.toString())
            )

            if (result > 0) {
                db.setTransactionSuccessful()
                true
            } else {
                false
            }

        } catch (_: Exception) {
            false
        } finally {
            db.endTransaction()
        }
    }

    fun deleteTransaction(
        transactionID: Int,
        userID: Int
    ): Boolean {
        val db = writableDatabase
        db.beginTransaction()

        return try {
            val cursor = db.rawQuery(
                "SELECT ConcertID, Quantity FROM $TABLE_TRANSACTION WHERE TransactionID = ? AND UserID = ?",
                arrayOf(transactionID.toString(), userID.toString())
            )

            val concertID: Int
            val quantity: Int

            cursor.use {
                if (!it.moveToFirst()) return false

                concertID = it.getInt(0)
                quantity = it.getInt(1)
            }

            val deleted = db.delete(
                TABLE_TRANSACTION,
                "TransactionID = ? AND UserID = ?",
                arrayOf(transactionID.toString(), userID.toString())
            )

            if (deleted > 0) {
                db.execSQL(
                    "UPDATE $TABLE_CONCERTS SET Stock = Stock + ? WHERE ConcertID = ?",
                    arrayOf(quantity, concertID)
                )

                db.setTransactionSuccessful()
                true
            } else {
                false
            }

        } catch (_: Exception) {
            false
        } finally {
            db.endTransaction()
        }
    }
}