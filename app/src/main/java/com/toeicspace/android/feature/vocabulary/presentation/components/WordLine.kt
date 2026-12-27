package com.toeicspace.android.feature.vocabulary.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.components.ToneLabel
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.Spacing

/**
 * One word of a list: the word with its sound, the meaning and [labels] below, then a key to hear
 * it and any [actions].
 */
@Composable
internal fun WordLine(
    headword: String,
    phonetic: String?,
    meaning: String,
    onSpeak: () -> Unit,
    modifier: Modifier = Modifier,
    labels: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = LocalToeicColors.current
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Spacing.space2),
        ) {
            Text(
                text =
                    buildAnnotatedString {
                        append(headword)
                        if (!phonetic.isNullOrBlank()) {
                            val sound =
                                SpanStyle(
                                    fontSize = MaterialTheme.typography.bodySmall.fontSize,
                                    fontWeight = FontWeight.Normal,
                                    color = colors.inkSoft,
                                )
                            withStyle(sound) { append("  $phonetic") }
                        }
                    },
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink,
            )
            Text(
                text = meaning,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSoft,
            )
            labels?.invoke()
        }
        IconButton(onClick = onSpeak) {
            Icon(
                painter = painterResource(R.drawable.ic_volume),
                contentDescription = stringResource(R.string.vocab_cd_play_audio, headword),
                tint = colors.accent,
            )
        }
        actions()
    }
}

@ThemePreviews
@Composable
private fun WordLinePreview() {
    PreviewTheme {
        WordLine(
            headword = "village",
            phonetic = "/ˈvɪlɪdʒ/",
            meaning = "ngôi làng",
            onSpeak = {},
            labels = { ToneLabel(text = "Đã thuộc", tone = MintTone) },
        )
    }
}
