package ec.edu.monster.climov.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ec.edu.monster.climov.ui.theme.Colores
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

private val formatoNumero: NumberFormat = NumberFormat.getNumberInstance(Locale("es", "EC")).apply {
    minimumFractionDigits = 2; maximumFractionDigits = 2
}

/** 2500 USD -> "$ 2.500,00"; otras monedas -> "2.300,98 EUR". */
fun dinero(valor: BigDecimal, moneda: String): String =
    if (moneda == "USD") "$ ${formatoNumero.format(valor)}" else "${formatoNumero.format(valor)} $moneda"

@Composable
fun Marca(tamano: Int = 26) {
    Text(
        buildAnnotatedString {
            append("Eureka")
            withStyle(SpanStyle(color = Colores.Verde)) { append("Bank") }
        },
        fontSize = tamano.sp, fontWeight = FontWeight.ExtraBold, color = Colores.Tinta
    )
}

/** Pantalla con barra superior verde, botón atrás y contenido. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Pantalla(
    titulo: String,
    alVolver: (() -> Unit)?,
    acciones: @Composable () -> Unit = {},
    contenido: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        containerColor = Colores.Fondo,
        topBar = {
            TopAppBar(
                title = { Text(titulo, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    if (alVolver != null) IconButton(onClick = alVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = { acciones() },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Colores.Verde, titleContentColor = Color.White,
                    navigationIconContentColor = Color.White, actionIconContentColor = Color.White
                )
            )
        },
        content = contenido
    )
}

@Composable
fun Tarjeta(modifier: Modifier = Modifier, contenido: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Colores.Linea),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = contenido)
    }
}

@Composable
fun Aviso(texto: String, error: Boolean = false, modifier: Modifier = Modifier) {
    Text(
        texto,
        color = if (error) Colores.Rojo else Colores.VerdeOscuro,
        modifier = modifier
            .fillMaxWidth()
            .background(if (error) Colores.RojoClaro else Colores.Menta, RoundedCornerShape(10.dp))
            .padding(12.dp),
        style = MaterialTheme.typography.bodyMedium
    )
}

@Composable
fun Cargando() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

/** Contenido de estado de error con botón para reintentar (o volver al login si la sesión expiró). */
@Composable
fun ErrorConReintento(mensaje: String, alReintentar: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally) {
        Aviso(mensaje, error = true)
        Button(onClick = alReintentar, modifier = Modifier.padding(top = 16.dp)) { Text("Reintentar") }
    }
}

@Composable
fun Etiqueta(texto: String, valor: String, destacado: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(texto, color = Colores.Gris, style = MaterialTheme.typography.bodyMedium)
        Text(valor, fontWeight = if (destacado) FontWeight.Bold else FontWeight.Medium,
            color = if (destacado) Colores.Verde else Colores.Tinta)
    }
}
