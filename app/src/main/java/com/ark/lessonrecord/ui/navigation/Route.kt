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
    object PaymentRecordEdit : Route("payment_edit/{paymentId}")
    object StudentDetail : Route("student_detail/{studentId}")
    object StudentManage : Route("student_manage")
    object StudentTrash : Route("student_trash")
    object TeacherManage : Route("teacher_manage")
    object TeacherTrash : Route("teacher_trash")
    object TeacherDetail : Route("teacher_detail/{teacherId}")
    object StudentAdd : Route("student_add")
    object TeacherAdd : Route("teacher_add")
    object StudentEdit : Route("student_edit/{studentId}")
    object TeacherEdit : Route("teacher_edit/{teacherId}")
    object Statistics : Route("statistics_page")
    object Export : Route("export_page")
    object Backup : Route("backup_page")
    object Reminder : Route("reminder_page")

    companion object {
        // 构造跳转完整路由字符串
        fun lessonEdit(lessonId: Long): String {
            return "lesson_edit/$lessonId"
        }

        // 构造缴费记录编辑页路由
        fun paymentEdit(paymentId: Long): String {
            return "payment_edit/$paymentId"
        }

        // 构造学生详情页路由
        fun studentDetail(studentId: Long): String {
            return "student_detail/$studentId"
        }

        // 构造教师详情页路由
        fun teacherDetail(teacherId: Long): String {
            return "teacher_detail/$teacherId"
        }

        // 构造学生编辑页路由
        fun studentEdit(studentId: Long): String {
            return "student_edit/$studentId"
        }

        // 构造教师编辑页路由
        fun teacherEdit(teacherId: Long): String {
            return "teacher_edit/$teacherId"
        }
    }
}