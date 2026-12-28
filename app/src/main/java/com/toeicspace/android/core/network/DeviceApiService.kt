package com.toeicspace.android.core.network

import com.toeicspace.android.core.network.model.DeviceTokenRequestDto
import retrofit2.http.Body
import retrofit2.http.PUT

/** Tells the Notification service which devices the signed-in account uses. */
interface DeviceApiService {
    /** Safe to repeat; a token another account held moves to this one. */
    @PUT(DEVICES_PATH)
    suspend fun register(
        @Body body: DeviceTokenRequestDto,
    )
}

internal const val DEVICES_PATH = "notification/api/v1/devices"
