package com.ark.lessonrecord.ui.navigation

sealed class Route(val route: String) {
    object LessonRecordList : Route("lesson_record_list")
    object PaymentRecordList : Route("payment_record_list")
    object Manage : Route("manage_page")
}