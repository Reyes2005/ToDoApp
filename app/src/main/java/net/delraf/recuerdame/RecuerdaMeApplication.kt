package net.delraf.recuerdame

import android.app.Application
import net.delraf.recuerdame.data.local.RecuerdaMeDatabase
import net.delraf.recuerdame.data.local.RoomTaskRepository
import net.delraf.recuerdame.data.local.TaskRepository

/**
 * Clase Application que inicializa y mantiene la instancia única de Room Database
 * y del repositorio de tareas durante todo el ciclo de vida de RecuerdaME.
 */
class RecuerdaMeApplication : Application() {

    val database: RecuerdaMeDatabase by lazy {
        RecuerdaMeDatabase.getInstance(this)
    }

    val repository: TaskRepository by lazy {
        RoomTaskRepository(database.taskDao())
    }
}
