package com.toeicspace.android.core.ui

/**
 * Test tags shared by the app and the Maestro flows in `maestro/`. Change a value here and in the
 * flows together: Maestro finds these as `id:` because MainActivity turns on testTagsAsResourceId.
 */
object TestTags {
    const val SIGN_IN_EMAIL = "sign_in_email"
    const val SIGN_IN_PASSWORD = "sign_in_password"

    const val SIGN_UP_FULL_NAME = "sign_up_full_name"
    const val SIGN_UP_EMAIL = "sign_up_email"
    const val SIGN_UP_PHONE = "sign_up_phone"
    const val SIGN_UP_PASSWORD = "sign_up_password"
    const val SIGN_UP_CONFIRM_PASSWORD = "sign_up_confirm_password"

    const val PROFILE_FULL_NAME = "profile_full_name"
    const val PROFILE_PHONE = "profile_phone"
    const val PROFILE_BIOGRAPHY = "profile_biography"
    const val TEACHER_APPLICATION_ENTRY = "teacher_application_entry"
    const val TEACHER_APPLICATION_STATEMENT = "teacher_application_statement"
    const val TEACHER_APPLICATION_SUBMIT = "teacher_application_submit"

    const val SEARCH_FIELD = "search_field"
    const val SEARCH_TOGGLE = "search_toggle"
    const val SCROLL_TO_TOP = "scroll_to_top"

    const val COURSE_SEARCH = "course_search"
    const val COURSE_FILTER = "course_filter"
    const val COURSE_ENROLL = "course_enroll"
    const val COURSE_ENROLL_CONFIRM = "course_enroll_confirm"
    const val COURSE_ENROLL_CONFIRM_BUTTON = "course_enroll_confirm_button"
    const val COURSE_SOLD_OUT_DIALOG = "course_sold_out_dialog"

    const val MY_COURSES_ENTRY = "my_courses_entry"
    const val MY_COURSES_ITEM = "my_courses_item"

    const val LESSON_PLAYER = "lesson_player"
    const val LESSON_PREVIOUS = "lesson_previous"
    const val LESSON_NEXT = "lesson_next"

    // Practice hub and bilingual news (G-1)
    const val PRACTICE_NEWS = "practice_news"
    const val NEWS_SEARCH = "news_search"
    const val NEWS_LIST_STYLE = "news_list_style"
    const val NEWS_MODE_SWITCH = "news_mode_switch"
    const val NEWS_ARTICLE_END = "news_article_end"
    const val NEWS_WORD_SHEET = "news_word_sheet"
    const val NEWS_SPEAK = "news_speak"
    const val NEWS_DICTATION_OPEN = "news_dictation_open"
    const val NEWS_DICTATION_INPUT = "news_dictation_input"

    // Shared UI states (core/ui/components/*State.kt)
    const val STATE_LOADING = "state_loading"
    const val STATE_EMPTY = "state_empty"
    const val STATE_ERROR = "state_error"
    const val STATE_COMING_SOON = "state_coming_soon"
    const val STATE_SIGN_IN_REQUIRED = "state_sign_in_required"
    const val STATE_OFFLINE_BANNER = "state_offline_banner"
    const val STATE_ACTION = "state_action"
    const val STATE_ACTION_RETRY = "state_action_retry"
    const val STATE_ACTION_SIGN_UP = "state_action_sign_up"
    const val STATE_ACTION_SIGN_IN = "state_action_sign_in"

    // Vocabulary (PBL-124, PBL-125)
    const val VOCAB_STUDY_FLASHCARDS = "vocab_study_flashcards"
    const val VOCAB_FLASHCARD = "vocab_flashcard"
    const val VOCAB_FLASHCARD_NEXT = "vocab_flashcard_next"
    const val VOCAB_REVIEW_START = "vocab_review_start"
    const val VOCAB_REVIEW_OPTION = "vocab_review_option"
    const val VOCAB_RECALL_FIELD = "vocab_recall_field"
    const val LIBRARY_WORD = "library_word"
    const val LIBRARY_SAVE = "library_save"
    const val OVERVIEW_SESSION = "overview_session"
    const val ASSIGNMENT_CARD = "assignment_card"
    const val ASSIGNMENT_ACTION = "assignment_action"
    const val MATERIAL_CARD = "material_card"
    const val RESULT_CARD = "result_card"
    const val POST_WRITE = "post_write"
    const val POST_SHOW_NEW = "post_show_new"
    const val POST_REPLY_FIELD = "post_reply_field"
    const val POST_CONTENT_FIELD = "post_content_field"
    const val NOTIFICATION_CARD = "notification_card"
    const val NOTIFICATION_MARK_ALL = "notification_mark_all"
    const val VIDEO_PLAYER = "video_player"
    const val VIDEO_TRANSCRIPT = "video_transcript"
    const val VIDEO_EXERCISE = "video_exercise"
    const val VIDEO_CARD = "video_card"
    const val VIDEO_LINK_FIELD = "video_link_field"
}
