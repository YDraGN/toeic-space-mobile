package com.toeicspace.android.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.toeicspace.android.R

/** Headings, big numbers and prices: round and heavy, the voice of the game style. */
val Baloo2 =
    FontFamily(
        Font(R.font.baloo_2_bold, FontWeight.Bold),
        Font(R.font.baloo_2_extra_bold, FontWeight.ExtraBold),
    )

/** Body of a news article in the classic reading style. */
val Lora =
    FontFamily(
        Font(R.font.lora_regular, FontWeight.Normal),
        Font(R.font.lora_italic, FontWeight.Normal, FontStyle.Italic),
        Font(R.font.lora_bold, FontWeight.Bold),
    )
val PlayfairDisplay = FontFamily(Font(R.font.playfair_display_semibold, FontWeight.SemiBold))

val BeVietnamPro =
    FontFamily(
        Font(R.font.be_vietnam_pro, FontWeight.Normal),
        Font(R.font.be_vietnam_pro_italic, FontWeight.Normal, FontStyle.Italic),
        Font(R.font.be_vietnam_pro_medium, FontWeight.Medium),
        Font(R.font.be_vietnam_pro_bold, FontWeight.Bold),
    )

/**
 * Every Material style is set: one left out falls back to the device's own font. No style adds
 * letter spacing, which pulls Vietnamese words apart.
 */
val ToeicSpaceTypography =
    Typography(
        displayLarge =
            TextStyle(
                fontFamily = Baloo2,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 36.sp,
                lineHeight = 44.sp,
            ),
        displayMedium =
            TextStyle(
                fontFamily = Baloo2,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 32.sp,
                lineHeight = 40.sp,
            ),
        displaySmall =
            TextStyle(
                fontFamily = Baloo2,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 28.sp,
                lineHeight = 36.sp,
            ),
        headlineLarge =
            TextStyle(
                fontFamily = Baloo2,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 26.sp,
                lineHeight = 34.sp,
            ),
        headlineMedium =
            TextStyle(
                fontFamily = Baloo2,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 24.sp,
                lineHeight = 32.sp,
            ),
        headlineSmall =
            TextStyle(
                fontFamily = Baloo2,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                lineHeight = 26.sp,
            ),
        titleLarge =
            TextStyle(
                fontFamily = Baloo2,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                lineHeight = 26.sp,
            ),
        titleMedium =
            TextStyle(
                fontFamily = BeVietnamPro,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                lineHeight = 24.sp,
            ),
        titleSmall =
            TextStyle(
                fontFamily = BeVietnamPro,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                lineHeight = 20.sp,
            ),
        bodyLarge =
            TextStyle(
                fontFamily = BeVietnamPro,
                fontWeight = FontWeight.Normal,
                fontSize = 18.sp,
                lineHeight = 28.sp,
            ),
        bodyMedium =
            TextStyle(
                fontFamily = BeVietnamPro,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 26.sp,
            ),
        bodySmall =
            TextStyle(
                fontFamily = BeVietnamPro,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                lineHeight = 24.sp,
            ),
        labelLarge =
            TextStyle(
                fontFamily = BeVietnamPro,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                lineHeight = 24.sp,
            ),
        labelMedium =
            TextStyle(
                fontFamily = BeVietnamPro,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            ),
        labelSmall =
            TextStyle(
                fontFamily = BeVietnamPro,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                lineHeight = 16.sp,
            ),
    )

// Style riêng ngoài các slot chuẩn M3, dùng trực tiếp qua AppTextStyles.xxx khi cần
object AppTextStyles {
    /** Title of a tab, over its scene. */
    val ScreenTitle =
        TextStyle(
            fontFamily = Baloo2,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 32.sp,
            lineHeight = 38.sp,
        )

    /** Title of a page opened from a tab, beside the back button. */
    val PageTitle =
        TextStyle(
            fontFamily = Baloo2,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 22.sp,
            lineHeight = 28.sp,
        )

    val KickerLabel =
        TextStyle(
            fontFamily = Baloo2,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        )

    /** One letter of a word the learner spells out, in a slot of its own. */
    val SlotLetter =
        TextStyle(
            fontFamily = BeVietnamPro,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 28.sp,
        )

    /** A translation under an English line of `bodyMedium`: italic and a step smaller. */
    val Translation =
        TextStyle(
            fontFamily = BeVietnamPro,
            fontWeight = FontWeight.Normal,
            fontStyle = FontStyle.Italic,
            fontSize = 14.sp,
            lineHeight = 22.sp,
        )

    /** A translation that stands on its own, as the only hint of a dictation sentence. */
    val TranslationLarge =
        TextStyle(
            fontFamily = BeVietnamPro,
            fontWeight = FontWeight.Normal,
            fontStyle = FontStyle.Italic,
            fontSize = 16.sp,
            lineHeight = 24.sp,
        )

    /** The same under a line that is itself small, such as an example of a word (14sp). */
    val TranslationSmall =
        TextStyle(
            fontFamily = BeVietnamPro,
            fontWeight = FontWeight.Normal,
            fontStyle = FontStyle.Italic,
            fontSize = 13.sp,
            lineHeight = 20.sp,
        )

    val Caption =
        TextStyle(
            fontFamily = BeVietnamPro,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        )

    /** Hint or error under a form field: a step below the 13sp floating label, as in Material. */
    val HelperText =
        TextStyle(
            fontFamily = BeVietnamPro,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
        )

    /** A price on a course card: large and bold, the first number a learner looks for. */
    val Price =
        TextStyle(
            fontFamily = Baloo2,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp,
            lineHeight = 26.sp,
        )

    /** The price on the course detail enroll bar. */
    val PriceLarge =
        TextStyle(
            fontFamily = Baloo2,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 26.sp,
            lineHeight = 32.sp,
        )

    /*
     * Reading pages (course detail) run a step smaller than the tabs, so long text and the colored
     * badges do not crowd each other.
     */

    /** Course name at the top of its detail page; [CourseTitleLarge] on tablets. */
    val CourseTitle =
        TextStyle(
            fontFamily = Baloo2,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 18.sp,
            lineHeight = 24.sp,
        )
    val CourseTitleLarge =
        TextStyle(
            fontFamily = Baloo2,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 22.sp,
            lineHeight = 28.sp,
        )

    /** Card headings on a reading page ("Giới thiệu", "Giáo trình"). */
    val SectionTitle =
        TextStyle(
            fontFamily = Baloo2,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp,
            lineHeight = 22.sp,
        )

    /** Paragraphs and list items on a reading page. */
    val ReadingBody =
        TextStyle(
            fontFamily = BeVietnamPro,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 22.sp,
        )

    /** One line of a list the learner scans, such as a lesson title. */
    val ListItemTitle =
        TextStyle(
            fontFamily = BeVietnamPro,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )

    /** The price on the phone's enroll bar: one step below [PriceLarge] so the button still fits. */
    val PriceBar =
        TextStyle(
            fontFamily = Baloo2,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 24.sp,
            lineHeight = 30.sp,
        )

    /** The big day count on streak cards. */
    val StreakCount =
        TextStyle(
            fontFamily = Baloo2,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 46.sp,
            lineHeight = 50.sp,
        )
}
