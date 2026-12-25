package com.bydmate.app.data.automation

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.bydmate.app.data.local.database.AppDatabase
import com.bydmate.app.data.local.entity.ActionDef
import com.bydmate.app.data.local.entity.RuleEntity
import com.bydmate.app.data.local.entity.TriggerDef
import com.bydmate.app.data.remote.diParsData
import com.bydmate.app.data.repository.PlaceRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** «Стоим (P) ≥ 10 мин» through the engine: a drive the rule slept through still ends the stop (audit of 2.1.4). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ParkedRuleTest {

    private val ctx = ApplicationProvider.getApplicationContext<Context>()
    private val dispatcher = mockk<ActionDispatcher>(relaxed = true) {
        coEvery { dispatch(any(), any()) } returns DispatchResult(true)
    }
    private lateinit var db: AppDatabase
    private lateinit var engine: AutomationEngine
    private var now = 1_800_000_000_000L

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).allowMainThreadQueries().build()
        engine = AutomationEngine(
            ruleDao = db.ruleDao(),
            ruleLogDao = db.ruleLogDao(),
            actionDispatcher = dispatcher,
            placeRepository = mockk<PlaceRepository> { coEvery { getAllSnapshot() } returns emptyList() },
            networkAvailableMonitor = mockk<NetworkAvailableMonitor> {
                every { lastAvailableAt } returns 0L
                every { probePending } returns false
            },
            context = ctx,
            appStrings = com.bydmate.app.util.AppStrings(ctx),
        ).apply { nowMs = { now } }
    }

    @After fun tearDown() {
        // The engine still reading the rules throws in the background once the database is closed.
        runBlocking { engine.scope.coroutineContext.job.cancelAndJoin() }
        db.close()
    }

    private suspend fun parked(atMin: Int) = tick(atMin, gear = 1, speed = 0)

    private suspend fun tick(atMin: Int, gear: Int, speed: Int) {
        now = 1_800_000_000_000L + atMin * 60_000L
        engine.evaluate(diParsData(gear = gear, speed = speed), null)
    }

    private suspend fun rule(): Long = db.ruleDao().insert(
        RuleEntity(
            name = "parked",
            triggers = TriggerDef.listToJson(listOf(TriggerDef("ParkedMin", "", ">=", "10", "parked"))),
            actions = ActionDef.listToJson(listOf(ActionDef("notify", "n", "notification"))),
            cooldownSeconds = 0,
        ),
    )

    @Test fun `it fires once the car has stood ten minutes`() = runBlocking {
        rule()
        parked(0)
        parked(9)
        coVerify(exactly = 0) { dispatcher.dispatch(any(), any()) }

        parked(10)
        parked(11)

        coVerify(timeout = 2_000, exactly = 1) { dispatcher.dispatch(any(), any()) }
    }

    @Test fun `a drive while the rule was off starts the count over`() = runBlocking {
        val id = rule()
        parked(0)
        db.ruleDao().setEnabled(id, false)
        tick(5, gear = 4, speed = 40)
        db.ruleDao().setEnabled(id, true)

        // Parked again at 11: counted from 0, the rule would find itself already true and never fire this stop.
        parked(11)
        parked(21)

        coVerify(timeout = 2_000, exactly = 1) { dispatcher.dispatch(any(), any()) }
    }
}
