package com.example.qround

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.qround.data.OwnerType
import com.example.qround.data.QRoundDatabase
import com.example.qround.data.QrCodeEntity
import com.example.qround.data.QrDecoder
import com.example.qround.data.QrExtractor
import com.example.qround.ui.AddEditFormState
import com.example.qround.ui.screens.AddEditQrSheetContent
import com.example.qround.ui.theme.QRoundTheme
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class QRoundFlowTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var database: QRoundDatabase

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            QRoundDatabase::class.java
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun roomDatabase_savesAndDeletesMineAndOthersQrsLocally() = runBlocking {
        val dao = database.qrCodeDao()
        val mineId = dao.insert(
            QrCodeEntity(
                title = "My Pay QR",
                ownerType = OwnerType.MINE,
                ownerName = null,
                imageFileName = "mine.png",
                decodedContent = "https://example.com/me",
                isPinned = false,
                createdAt = 1L,
                updatedAt = 1L
            )
        )
        val othersId = dao.insert(
            QrCodeEntity(
                title = "Sam Wi-Fi",
                ownerType = OwnerType.OTHERS,
                ownerName = "Sam",
                imageFileName = "sam.png",
                decodedContent = "WIFI:S:SamNet;;",
                isPinned = true,
                createdAt = 2L,
                updatedAt = 2L
            )
        )

        val stored = dao.observeAll().first()
        assertEquals(2, stored.size)
        assertEquals(othersId, stored.first().id)
        assertEquals("Sam", stored.first().ownerName)
        assertEquals(mineId, stored[1].id)

        dao.deleteById(mineId)
        assertNull(dao.getById(mineId))
    }

    @Test
    fun qrExtractor_cropsScreenshotToStrictSquareAndPreservesContent() = runBlocking {
        val expected = "https://qround.local/gcash-test"
        val matrix = QRCodeWriter().encode(expected, BarcodeFormat.QR_CODE, 260, 260)
        val qrBitmap = Bitmap.createBitmap(260, 260, Bitmap.Config.ARGB_8888)
        for (x in 0 until 260) {
            for (y in 0 until 260) {
                qrBitmap.setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
            }
        }

        // Simulate a 600x1200 mobile payment screenshot with colored background & headers
        val screenshot = Bitmap.createBitmap(600, 1200, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(screenshot)
        canvas.drawColor(Color.parseColor("#007DFE"))
        val cardPaint = Paint().apply { color = Color.WHITE }
        canvas.drawRect(80f, 220f, 520f, 880f, cardPaint)
        canvas.drawBitmap(qrBitmap, 170f, 340f, null)

        val extracted = QrExtractor.extractAllFromBitmap(screenshot)
        assertEquals(1, extracted.size)
        assertEquals(expected, extracted.first().decodedContent)
        assertEquals(extracted.first().bitmap.width, extracted.first().bitmap.height)
        assertEquals(expected, QrDecoder.decode(extracted.first().bitmap))

        extracted.first().bitmap.recycle()
        qrBitmap.recycle()
        screenshot.recycle()
    }

    @Test
    fun addEditSheet_showsRequiredOwnerNameAndDuplicateWarning() {
        var currentState by mutableStateOf(
            AddEditFormState(
                existingFileName = "existing.png",
                duplicateMatch = QrCodeEntity(
                    id = 99L,
                    title = "Existing GCash",
                    ownerType = OwnerType.MINE,
                    imageFileName = "existing.png",
                    decodedContent = "000201",
                    createdAt = 0L,
                    updatedAt = 0L
                )
            )
        )
        composeTestRule.setContent {
            QRoundTheme {
                AddEditQrSheetContent(
                    formState = currentState,
                    onDismiss = {},
                    onImagePicked = {},
                    onTitleChanged = { currentState = currentState.copy(title = it) },
                    onOwnerTypeChanged = { currentState = currentState.copy(ownerType = it) },
                    onOwnerNameChanged = { currentState = currentState.copy(ownerName = it) },
                    onNotesChanged = {},
                    onPinnedChanged = {},
                    onViewDuplicate = {},
                    onSave = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Duplicate QR detected").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Someone else's QR").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Owner's Name *").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("QR Name *").performScrollTo().performTextInput("Alex's QR")
    }
}
