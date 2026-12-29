package com.priyanshuhaldar.upinotelogger

import android.app.Application
import com.priyanshuhaldar.upinotelogger.data.database.AppDatabase
import com.priyanshuhaldar.upinotelogger.data.repository.TransactionRepository

class UpiNoteLoggerApplication : Application() {

    val database by lazy { AppDatabase.getInstance(this) }
    val repository by lazy { TransactionRepository(database.transactionDao()) }

    override fun onCreate() {
        super.onCreate()
    }
}
