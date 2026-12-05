package com.ark.lessonrecord.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * 数据库迁移脚本集中放在这里，每次改表结构就新增一个 Migration 并升版本号
 */

/**
 * v1 -> v2
 * 1. payment_record 增加 amount（实收金额）字段，允许为空，老数据保持 null
 * 2. payment_record.studentId 补索引（原来只有外键没有索引，会有全表扫描告警）
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE payment_record ADD COLUMN amount REAL")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_payment_record_studentId " +
                "ON payment_record(studentId)"
        )
    }
}

/**
 * 全部迁移，交给 Room 统一注册
 */
val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)