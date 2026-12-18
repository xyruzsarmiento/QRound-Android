package com.example.qround

import android.app.Application
import com.example.qround.data.LocalQrImageStorage
import com.example.qround.data.LocalQrRepository
import com.example.qround.data.QRoundDatabase
import com.example.qround.data.QrRepository

class QRoundApplication : Application() {
    val database: QRoundDatabase by lazy {
        QRoundDatabase.getInstance(this)
    }

    val imageStorage: LocalQrImageStorage by lazy {
        LocalQrImageStorage(this)
    }

    val repository: QrRepository by lazy {
        LocalQrRepository(
            dao = database.qrCodeDao(),
            imageStorage = imageStorage
        )
    }
}
