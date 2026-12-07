package ec.edu.monster.climov.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Colores de la web EurekaBank (estilos.css). */
object Colores {
    val Tinta = Color(0xFF16261F)
    val Gris = Color(0xFF68766F)
    val Verde = Color(0xFF0E805B)
    val VerdeOscuro = Color(0xFF086646)
    val Menta = Color(0xFFE7F4EE)
    val Linea = Color(0xFFE1E9E4)
    val Fondo = Color(0xFFF5F8F6)
    val Rojo = Color(0xFFA33B32)
    val RojoClaro = Color(0xFFFFF0EE)
}

private val esquema = lightColorScheme(
    primary = Colores.Verde,
    onPrimary = Color.White,
    primaryContainer = Colores.Menta,
    onPrimaryContainer = Colores.VerdeOscuro,
    secondary = Colores.VerdeOscuro,
    background = Colores.Fondo,
    onBackground = Colores.Tinta,
    surface = Color.White,
    onSurface = Colores.Tinta,
    onSurfaceVariant = Colores.Gris,
    outline = Colores.Linea,
    error = Colores.Rojo,
    errorContainer = Colores.RojoClaro,
)

@Composable
fun EurekaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = esquema, content = content)
}
