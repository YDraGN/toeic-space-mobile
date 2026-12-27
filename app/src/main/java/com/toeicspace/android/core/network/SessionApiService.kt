package com.toeicspace.android.core.network

import com.toeicspace.android.core.network.model.AuthResponseDto
import com.toeicspace.android.core.network.model.DeviceTokenRequestDto
import com.toeicspace.android.core.network.model.RefreshTokenRequestDto
import retrofit2.http.Body
import retrofit2.http.HTTP
import retrofit2.http.Header
import retrofit2.http.POST

/** Session endpoints, called on a client without the auth interceptor so a refresh never recurses. */
interface SessionApiService {
    @PublicEndpoint
    @POST("identity/api/auth/refresh")
    suspend fun refresh(
        @Body body: RefreshTokenRequestDto,
    ): AuthResponseDto

    @PublicEndpoint
    @POST("identity/api/auth/logout")
    suspend fun logout(
        @Body body: RefreshTokenRequestDto,
    )

    /**
     * Stops push notifications for the account signing out. It runs after the session is gone from
     * this device, so it brings its own [authorization].
     */
    @PublicEndpoint
    @HTTP(method = "DELETE", path = DEVICES_PATH, hasBody = true)
    suspend fun unregisterDevice(
        @Header(AUTHORIZATION_HEADER) authorization: String,
        @Body body: DeviceTokenRequestDto,
    )
}
