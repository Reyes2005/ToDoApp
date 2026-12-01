package net.delraf.recuerdame.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Configuración principal de la base de datos local Room sobre SQLite (versión 2).
 *
 * PATRÓN DE DISEÑO: SINGLETON (Creacional)
 * Garantiza que exista una única instancia de la base de datos en toda la memoria
 * de la aplicación, evitando fugas de recursos, bloqueos de SQLite y condiciones
 * de carrera entre múltiples hilos o componentes (UI, Receivers en segundo plano).
 */
@Database(
    entities = [TaskEntity::class],
    version = 2,
    exportSchema = true
)
abstract class RecuerdaMeDatabase : RoomDatabase() {

    abstract fun taskDao(): TaskDao

    companion object {
        private const val DATABASE_NAME = "recuerdame_database.db"

        // @Volatile asegura que los cambios en INSTANCE sean visibles inmediatamente entre hilos
        @Volatile
        private var INSTANCE: RecuerdaMeDatabase? = null

        /**
         * Migración explícita de v1 a v2: añade columnas de recordatorios y periodicidad
         * conservando íntegramente las tareas que el usuario ya tenía almacenadas.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN reminder_time_millis INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE tasks ADD COLUMN recurrence_type TEXT NOT NULL DEFAULT 'NONE'")
                db.execSQL("ALTER TABLE tasks ADD COLUMN recurrence_interval INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE tasks ADD COLUMN is_reminder_enabled INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Punto de acceso global al Singleton mediante Double-Checked Locking.
         * Si INSTANCE ya fue creada la devuelve de inmediato; de lo contrario,
         * sincroniza el bloque para construirla una sola vez.
         */
        fun getInstance(context: Context): RecuerdaMeDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    RecuerdaMeDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
