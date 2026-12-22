package com.bydmate.app.data.backup

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Every Room table belongs to one part of the archive. A table in none of them is neither restored by a partial
 * restore nor left out of a settings-only archive (cell_snapshots and counter_snapshots, audit of 2.1.4).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class BackupPartsTablesTest {

    @Test
    fun `every table of the schema is in exactly one part`() {
        val file = BackupFixtures.createCurrentDb(ApplicationProvider.getApplicationContext<Context>(), "parts-tables.db")
        val tables = BackupFixtures.withDb(file) { db ->
            db.rawQuery("SELECT name FROM sqlite_master WHERE type = 'table'", null).use { c ->
                buildList { while (c.moveToNext()) add(c.getString(0)) }
            }
        } - setOf("android_metadata", "sqlite_sequence", "room_master_table", "settings") // settings goes by keys

        assertEquals(
            tables.sorted(),
            (BackupParts.TABLES_TABLES + BackupParts.SETTINGS_TABLES + BackupParts.RUNTIME_TABLES).sorted(),
        )
    }
}
