package com.example.mobileapp

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.mobileapp.core.database.PublicListing
import com.example.mobileapp.core.database.PublicListingsCache
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class PublicListingsCacheTest {
    @Test
    fun migratesPreviousSnapshotAndUsesServerOrderForReplacements() = runBlocking<Unit> {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "public-listings-migration-${UUID.randomUUID()}.db"
        val origin = "https://migration.example.test"
        context.openOrCreateDatabase(name, 0, null).use { old ->
            old.execSQL("""CREATE TABLE public_listing (origin TEXT NOT NULL, id TEXT NOT NULL, title TEXT NOT NULL,
                companyName TEXT NOT NULL, expiresAtMillis INTEGER NOT NULL, PRIMARY KEY(origin, id))""")
            old.execSQL("INSERT INTO public_listing VALUES (?, ?, ?, ?, ?)", arrayOf<Any>(origin, "old", "Legacy", "Example", 500L))
            old.version = 1
        }
        val database = Room.databaseBuilder(context, PublicListingsCache::class.java, name)
            .addMigrations(PublicListingsCache.migration1To2).build()
        try {
            val dao = database.listings()
            assertEquals(listOf(PublicListing(origin, "old", "Legacy", "Example", 500)), dao.fresh(origin, 100))
            val first = PublicListing(origin, "first", "Zebra", "Example", 800, position = 0)
            val second = PublicListing(origin, "second", "Alpha", "Example", 800, position = 1)
            dao.replaceSnapshot(origin, listOf(second, first))
            assertEquals(listOf(first, second), dao.fresh(origin, 100))
        } finally {
            database.close()
            context.deleteDatabase(name)
        }
    }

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
