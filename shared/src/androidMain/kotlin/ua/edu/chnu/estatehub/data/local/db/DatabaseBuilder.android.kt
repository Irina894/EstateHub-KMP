package ua.edu.chnu.estatehub.data.local.db

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.room3.Room
import androidx.room3.RoomDatabase

fun getDatabaseBuilder(context: Context): RoomDatabase.Builder<EstateHubDatabase> {
    val appContext = context.applicationContext
    val dbFile = appContext.getDatabasePath("estatehub.db")
    return Room.databaseBuilder<EstateHubDatabase>(
        context = appContext,
        name = dbFile.absolutePath,
    )
}

@Composable
actual fun rememberDatabaseBuilder(): RoomDatabase.Builder<EstateHubDatabase> {
    val context = LocalContext.current
    return remember(context) { getDatabaseBuilder(context) }
}
