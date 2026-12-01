package net.delraf.recuerdame

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import net.delraf.recuerdame.ui.screens.ToDoScreen
import net.delraf.recuerdame.ui.theme.RecuerdaMeTheme
import net.delraf.recuerdame.viewmodel.TaskViewModel
import net.delraf.recuerdame.viewmodel.TaskViewModelFactory

/**
 * Punto de entrada principal de RecuerdaME.
 * Configura la pantalla de bienvenida oficial (Splash Screen), el tema en Jetpack Compose
 * e inyecta el repositorio de Room en el ViewModel.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = application as RecuerdaMeApplication
        val viewModelFactory = TaskViewModelFactory(appContainer.repository)

        var keepSplash = true
        splashScreen.setKeepOnScreenCondition { keepSplash }

        setContent {
            RecuerdaMeTheme {
                val taskViewModel: TaskViewModel = viewModel(factory = viewModelFactory)
                keepSplash = false
                ToDoScreen(viewModel = taskViewModel)
            }
        }
    }
}
