package com.bydmate.app.data.local.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The committed schema of the current version is the one the code compiles to. The migration tests read
 * these files, and with no local Android build here a hand-written one could drift from Room's: its
 * identity hash must be the one Room writes into a fresh database.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class SchemaExportTest {

    @Test
    fun `the committed schema of the current version has the identity Room compiles`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "${AppDatabase::class.java.name}/${AppDatabase.SCHEMA_VERSION}.json"
        val committed = context.assets.open(name).bufferedReader().use { JSONObject(it.readText()) }
            .getJSONObject("database").getString("identityHash")
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val compiled = try {
            db.openHelper.writableDatabase.query("SELECT identity_hash FROM room_master_table").use {
                it.moveToFirst()
                it.getString(0)
            }
        } finally {
            db.close()
        }

        assertEquals(name, compiled, committed)
    }
}
