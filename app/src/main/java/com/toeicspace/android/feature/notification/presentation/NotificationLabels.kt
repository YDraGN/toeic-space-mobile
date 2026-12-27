package com.toeicspace.android.feature.notification.presentation

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.feature.notification.domain.NotificationTopic
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val DAYS_AS_RELATIVE = 7
private val DayFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

@get:DrawableRes
internal val NotificationTopic.iconRes: Int
    get() =
        when (this) {
            NotificationTopic.ASSIGNMENT -> R.drawable.ic_file_text
            NotificationTopic.GRADE -> R.drawable.ic_target
            NotificationTopic.SCHEDULE -> R.drawable.ic_calendar
            NotificationTopic.MEETING -> R.drawable.ic_video
            NotificationTopic.MATERIAL -> R.drawable.ic_paperclip
            NotificationTopic.POST -> R.drawable.ic_message
            NotificationTopic.CLASS -> R.drawable.ic_graduation_cap
            NotificationTopic.EXAM -> R.drawable.ic_practice
            NotificationTopic.COURSE -> R.drawable.ic_book_open
            NotificationTopic.PAYMENT -> R.drawable.ic_ticket_percent
            NotificationTopic.ACCOUNT -> R.drawable.ic_account
            NotificationTopic.OTHER -> R.drawable.ic_bell
        }

internal val NotificationTopic.tone: TagTone
    @Composable @ReadOnlyComposable
    get() =
        when (this) {
            NotificationTopic.ASSIGNMENT, NotificationTopic.EXAM -> SkyTone
            NotificationTopic.GRADE, NotificationTopic.PAYMENT -> MintTone
            NotificationTopic.SCHEDULE, NotificationTopic.MEETING -> LilacTone
            NotificationTopic.POST, NotificationTopic.MATERIAL -> PeachTone
            NotificationTopic.ACCOUNT -> BlushTone
            NotificationTopic.CLASS, NotificationTopic.COURSE, NotificationTopic.OTHER -> SkyTone
        }

/** "Vừa xong", "5 phút trước", … then the date once it is a week old. */
@Composable
internal fun Instant.agoText(now: Instant): String {
    val age = Duration.between(this, now)
    return when {
        age.toMinutes() < 1 -> stringResource(R.string.notification_value_now)
        age.toHours() < 1 -> stringResource(R.string.notification_value_minutes, age.toMinutes())
        age.toDays() < 1 -> stringResource(R.string.notification_value_hours, age.toHours())
        age.toDays() < DAYS_AS_RELATIVE ->
            stringResource(R.string.notification_value_days, age.toDays())
        else -> atZone(ZoneId.systemDefault()).format(DayFormat)
    }
}
