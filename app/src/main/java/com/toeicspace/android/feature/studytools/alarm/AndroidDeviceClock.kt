package com.toeicspace.android.feature.studytools.alarm

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import com.toeicspace.android.feature.studytools.domain.DeviceClock
import com.toeicspace.android.feature.studytools.domain.DeviceTime
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

internal class AndroidDeviceClock
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : DeviceClock {
        // The process never outlives a boot.
        private val bootCount by lazy {
            Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
        }

        override fun now() =
            DeviceTime(
                wallMillis = System.currentTimeMillis(),
                elapsedMillis = SystemClock.elapsedRealtime(),
                bootCount = bootCount,
            )
    }
