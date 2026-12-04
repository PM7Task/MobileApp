package com.example.mobileapp

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.mobileapp.core.database.PublicListing
import com.example.mobileapp.core.database.PublicListingsCache
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class PublicListingsCacheTest {
    @Test
    fun publicListingsNeverCrossOriginsAndExpireAtTheTtlBoundary() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, PublicListingsCache::class.java).build()
        try {
            val dao = database.listings()
            val entry = PublicListing("https://first.example.test", "public-id", "Synthetic role", "Example company", 500)
            val other = entry.copy(origin = "https://other.example.test", title = "Another listing", expiresAtMillis = 600)
            dao.upsert(listOf(entry, other))
            assertEquals(listOf(entry), dao.fresh(entry.origin, 499))
            assertEquals(emptyList<PublicListing>(), dao.fresh(entry.origin, 500))
            assertEquals(listOf(other), dao.fresh(other.origin, 500))
            dao.prune(500)
            assertEquals(emptyList<PublicListing>(), dao.fresh(entry.origin, 499))
            dao.replaceSnapshot(entry.origin, listOf(entry.copy(expiresAtMillis = 800)))
            dao.replaceSnapshot(entry.origin, emptyList())
            assertEquals(emptyList<PublicListing>(), dao.fresh(entry.origin, 500))
            assertEquals(listOf(other), dao.fresh(other.origin, 500))
        } finally {
            database.close()
        }
    }
}
