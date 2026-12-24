package com.bydmate.app.ui.home.graphite

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.bydmate.app.data.automation.ActionDispatcher
import com.bydmate.app.data.automation.DispatchResult
import com.bydmate.app.data.vehicle.HelperClient
import com.bydmate.app.ui.automation.LevelFamily
import com.bydmate.app.ui.design.GrSeats
import com.bydmate.app.ui.design.GraphiteLookState
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The «Климат» buttons between a read of the car and the driver's tap (audit of 2.1.4). */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ClimateReadTest {

    private val ctx = ApplicationProvider.getApplicationContext<Context>()
    private val main = StandardTestDispatcher()
    private val helper = mockk<HelperClient>()
    private val dispatcher = mockk<ActionDispatcher> {
        coEvery { dispatch(any(), any()) } returns DispatchResult(true)
    }

    @Before fun setUp() = Dispatchers.setMain(main)

    @After fun tearDown() {
        GraphiteLookState.selectSeats(ctx, GrSeats.HEAT)
        Dispatchers.resetMain()
    }

    @Test
    fun `a read that began before a tap does not undo the tap`() = runTest(main) {
        val reading = CompletableDeferred<Unit>()
        val car = CompletableDeferred<Long?>()
        coEvery { helper.read(any(), any(), any()) } coAnswers { reading.complete(Unit); car.await() }
        coEvery { dispatcher.frontSeatLevel(any(), any(), any()) } returns 0
        val vm = GraphiteClimateViewModel(dispatcher, helper, ctx)
        backgroundScope.launch { vm.poll() }
        reading.await()

        vm.cycleSeat(0)
        car.complete(1L)
        runCurrent()

        assertEquals(SEAT_LEVELS, vm.state.value.seats.of(GrSeats.HEAT, 0))
    }

    @Test
    fun `heat levels read before the switch to ventilation are not ventilation levels`() = runTest(main) {
        coEvery { helper.read(any(), any(), any()) } returns null
        coEvery { dispatcher.frontSeatLevel(any(), any(), any()) } returns 2
        val vm = GraphiteClimateViewModel(dispatcher, helper, ctx)
        backgroundScope.launch { vm.poll() }
        vm.state.first { it.seats.of(GrSeats.HEAT, 0) == 2 }

        GraphiteLookState.selectSeats(ctx, GrSeats.VENT)
        vm.cycleSeat(0)
        runCurrent()

        coVerify(exactly = 1) { dispatcher.dispatch(match { it.command == LevelFamily.SEAT_VENT_DRIVER.command(SEAT_LEVELS) }, any()) }
    }
}
