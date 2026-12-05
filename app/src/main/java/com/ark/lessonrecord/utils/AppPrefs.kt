package com.ark.lessonrecord.utils

import android.content.Context

/**
 * 应用内的轻量偏好设置（提醒阈值、表单默认值、深色模式），用 SharedPreferences 存，读写都很轻
 */
object AppPrefs {

    private const val NAME = "lesson_prefs"
    private const val KEY_LOW_BALANCE = "low_balance_threshold"
    private const val KEY_IDLE_DAYS = "idle_days"
    private const val KEY_DEFAULT_LESSON_COUNT = "default_lesson_count"
    private const val KEY_DEFAULT_SUBJECT = "default_subject"
    private const val KEY_DARK_MODE = "dark_mode"

    /** 剩余课时不足的默认阈值 */
    const val DEFAULT_LOW_BALANCE = 2f

    /** 多久没上课算「久未上课」的默认天数 */
    const val DEFAULT_IDLE_DAYS = 14

    /** 新增上课记录时默认填的课时数 */
    const val DEFAULT_LESSON_COUNT = 1f

    /** 深色模式：跟随系统 */
    const val DARK_MODE_SYSTEM = 0

    /** 深色模式：始终深色 */
    const val DARK_MODE_DARK = 1

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    /** 课时不足阈值：剩余课时 ≤ 该值就提醒 */
    fun lowBalanceThreshold(context: Context): Float =
        prefs(context).getFloat(KEY_LOW_BALANCE, DEFAULT_LOW_BALANCE)

    fun setLowBalanceThreshold(context: Context, value: Float) {
        prefs(context).edit().putFloat(KEY_LOW_BALANCE, value).apply()
    }

    /** 久未上课天数 */
    fun idleDays(context: Context): Int =
        prefs(context).getInt(KEY_IDLE_DAYS, DEFAULT_IDLE_DAYS)

    fun setIdleDays(context: Context, value: Int) {
        prefs(context).edit().putInt(KEY_IDLE_DAYS, value).apply()
    }

    /** 新增上课记录默认课时 */
    fun defaultLessonCount(context: Context): Float =
        prefs(context).getFloat(KEY_DEFAULT_LESSON_COUNT, DEFAULT_LESSON_COUNT)

    fun setDefaultLessonCount(context: Context, value: Float) {
        prefs(context).edit().putFloat(KEY_DEFAULT_LESSON_COUNT, value).apply()
    }

    /** 新增上课记录默认科目，null 表示不预填 */
    fun defaultSubject(context: Context): String? =
        prefs(context).getString(KEY_DEFAULT_SUBJECT, null)?.takeIf { it.isNotBlank() }

    fun setDefaultSubject(context: Context, value: String?) {
        prefs(context).edit().apply {
            if (value.isNullOrBlank()) remove(KEY_DEFAULT_SUBJECT) else putString(KEY_DEFAULT_SUBJECT, value)
        }.apply()
    }

    /** 深色模式：DARK_MODE_SYSTEM / DARK_MODE_DARK */
    fun darkMode(context: Context): Int =
        prefs(context).getInt(KEY_DARK_MODE, DARK_MODE_SYSTEM)

    fun setDarkMode(context: Context, value: Int) {
        prefs(context).edit().putInt(KEY_DARK_MODE, value).apply()
    }
}