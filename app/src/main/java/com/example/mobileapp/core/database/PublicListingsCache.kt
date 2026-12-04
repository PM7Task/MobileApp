package com.example.mobileapp.core.database

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction

// Allowlist public presentation fields. Account and tenant data have no table in this schema.
@Entity(tableName = "public_listing", primaryKeys = ["origin", "id"])
internal data class PublicListing(
    val origin: String,
    val id: String,
    val title: String,
    val companyName: String,
    val expiresAtMillis: Long,
)

@Dao
internal interface PublicListingsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(listings: List<PublicListing>)

    @Query("SELECT * FROM public_listing WHERE origin = :origin AND expiresAtMillis > :now ORDER BY title, id")
    suspend fun fresh(origin: String, now: Long): List<PublicListing>

    @Query("DELETE FROM public_listing WHERE origin = :origin")
    suspend fun clearOrigin(origin: String)

    @Transaction
    suspend fun replaceSnapshot(origin: String, listings: List<PublicListing>) {
        clearOrigin(origin)
        upsert(listings)
    }

    @Query("DELETE FROM public_listing WHERE expiresAtMillis <= :now")
    suspend fun prune(now: Long)
}

@Database(entities = [PublicListing::class], version = 1)
internal abstract class PublicListingsCache : RoomDatabase() {
    abstract fun listings(): PublicListingsDao
}
