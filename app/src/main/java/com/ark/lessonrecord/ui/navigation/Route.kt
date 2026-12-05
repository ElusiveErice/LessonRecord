package com.ark.lessonrecord.ui.navigation

sealed class Route(val route: String) {
    object LessonRecordList : Route("lesson_record_list")
    object PaymentRecordList : Route("payment_record_list")
    object Manage : Route("manage_page")
    object LessonRecordEdit : Route("lesson_edit/{lessonId}")
    object LessonRecordAdd : Route("lesson_add")
    object PaymentRecordAdd : Route("payment_add")

    companion object {
        // 构造跳转完整路由字符串
        fun lessonEdit(lessonId: Long): String {
            return "lesson_edit/$lessonId"
        }
    }
}