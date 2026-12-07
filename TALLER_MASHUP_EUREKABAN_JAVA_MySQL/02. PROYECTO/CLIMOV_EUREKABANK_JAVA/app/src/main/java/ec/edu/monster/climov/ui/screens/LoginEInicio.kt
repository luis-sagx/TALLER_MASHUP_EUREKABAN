package ec.edu.monster.climov.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontFamily
import ec.edu.monster.climov.data.CodigoQr
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import ec.edu.monster.climov.data.ApiException
import ec.edu.monster.climov.data.EurekaApi
import ec.edu.monster.climov.ui.Aviso
import ec.edu.monster.climov.ui.Marca
import ec.edu.monster.climov.ui.Pantalla
import ec.edu.monster.climov.ui.Tarjeta
import ec.edu.monster.climov.ui.theme.Colores
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(alIngresar: () -> Unit) {
    var usuario by rememberSaveable { mutableStateOf("") }
    var clave by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var cargando by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun ingresar() {
        if (usuario.isBlank() || clave.isEmpty()) { error = "Ingresa tu usuario y contraseña."; return }
        cargando = true; error = null
        scope.launch {
            try { EurekaApi.login(usuario.trim(), clave); alIngresar() }
            catch (e: ApiException) { error = e.message }
            finally { cargando = false }
        }
    }

    Box(
        Modifier.fillMaxSize().background(Colores.Fondo).imePadding().verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center
    ) {
        Tarjeta(Modifier.padding(24.dp)) {
            Marca(30)
            Spacer(Modifier.height(18.dp))
            Text("BANCA MÓVIL", color = Colores.Verde, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Text("Ingresa a tu cuenta", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Consulta tus cuentas, paga con QR y encuentra la agencia más cercana.", color = Colores.Gris)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = usuario, onValueChange = { usuario = it }, label = { Text("Usuario") }, singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = clave, onValueChange = { clave = it }, label = { Text("Contraseña") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { ingresar() }), modifier = Modifier.fillMaxWidth()
            )
            error?.let { Aviso(it, error = true) }
            Button(onClick = { ingresar() }, enabled = !cargando, modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(10.dp)) {
                if (cargando) CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                else Text("Ingresar", fontWeight = FontWeight.Bold)
            }
            Text("Servidor: ${EurekaApi.urlBase}", color = Colores.Gris, style = MaterialTheme.typography.bodySmall)
        }
    }
}

private data class Opcion(val titulo: String, val detalle: String, val icono: ImageVector, val ruta: String)

@Composable
fun InicioScreen(navegar: (String) -> Unit, alSalir: () -> Unit) {
    val usuario = EurekaApi.usuario
    val scope = rememberCoroutineScope()
    val opciones = listOf(
        Opcion("Cuentas", "Saldos, depósitos y retiros", Icons.Filled.AccountBalanceWallet, Rutas.CUENTAS),
        Opcion("Movimientos", "Historial de transacciones", Icons.Filled.History, Rutas.MOVIMIENTOS),
        Opcion("Conversión", "Saldo en otras monedas", Icons.Filled.CurrencyExchange, Rutas.CONVERSION),
        Opcion("Pagar con QR", "Escanea el código del comercio", Icons.Filled.QrCodeScanner, Rutas.PAGAR_QR),
        Opcion(if (usuario?.esAdmin == true) "Pagos recibidos" else "Mis pagos QR", "Comprobantes de pagos",
            Icons.AutoMirrored.Filled.ReceiptLong, Rutas.HISTORIAL),
        Opcion("Agencias", "Mapa y mejor ruta", Icons.Filled.Place, Rutas.AGENCIAS),
    )
    Pantalla("EurekaBank", alVolver = null, acciones = {
        IconButton(onClick = { scope.launch { EurekaApi.logout(); alSalir() } }) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Cerrar sesión")
        }
    }) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(padding)
        ) {
            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(2) }) {
                Column(Modifier.padding(bottom = 6.dp)) {
                    Text("Hola, ${usuario?.nombre ?: ""}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        if (usuario?.esAdmin == true) "Administrador · ${usuario.username}" else "Cliente · ${usuario?.username ?: ""}",
                        color = Colores.Gris
                    )
                }
            }
            if (usuario?.esAdmin == true) {
                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(2) }) { CodigosQrComercios() }
            }
            items(opciones) { o ->
                Tarjeta(Modifier.clickable { navegar(o.ruta) }) {
                    Box(Modifier.size(42.dp).background(Colores.Menta, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                        Icon(o.icono, contentDescription = null, tint = Colores.Verde)
                    }
                    Text(o.titulo, fontWeight = FontWeight.Bold)
                    Text(o.detalle, color = Colores.Gris, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

/** Igual que el panel web del administrador: los QR que el cliente escanea para pagar al comercio. */
@Composable
private fun CodigosQrComercios() {
    var codigos by remember { mutableStateOf<List<CodigoQr>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        try { codigos = EurekaApi.codigosQr() } catch (e: ApiException) { error = e.message }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Seccion("Códigos QR de los comercios")
        Text("El cliente escanea estos códigos desde Pagar con QR para pagar al comercio.",
            color = Colores.Gris, style = MaterialTheme.typography.bodySmall)
        val lista = codigos
        when {
            error != null -> Aviso(error ?: "", error = true)
            lista == null -> CircularProgressIndicator(color = Colores.Verde)
            lista.isEmpty() -> Aviso("No hay códigos QR activos.")
            else -> lista.forEach { TarjetaQr(it) }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun TarjetaQr(codigo: CodigoQr) {
    val imagen = remember(codigo.imagen) {
        val bytes = Base64.decode(codigo.imagen, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }
    Tarjeta(Modifier.fillMaxWidth()) {
        if (imagen != null) {
            Image(imagen, contentDescription = "Código QR de ${codigo.establecimiento.nombre}",
                filterQuality = FilterQuality.None,
                modifier = Modifier.size(240.dp).align(Alignment.CenterHorizontally).background(Color.White))
        }
        Text(codigo.establecimiento.nombre, fontWeight = FontWeight.Bold)
        Text("RUC ${codigo.establecimiento.ruc}", color = Colores.Gris, style = MaterialTheme.typography.bodySmall)
        Text(codigo.token, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
    }
}

/** Rutas de navegación de la app. */
object Rutas {
    const val LOGIN = "login"
    const val INICIO = "inicio"
    const val CUENTAS = "cuentas"
    const val MOVIMIENTOS = "movimientos"
    const val CONVERSION = "conversion"
    const val PAGAR_QR = "pagar-qr"
    const val COMPROBANTE = "comprobante"
    const val HISTORIAL = "historial"
    const val AGENCIAS = "agencias"
}

/** Fila simple para separar secciones. */
@Composable
fun Seccion(texto: String) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(texto.uppercase(), color = Colores.Verde, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
    }
}
