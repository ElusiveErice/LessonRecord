package com.ark.lessonrecord.ui.navigation

sealed class Route(val route: String) {
    // 底部导航三个一级页面
    object LessonRecordList : Route("lesson_record_list")
    object PaymentRecordList : Route("payment_record_list")
    object Settings : Route("settings_page")

    // 二级页面（无底部导航）
    object LessonRecordEdit : Route("lesson_edit/{lessonId}")
    object LessonRecordAdd : Route("lesson_add")
    object PaymentRecordAdd : Route("payment_add")
    object StudentDetail : Route("student_detail/{studentId}")
    object StudentManage : Route("student_manage")
    object TeacherManage : Route("teacher_manage")
    object StudentAdd : Route("student_add")
    object TeacherAdd : Route("teacher_add")
    object Statistics : Route("statistics_page")
    object Export : Route("export_page")

    companion object {
        // 构造跳转完整路由字符串
        fun lessonEdit(lessonId: Long): String {
            return "lesson_edit/$lessonId"
        }

        // 构造学生详情页路由
        fun studentDetail(studentId: Long): String {
            return "student_detail/$studentId"
        }
    }
}