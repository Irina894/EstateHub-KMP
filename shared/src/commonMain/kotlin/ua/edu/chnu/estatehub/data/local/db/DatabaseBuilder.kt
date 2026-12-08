package ua.edu.chnu.estatehub.data.local.db

import androidx.compose.runtime.Composable
import androidx.room3.RoomDatabase

/**
 * Builder бази створюється платформою: на Android потрібен Context, на desktop - шлях у домашній теці.
 * Функції getDatabaseBuilder() лежать в androidMain і jvmMain (див. DatabaseBuilder.android.kt / .jvm.kt).
 */
@Composable
expect fun rememberDatabaseBuilder(): RoomDatabase.Builder<EstateHubDatabase>
