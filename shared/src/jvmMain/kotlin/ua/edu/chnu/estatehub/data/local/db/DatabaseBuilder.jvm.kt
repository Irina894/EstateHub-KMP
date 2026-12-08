package ua.edu.chnu.estatehub.data.local.db

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.room3.Room
import androidx.room3.RoomDatabase
import java.io.File

/** Файл бази лежить у домашній теці користувача (не в temp, який система може очистити), тож дані переживають перезапуск. */
fun getDatabaseBuilder(): RoomDatabase.Builder<EstateHubDatabase> {
    val dir = File(System.getProperty("user.home"), ".estatehub").also { it.mkdirs() }
    return Room.databaseBuilder<EstateHubDatabase>(
        name = File(dir, "estatehub.db").absolutePath,
    )
}

@Composable
actual fun rememberDatabaseBuilder(): RoomDatabase.Builder<EstateHubDatabase> =
    remember { getDatabaseBuilder() }
