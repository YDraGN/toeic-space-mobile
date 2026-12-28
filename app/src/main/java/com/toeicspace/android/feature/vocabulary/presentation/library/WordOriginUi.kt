package com.toeicspace.android.feature.vocabulary.presentation.library

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.feature.vocabulary.domain.WordOrigin

/** The sections carry the name, icon and color of the game their words come from. */
@get:StringRes
internal val WordOrigin.titleRes: Int
    get() =
        when (this) {
            WordOrigin.VOCABULARY -> R.string.game_title_vocabulary
            WordOrigin.NEWS -> R.string.game_title_news
            WordOrigin.VIDEO -> R.string.game_title_video
            WordOrigin.DICTATION -> R.string.game_title_dictation
            WordOrigin.GRAMMAR -> R.string.game_title_grammar
            WordOrigin.CUSTOM -> R.string.library_title_custom_words
        }

@get:DrawableRes
internal val WordOrigin.iconRes: Int
    get() =
        when (this) {
            WordOrigin.VOCABULARY -> R.drawable.ic_vocabulary
            WordOrigin.NEWS -> R.drawable.ic_newspaper
            WordOrigin.VIDEO -> R.drawable.ic_video
            WordOrigin.DICTATION -> R.drawable.ic_headphones
            WordOrigin.GRAMMAR -> R.drawable.ic_pencil
            WordOrigin.CUSTOM -> R.drawable.ic_plus
        }

internal val WordOrigin.tone: TagTone
    @Composable @ReadOnlyComposable
    get() =
        when (this) {
            WordOrigin.VOCABULARY -> MintTone
            WordOrigin.NEWS -> PeachTone
            WordOrigin.VIDEO -> BlushTone
            WordOrigin.DICTATION -> SkyTone
            WordOrigin.GRAMMAR -> LilacTone
            WordOrigin.CUSTOM -> SkyTone
        }
