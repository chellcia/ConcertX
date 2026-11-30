package com.example.mtslab.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.mtslab.models.User

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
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
        val db = writableDatabase
        db.beginTransaction()
        return try {
            val values = ContentValues().apply {
                put("UserID", userId)
                put("ConcertID", concertId)
                put("Quantity", quantity)
            }
            val insertResult = db.insert(TABLE_TRANSACTION, null, values)

            db.execSQL(
                "UPDATE $TABLE_CONCERTS SET Stock = Stock - ? WHERE ConcertID = ? AND Stock >= ?",
                arrayOf(quantity, concertId, quantity)
            )

            if (insertResult != -1L) {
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