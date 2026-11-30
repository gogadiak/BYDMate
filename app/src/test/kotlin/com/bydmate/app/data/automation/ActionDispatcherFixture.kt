package com.bydmate.app.data.automation

import android.content.Context
import com.bydmate.app.data.vehicle.HelperClient
import com.bydmate.app.data.vehicle.VehicleApi
import com.bydmate.app.util.AppStrings
import io.mockk.mockk

/**
 * Builds [ActionDispatcher] for tests: every collaborator defaults to a relaxed mock,
 * a test passes by name only the ones it stubs, verifies or wants real or strict.
 */
fun testDispatcher(
    vehicleApi: VehicleApi = mockk(relaxed = true),
    helper: HelperClient = mockk(relaxed = true),
    context: Context = mockk(relaxed = true),
    appStrings: AppStrings = mockk(relaxed = true),
) = ActionDispatcher(vehicleApi, helper, context, appStrings)
