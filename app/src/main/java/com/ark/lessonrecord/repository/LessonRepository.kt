package com.ark.lessonrecord.repository

import com.ark.lessonrecord.db.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * 数据仓库层，统一封装数据库操作
 */
class LessonRepository(
    private val studentDao: StudentDao,
    private val teacherDao: TeacherDao,
    private val lessonRecordDao: LessonRecordDao,
    private val paymentRecordDao: PaymentRecordDao,
    private val maintenanceDao: MaintenanceDao
) {
    // ====================== 学生 ======================
    /**
     * 正常学生列表（过滤软删除）
     */
    val allActiveStudents: Flow<List<Student>> = studentDao.getAllActiveStudent()

    /**
     * 全部学生（含软删除）
     */
    val allStudentIncludeDeleted: Flow<List<Student>> = studentDao.getAllStudentIncludeDeleted()

    /**
     * 所有学生的剩余课时
     */
    val studentLessonStats: Flow<List<StudentLessonStat>> = studentDao.getStudentLessonStats()

    /**
     * 根据id查询学生
     */
    fun getStudentById(id: Long): Flow<Student?> = studentDao.getStudentById(id)

    /**
     * 添加学生
     */
    suspend fun addStudent(student: Student) = studentDao.insert(student)

    /**
     * 更新学生
     */
    suspend fun updateStudent(student: Student) = studentDao.update(student)

    /**
     * 软删除学生
     */
    suspend fun softDeleteStudent(studentId: Long) = studentDao.softDeleteStudent(studentId)

    /**
     * 恢复学生
     */
    suspend fun restoreStudent(studentId: Long) = studentDao.restoreStudent(studentId)

    /**
     * 物理删除学生
     */
    suspend fun physicalDeleteStudent(student: Student) = studentDao.physicalDeleteStudent(student)

    // ====================== 教师 ======================
    /**
     * 正常教师列表（过滤软删除）
     */
    val allActiveTeachers: Flow<List<Teacher>> = teacherDao.getAllActiveTeacher()

    /**
     * 全部教师（含软删除）
     */
    val allTeacherIncludeDeleted: Flow<List<Teacher>> = teacherDao.getAllTeacherIncludeDeleted()

    /**
     * 所有教师的累计上课课时
     */
    val teacherLessonStats: Flow<List<TeacherLessonStat>> = teacherDao.getTeacherLessonStats()

    /**
     * 根据id查询教师
     */
    fun getTeacherById(id: Long): Flow<Teacher?> = teacherDao.getTeacherById(id)

    /**
     * 添加教师
     */
    suspend fun addTeacher(teacher: Teacher) = teacherDao.insert(teacher)

    /**
     * 更新教师
     */
    suspend fun updateTeacher(teacher: Teacher) = teacherDao.update(teacher)

    /**
     * 软删除教师
     */
    suspend fun softDeleteTeacher(teacherId: Long) = teacherDao.softDeleteTeacher(teacherId)

    /**
     * 恢复教师
     */
    suspend fun restoreTeacher(teacherId: Long) = teacherDao.restoreTeacher(teacherId)

    /**
     * 物理删除教师
     */
    suspend fun physicalDeleteTeacher(teacher: Teacher) = teacherDao.physicalDeleteTeacher(teacher)

    // ====================== 上课记录 ======================
    /**
     * 全部上课记录
     */
    val allLessons: Flow<List<LessonRecord>> = lessonRecordDao.getAllRecords()

    /**
     * 根据id查询单条上课记录
     */
    fun getLessonById(id: Long): Flow<LessonRecord?> = lessonRecordDao.getRecordById(id)

    /**
     * 查询指定学生上课记录
     */
    fun getLessonsByStudent(sid: Long): Flow<List<LessonRecord>> = lessonRecordDao.getRecordsByStudent(sid)

    /**
     * 查询指定教师上课记录
     */
    fun getLessonsByTeacher(tid: Long): Flow<List<LessonRecord>> = lessonRecordDao.getRecordsByTeacher(tid)

    /**
     * 时间段查询上课记录
     */
    fun getLessonsByTimeRange(start: Long, end: Long): Flow<List<LessonRecord>> = lessonRecordDao.getRecordsByRange(start, end)

    /**
     * 新增上课记录
     */
    suspend fun addLesson(record: LessonRecord) = lessonRecordDao.insert(record)

    /**
     * 修改上课记录
     */
    suspend fun updateLesson(record: LessonRecord) = lessonRecordDao.update(record)

    /**
     * 删除上课记录
     */
    suspend fun deleteLesson(record: LessonRecord) = lessonRecordDao.deleteRecord(record)

    /**
     * 获取学生累计消耗课时
     */
    fun getSumConsumeLesson(sid: Long): Flow<Float?> = lessonRecordDao.sumConsumeLessonByStudent(sid)

    // ====================== 缴费记录 ======================
    /**
     * 全部缴费记录
     */
    val allPayments: Flow<List<PaymentRecord>> = paymentRecordDao.getAllPayments()

    /**
     * 根据id查询单条缴费记录
     */
    fun getPaymentById(id: Long): Flow<PaymentRecord?> = paymentRecordDao.getPaymentById(id)

    /**
     * 查询指定学生缴费记录
     */
    fun getPaymentsByStudent(sid: Long): Flow<List<PaymentRecord>> = paymentRecordDao.getPaymentsByStudent(sid)

    /**
     * 时间段查询缴费记录
     */
    fun getPaymentsByTimeRange(start: Long, end: Long): Flow<List<PaymentRecord>> = paymentRecordDao.getPaymentsByRange(start, end)

    /**
     * 新增缴费记录
     */
    suspend fun addPayment(payment: PaymentRecord) = paymentRecordDao.insert(payment)

    /**
     * 修改缴费记录
     */
    suspend fun updatePayment(payment: PaymentRecord) = paymentRecordDao.update(payment)

    /**
     * 删除缴费记录
     */
    suspend fun deletePayment(payment: PaymentRecord) = paymentRecordDao.deletePayment(payment)

    /**
     * 获取学生累计缴费课时
     */
    fun getSumPayLesson(sid: Long): Flow<Float?> = paymentRecordDao.sumPayLessonByStudent(sid)

    // ====================== 数据清理 ======================
    /** 清空全部上课记录 */
    suspend fun clearLessons() = maintenanceDao.clearLessons()

    /** 清空全部缴费记录 */
    suspend fun clearPayments() = maintenanceDao.clearPayments()

    /** 清空全部数据（记录 + 学生 + 教师） */
    suspend fun clearAllData() = maintenanceDao.clearAll()

    // ====================== 课时统计组合：缴费、消耗、剩余 ======================
    /**
     * 组合流：一次性拿到【累计缴费、累计消耗、剩余课时】
     * 剩余课时 = 累计缴费 - 累计消耗
     * 空值自动转为0
     */
    fun getStudentLessonStat(sid: Long): Flow<Triple<Float, Float, Float>> {
        return combine(
            getSumPayLesson(sid),
            getSumConsumeLesson(sid)
        ) { sumPay, sumConsume ->
            val pay = sumPay ?: 0f
            val consume = sumConsume ?: 0f
            val remain = pay - consume
            Triple(pay, consume, remain)
        }
    }
}