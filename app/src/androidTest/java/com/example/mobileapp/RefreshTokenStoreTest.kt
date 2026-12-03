package com.example.mobileapp

import androidx.test.platform.app.InstrumentationRegistry
import com.example.mobileapp.core.security.RefreshTokenStore
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class RefreshTokenStoreTest {
    @Test
    fun atomicallyReplacesEncryptedCredentialAndClearsIt() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val first = RefreshTokenStore(context)
        first.clear()
        try {
            assertNull(first.read())
            first.save("synthetic-refresh-token-one")
            val file = File(context.noBackupFilesDir, "smarthire.refresh")
            assertFalse(file.readBytes().toString(Charsets.ISO_8859_1).contains("synthetic-refresh-token-one"))
            val second = RefreshTokenStore(context)
            assertEquals("synthetic-refresh-token-one", second.read())
            second.save("synthetic-refresh-token-two")
            assertEquals("synthetic-refresh-token-two", first.read())
            first.clear()
            assertNull(second.read())
            assertFalse(file.exists())
        } finally {
            first.clear()
        }
    }

    @Test
    fun aRefreshTokenIsOnlyReadableByItsApiOrigin() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val first = RefreshTokenStore(context, "https://first.example.test/")
        val second = RefreshTokenStore(context, "https://second.example.test/")
        try {
            first.save("synthetic-origin-bound-token")
            assertNull(second.read())
            second.clear()
            assertEquals("synthetic-origin-bound-token", first.read())
        } finally {
            first.clear()
            second.clear()
        }
    }
}
