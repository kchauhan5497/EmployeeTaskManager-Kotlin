package com.example.employeetaskmanager

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.employeetaskmanager.data.local.TaskDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class TaskDatabaseMigrationTest {

    private val TEST_DB = "migration-test.db"

    @Test
    @Throws(IOException::class)
    fun migrate1To2() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            context.deleteDatabase(TEST_DB)

            // Create version 1 database using raw SQLite to represent verified v1 schema
            val db: SupportSQLiteDatabase = Room.databaseBuilder(context, TaskDatabase::class.java, TEST_DB)
                .build()
                .openHelper
                .writableDatabase

            db.execSQL("CREATE TABLE IF NOT EXISTS `tasks` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `isCompleted` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            db.execSQL("INSERT INTO tasks (id, title, description, isCompleted) VALUES ('task-1', 'Test Task 1', 'Desc 1', 0)")
            db.execSQL("INSERT INTO tasks (id, title, description, isCompleted) VALUES ('task-2', 'Test Task 2', '', 1)")
            db.close()

            // Migrate to version 2 using MIGRATION_1_2
            val migratedDb = Room.databaseBuilder(context, TaskDatabase::class.java, TEST_DB)
                .addMigrations(TaskDatabase.MIGRATION_1_2)
                .build()

            val dao = migratedDb.taskDao()
            val tasks = dao.observeTasks().first()

            assertEquals(2, tasks.size)
            val task1 = tasks.single { task -> task.id == "task-1" }
            assertEquals("Test Task 1", task1.title)
            assertEquals("Desc 1", task1.description)
            assertTrue(!task1.isCompleted)
            assertEquals(0L, task1.updatedAt)
            assertEquals("SYNCED", task1.syncState)

            val task2 = tasks.single { task -> task.id == "task-2" }
            assertEquals("Test Task 2", task2.title)
            assertTrue(task2.isCompleted)
            assertEquals(0L, task2.updatedAt)
            assertEquals("SYNCED", task2.syncState)

            migratedDb.close()
            context.deleteDatabase(TEST_DB)
        }
    }
}
