package com.example.qround

import com.example.qround.data.OwnerType
import com.example.qround.data.QrCodeEntity
import com.example.qround.ui.OwnerFilter
import com.example.qround.ui.filterQrCodes
import com.example.qround.ui.findDuplicateQr
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QrFilterTest {

    private val sampleItems = listOf(
        QrCodeEntity(
            id = 1L,
            title = "My GCash",
            ownerType = OwnerType.MINE,
            ownerName = null,
            imageFileName = "gcash.png",
            decodedContent = "000201010211",
            notes = "Personal wallet",
            isPinned = true,
            createdAt = 100L,
            updatedAt = 200L
        ),
        QrCodeEntity(
            id = 2L,
            title = "Alex Venmo",
            ownerType = OwnerType.OTHERS,
            ownerName = "Alex",
            imageFileName = "alex.png",
            decodedContent = "https://venmo.com/u/alex",
            notes = "Lunch split",
            isPinned = false,
            createdAt = 110L,
            updatedAt = 150L
        ),
        QrCodeEntity(
            id = 3L,
            title = "Home Wi-Fi",
            ownerType = OwnerType.MINE,
            ownerName = null,
            imageFileName = "wifi.png",
            decodedContent = "WIFI:T:WPA;S:HomeNet;;",
            notes = null,
            isPinned = false,
            createdAt = 120L,
            updatedAt = 120L
        )
    )

    @Test
    fun filterAll_returnsAllItems() {
        val result = filterQrCodes(sampleItems, OwnerFilter.ALL, "")
        assertEquals(listOf(1L, 2L, 3L), result.map { it.id })
    }

    @Test
    fun filterMine_returnsOnlyOwnQrCodes() {
        val result = filterQrCodes(sampleItems, OwnerFilter.MINE, "")
        assertEquals(listOf(1L, 3L), result.map { it.id })
    }

    @Test
    fun filterOthers_returnsOnlyOtherPeoplesQrCodes() {
        val result = filterQrCodes(sampleItems, OwnerFilter.OTHERS, "")
        assertEquals(listOf(2L), result.map { it.id })
    }

    @Test
    fun searchQuery_matchesTitleOwnerNameDecodedContentAndNotes() {
        assertEquals(
            listOf(2L),
            filterQrCodes(sampleItems, OwnerFilter.ALL, "alex").map { it.id }
        )
        assertEquals(
            listOf(3L),
            filterQrCodes(sampleItems, OwnerFilter.ALL, "HomeNet").map { it.id }
        )
        assertEquals(
            listOf(1L),
            filterQrCodes(sampleItems, OwnerFilter.ALL, "wallet").map { it.id }
        )
    }

    @Test
    fun filterAndSearch_combinesBothConstraints() {
        val result = filterQrCodes(sampleItems, OwnerFilter.MINE, "alex")
        assertEquals(emptyList<Long>(), result.map { it.id })
    }

    @Test
    fun findDuplicateQr_detectsMatchAndIgnoresSelfWhenEditing() {
        val duplicate = findDuplicateQr(
            decodedContent = "000201010211",
            editingId = null,
            existingItems = sampleItems
        )
        assertEquals(1L, duplicate?.id)

        val selfExcluded = findDuplicateQr(
            decodedContent = "000201010211",
            editingId = 1L,
            existingItems = sampleItems
        )
        assertNull(selfExcluded)

        val unique = findDuplicateQr(
            decodedContent = "https://qround.app/unique",
            editingId = null,
            existingItems = sampleItems
        )
        assertNull(unique)
    }
}
