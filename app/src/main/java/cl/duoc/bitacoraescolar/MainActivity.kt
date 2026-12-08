package cl.duoc.bitacoraescolar

import android.os.Bundle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.collectAsState
import cl.duoc.bitacoraescolar.data.auth.UserSession
import cl.duoc.bitacoraescolar.data.model.Rol
import cl.duoc.bitacoraescolar.ui.auth.LoginScreen
import cl.duoc.bitacoraescolar.ui.dashboard.DocenteDashboardScreen
import cl.duoc.bitacoraescolar.ui.dashboard.EstudianteDashboardScreen
import cl.duoc.bitacoraescolar.ui.theme.BitacoraEscolarTheme
import cl.duoc.bitacoraescolar.ui.feriados.FeriadosButton

class MainActivity : ComponentActivity() {
    private var darkMode by mutableStateOf(false)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        darkMode = getSharedPreferences("appearance", MODE_PRIVATE).getBoolean("dark_mode", false)
        enableEdgeToEdge()
        setContent {
            BitacoraEscolarTheme(darkTheme = darkMode) {
                MainAppNav(darkMode = darkMode, onToggleTheme = {
                    darkMode = !darkMode
                    getSharedPreferences("appearance", MODE_PRIVATE).edit().putBoolean("dark_mode", darkMode).apply()
                })
            }
        }
    }
}

@Composable
fun MainAppNav(darkMode: Boolean, onToggleTheme: () -> Unit) {
    val currentUser by UserSession.currentUser.collectAsState()
    val scope = rememberCoroutineScope()
    var signingOut by remember { mutableStateOf(false) }

    // El cierre se realiza después de mostrar brevemente el indicador.
    val logoutWithAnimation: () -> Unit = {
        if (!signingOut) {
            signingOut = true
            scope.launch {
                delay(650)
                UserSession.logout()
                signingOut = false
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        when (val user = currentUser) {
            null -> LoginScreen(
                darkMode = darkMode,
                onToggleTheme = onToggleTheme,
                onLoginSuccess = { _ -> }
            )
            else -> when (user.rol) {
                Rol.DOCENTE -> DocenteDashboardScreen(
                    onLogout = logoutWithAnimation,
                    darkMode = darkMode,
                    onToggleTheme = onToggleTheme
                )
                Rol.ESTUDIANTE -> EstudianteDashboardScreen(
                    onLogout = logoutWithAnimation,
                    darkMode = darkMode,
                    onToggleTheme = onToggleTheme
                )
            }
        }
        if (currentUser != null) {
            FeriadosButton(
                Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(16.dp)
            )
        }
        if (signingOut) {
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(shape = MaterialTheme.shapes.large, tonalElevation = 8.dp) {
                    Column(
                        Modifier.padding(horizontal = 36.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(42.dp))
                        Spacer(Modifier.height(16.dp))
                        Text("Cerrando sesión…")
                    }
                }
            }
        }
    }
}
