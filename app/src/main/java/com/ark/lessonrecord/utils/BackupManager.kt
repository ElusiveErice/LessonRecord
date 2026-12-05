package com.ark.lessonrecord.utils

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.ark.lessonrecord.db.AppDatabase
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 本地备份与恢复：直接操作 Room 的 .db 文件
 *
 * 备份要点：数据库是 WAL 模式，直接复制主库文件会丢掉 WAL 里还没落盘的数据，
 * 所以优先用 `VACUUM INTO` 生成一份一致快照（SQLite 3.27+）；
 * 老系统不支持时退回到「强制 checkpoint 后复制主库」。
 */
object BackupManager {

    /** 备份文件 MIME，部分文件管理器不认 .db，用通用二进制 */
    const val BACKUP_MIME = "application/octet-stream"

    private const val BACKUP_DIR = "backup"
    private const val REQUIRED_TABLES =
        "student,teacher,lesson_record,payment_record"

    /**
     * 备份文件名：lesson_backup_20261206_1430.db
     */
    fun suggestFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.CHINA).format(Date())
        return "lesson_backup_$stamp.db"
    }

    /**
     * 把当前数据库导出到用户选定的位置
     * @return 写出去的字节数
     */
    fun writeBackup(context: Context, db: AppDatabase, uri: Uri): Long {
        val temp = File(backupDir(context), "snapshot.db")
        if (temp.exists()) temp.delete()

        // 方式一：VACUUM INTO 生成一致快照，不需要关库
        val vacuumOk = runCatching {
            val path = temp.absolutePath.replace("'", "''")
            db.openHelper.writableDatabase.execSQL("VACUUM INTO '$path'")
        }.isSuccess && temp.exists()

        // 方式二：把 WAL 刷回主库后复制主库文件
        if (!vacuumOk) {
            runCatching {
                db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { }
            }
            val source = context.getDatabasePath(AppDatabase.DB_NAME)
            if (!source.exists()) throw IOException("数据库文件不存在")
            source.copyTo(temp, overwrite = true)
        }

        val bytes = temp.length()
        context.contentResolver.openOutputStream(uri)?.use { out ->
            temp.inputStream().use { input -> input.copyTo(out) }
        } ?: throw IOException("无法写入所选位置")
        temp.delete()
        return bytes
    }

    /**
     * 把用户选定的备份文件恢复到当前数据库
     * 会先校验文件结构，校验通过才关库覆盖；恢复后需要重启界面让新库生效
     * @return 备份文件里的数据库版本
     */
    fun restore(context: Context, container: com.ark.lessonrecord.AppContainer, uri: Uri): Int {
        val temp = File(backupDir(context), "restore.db")
        if (temp.exists()) temp.delete()

        // 1. 先把备份文件拷到私有目录，避免一直占着外部 Uri
        context.contentResolver.openInputStream(uri)?.use { input ->
            temp.outputStream().use { out -> input.copyTo(out) }
        } ?: throw IOException("无法读取所选文件")

        if (temp.length() < 1024) {
            temp.delete()
            throw IllegalArgumentException("这个文件不像数据库备份")
        }

        // 2. 校验：能打开、表齐全、版本不比当前新
        val version = runCatching { inspect(temp) }.getOrElse { error ->
            temp.delete()
            throw IllegalArgumentException("备份文件已损坏或格式不对（${error.message ?: "无法打开"}）")
        }
        if (version > AppDatabase.CURRENT_VERSION) {
            temp.delete()
            throw IllegalArgumentException("备份来自更新版本的应用，请先升级后再恢复")
        }

        // 3. 关库 → 覆盖主库文件 → 清掉旧的 WAL/SHM
        container.resetDatabase()
        val target = context.getDatabasePath(AppDatabase.DB_NAME)
        target.parentFile?.mkdirs()
        File("${target.absolutePath}-wal").delete()
        File("${target.absolutePath}-shm").delete()
        temp.copyTo(target, overwrite = true)
        temp.delete()
        return version
    }

    /**
     * 读出数据库版本并检查四张表是否都在
     */
    private fun inspect(file: File): Int {
        val db = SQLiteDatabase.openDatabase(
            file.absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY
        )
        try {
            val version = db.version
            val tables = mutableSetOf<String>()
            db.rawQuery("SELECT name FROM sqlite_master WHERE type = 'table'", null).use { cursor ->
                while (cursor.moveToNext()) {
                    tables += cursor.getString(0)
                }
            }
            val missing = REQUIRED_TABLES.split(",").filter { it !in tables }
            if (missing.isNotEmpty()) {
                throw IllegalArgumentException("缺少数据表：${missing.joinToString()}")
            }
            return version
        } finally {
            db.close()
        }
    }

    /**
     * 备份用的临时目录
     */
    private fun backupDir(context: Context): File {
        return File(context.cacheDir, BACKUP_DIR).apply { mkdirs() }
    }
}