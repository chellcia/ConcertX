
package com.example.mtslab.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "ConcertX.db"
        private const val DATABASE_VERSION = 1

        const val TABLE_USERS = "Users"
        const val TABLE_CONCERTS = "Concerts"
        const val TABLE_TRANSACTION = "Transactions"
    }

    override fun onCreate(db: SQLiteDatabase) {

        val createUsersTable = """
            CREATE TABLE $TABLE_USERS (
                UserID INTEGER PRIMARY KEY AUTOINCREMENT,
                Email TEXT NOT NULL,
                Username TEXT NOT NULL UNIQUE,
                PhoneNumber TEXT NOT NULL,
                Password TEXT NOT NULL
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

        db.setForeignKeyConstraintsEnabled(true)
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
}
