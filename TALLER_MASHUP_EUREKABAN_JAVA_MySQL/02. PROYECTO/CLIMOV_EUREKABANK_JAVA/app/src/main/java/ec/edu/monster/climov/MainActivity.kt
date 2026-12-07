package ec.edu.monster.climov

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import ec.edu.monster.climov.data.EurekaApi
import ec.edu.monster.climov.ui.screens.AgenciasScreen
import ec.edu.monster.climov.ui.screens.ComprobanteScreen
import ec.edu.monster.climov.ui.screens.ConversionScreen
import ec.edu.monster.climov.ui.screens.CuentasScreen
import ec.edu.monster.climov.ui.screens.HistorialScreen
import ec.edu.monster.climov.ui.screens.InicioScreen
import ec.edu.monster.climov.ui.screens.LoginScreen
import ec.edu.monster.climov.ui.screens.MovimientosScreen
import ec.edu.monster.climov.ui.screens.PagarQrScreen
import ec.edu.monster.climov.ui.screens.Rutas
import ec.edu.monster.climov.ui.theme.EurekaTheme

/** Cliente móvil (CLIMOV) del Mashup EurekaBank — servidor Java + MySQL en AWS. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { EurekaTheme { Navegacion() } }
    }
}

@Composable
private fun Navegacion() {
    val nav = rememberNavController()
    val volver: () -> Unit = { nav.popBackStack() }
    val alExpirar: () -> Unit = { irAlLogin(nav) }

    NavHost(nav, startDestination = if (EurekaApi.usuario == null) Rutas.LOGIN else Rutas.INICIO) {
        composable(Rutas.LOGIN) {
            LoginScreen(alIngresar = {
                nav.navigate(Rutas.INICIO) { popUpTo(Rutas.LOGIN) { inclusive = true } }
            })
        }
        composable(Rutas.INICIO) { InicioScreen(navegar = { nav.navigate(it) }, alSalir = { irAlLogin(nav) }) }
        composable(Rutas.CUENTAS) { CuentasScreen(volver, alExpirar) }
        composable(Rutas.MOVIMIENTOS) { MovimientosScreen(volver, alExpirar) }
        composable(Rutas.CONVERSION) { ConversionScreen(volver, alExpirar) }
        composable(Rutas.PAGAR_QR) {
            PagarQrScreen(volver, alExpirar, alPagar = {
                nav.navigate(Rutas.COMPROBANTE) { popUpTo(Rutas.INICIO) }
            })
        }
        composable(Rutas.COMPROBANTE) { ComprobanteScreen(alInicio = { nav.popBackStack(Rutas.INICIO, inclusive = false) }) }
        composable(Rutas.HISTORIAL) { HistorialScreen(volver, alExpirar) }
        composable(Rutas.AGENCIAS) { AgenciasScreen(volver) }
    }
}

private fun irAlLogin(nav: NavHostController) {
    nav.navigate(Rutas.LOGIN) { popUpTo(0) { inclusive = true } }
}
