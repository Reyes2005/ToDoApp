package net.delraf.recuerdame.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Configuración principal de la base de datos local Room sobre SQLite.
 * Implementa el patrón Singleton seguro para hilos (thread-safe) a fin de evitar
 * múltiples instancias abiertas simultáneamente en la aplicación.
 */
@Database(
    entities = [TaskEntity::class],
    version = 1,
    exportSchema = true
)
abstract class RecuerdaMeDatabase : RoomDatabase() {

    abstract fun taskDao(): TaskDao

    companion object {
        private const val DATABASE_NAME = "recuerdame_database.db"

        @Volatile
        private var INSTANCE: RecuerdaMeDatabase? = null

        fun getInstance(context: Context): RecuerdaMeDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    RecuerdaMeDatabase::class.java,
                    DATABASE_NAME
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
