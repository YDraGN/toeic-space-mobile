package com.toeicspace.android.core.model

/** Which look the learner picked. [LIGHT] is the default until every screen has a dark version. */
enum class ThemePreference {
    LIGHT,
    DARK,

    /** Follows the device setting. */
    SYSTEM,
}
