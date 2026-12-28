package com.toeicspace.android.core.network.model

import kotlinx.serialization.Serializable

@Serializable
data class DeviceTokenRequestDto(
    val token: String,
)
