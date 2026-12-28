package com.toeicspace.android.feature.auth.presentation.common

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.auth.domain.PasswordRule

private val MarkSize = 16.dp
private const val COLUMNS = 2

/** The [rules] a new password has to meet, each ticked as soon as [password] meets it. */
@Composable
internal fun PasswordRules(
    password: String,
    rules: List<PasswordRule>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(LocalToeicColors.current.tint, MaterialTheme.shapes.small)
                .padding(Spacing.smd),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        rules.chunked(COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                row.forEach { rule ->
                    RuleRow(rule, isMet = rule.isMetBy(password), Modifier.weight(1f))
                }
                if (row.size < COLUMNS) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun RuleRow(
    rule: PasswordRule,
    isMet: Boolean,
    modifier: Modifier,
) {
    val color = if (isMet) MintTone.content else InkSoft
    val state =
        stringResource(if (isMet) R.string.auth_cd_rule_met else R.string.auth_cd_rule_not_met)
    Row(
        modifier = modifier.semantics(mergeDescendants = true) { stateDescription = state },
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(if (isMet) R.drawable.ic_check else R.drawable.ic_minus),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(MarkSize),
        )
        Text(text = stringResource(rule.labelRes), style = AppTextStyles.Caption, color = color)
    }
}

@get:StringRes
private val PasswordRule.labelRes: Int
    get() =
        when (this) {
            PasswordRule.LENGTH -> R.string.auth_rule_length
            PasswordRule.UPPERCASE -> R.string.auth_rule_uppercase
            PasswordRule.DIGIT -> R.string.auth_rule_digit
            PasswordRule.SPECIAL -> R.string.auth_rule_special
        }

@ThemePreviews
@Composable
private fun PasswordRulesPreview() {
    PreviewTheme { PasswordRules(password = "Abcdefg1", rules = PasswordRule.entries) }
}
