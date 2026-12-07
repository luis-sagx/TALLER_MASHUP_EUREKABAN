package ec.edu.monster.climov.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import ec.edu.monster.climov.data.ApiException
import ec.edu.monster.climov.data.Conversion
import ec.edu.monster.climov.data.Cuenta
import ec.edu.monster.climov.data.EurekaApi
import ec.edu.monster.climov.data.Pago
import ec.edu.monster.climov.data.QrValidado
import ec.edu.monster.climov.ui.Aviso
import ec.edu.monster.climov.ui.Cargando
import ec.edu.monster.climov.ui.ErrorConReintento
import ec.edu.monster.climov.ui.Etiqueta
import ec.edu.monster.climov.ui.Pantalla
import ec.edu.monster.climov.ui.Tarjeta
import ec.edu.monster.climov.ui.dinero
import ec.edu.monster.climov.ui.theme.Colores
import kotlinx.coroutines.launch
import java.math.BigDecimal
import androidx.activity.compose.rememberLauncherForActivityResult

// ------------------------------------------------------------- conversión (Frankfurter)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConversionScreen(alVolver: () -> Unit, alExpirar: () -> Unit) {
    var cuentas by remember { mutableStateOf<Carga<Pair<List<Cuenta>, List<String>>>>(Carga.Cargando) }
    var recarga by remember { mutableIntStateOf(0) }
    var cuenta by remember { mutableStateOf<Cuenta?>(null) }
    var moneda by remember { mutableStateOf("EUR") }
    var resultado by remember { mutableStateOf<Conversion?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var consultando by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(recarga) {
        cuentas = consultar(alExpirar) { EurekaApi.cuentas() to EurekaApi.monedas() }
        (cuentas as? Carga.Lista)?.let { cuenta = it.datos.first.firstOrNull() }
    }

    Pantalla("Conversión de saldo", alVolver) { padding ->
        when (val e = cuentas) {
            Carga.Cargando -> Cargando()
            is Carga.Fallo -> ErrorConReintento(e.mensaje) { cuentas = Carga.Cargando; recarga++ }
            is Carga.Lista -> Column(
                Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Consulta cuánto vale el saldo de tu cuenta en otra moneda. Las tasas vienen de la API pública Frankfurter (Banco Central Europeo).",
                    color = Colores.Gris)
                Seccion("Cuenta")
                e.datos.first.forEach { c ->
                    FilterChip(selected = c == cuenta, onClick = { cuenta = c; resultado = null },
                        label = { Text("${c.numeroCuenta} · ${dinero(c.saldo, c.moneda)}") }, modifier = Modifier.fillMaxWidth())
                }
                Seccion("Moneda destino")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    e.datos.second.forEach { m ->
                        FilterChip(selected = m == moneda, onClick = { moneda = m; resultado = null }, label = { Text(m) })
                    }
                }
                Button(
                    enabled = cuenta != null && !consultando, modifier = Modifier.fillMaxWidth().height(48.dp),
                    onClick = {
                        consultando = true; error = null
                        scope.launch {
                            try { resultado = EurekaApi.convertir(cuenta!!.id, moneda) }
                            catch (ex: ApiException) { if (ex.sesionExpirada) alExpirar() else error = ex.message }
                            finally { consultando = false }
                        }
                    }
                ) { Text(if (consultando) "Consultando Frankfurter…" else "Convertir") }
                error?.let { Aviso(it, error = true) }
                resultado?.let { r ->
                    Tarjeta {
                        Text(dinero(r.importeOriginal, r.monedaOrigen), color = Colores.Gris)
                        Text("= ${dinero(r.importeConvertido, r.monedaDestino)}", style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold, color = Colores.Verde)
                        Etiqueta("Tasa", "1 ${r.monedaOrigen} = ${r.tasa.stripTrailingZeros().toPlainString()} ${r.monedaDestino}")
                        Etiqueta("Fecha de la tasa", r.fechaTasa)
                        Text("Valor informativo: no modifica el saldo de la cuenta.", color = Colores.Gris, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------- pago con QR

@Composable
fun PagarQrScreen(alVolver: () -> Unit, alExpirar: () -> Unit, alPagar: () -> Unit) {
    var contenido by remember { mutableStateOf("") }
    var qr by remember { mutableStateOf<QrValidado?>(null) }
    var cuentas by remember { mutableStateOf<List<Cuenta>>(emptyList()) }
    var cuenta by remember { mutableStateOf<Cuenta?>(null) }
    var importe by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var trabajando by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun validar(texto: String) {
        if (texto.isBlank()) { error = "Escanea un código o escribe el token del QR."; return }
        trabajando = true; error = null
        scope.launch {
            try {
                val validado = EurekaApi.validarQr(texto)
                cuentas = EurekaApi.cuentas().filter { it.activa && it.moneda == "USD" }
                cuenta = cuentas.firstOrNull()
                qr = validado
            } catch (e: ApiException) { if (e.sesionExpirada) alExpirar() else error = e.message }
            finally { trabajando = false }
        }
    }

    // Lector QR de ZXing (cámara). El resultado es el texto codificado en el QR.
    val escaner = rememberLauncherForActivityResult(ScanContract()) { r ->
        r.contents?.let { contenido = it; validar(it) }
    }

    Pantalla("Pagar con QR", alVolver) { padding ->
        Column(
            Modifier.padding(padding).imePadding().padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val validado = qr
            if (validado == null) {
                Text("Escanea el código QR del comercio con la cámara o escribe su token.", color = Colores.Gris)
                Button(
                    onClick = {
                        escaner.launch(ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                            .setPrompt("Apunta al código QR del comercio").setBeepEnabled(false).setOrientationLocked(false))
                    },
                    enabled = !trabajando, modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = null)
                    Text("  Escanear con la cámara", fontWeight = FontWeight.Bold)
                }
                Seccion("O ingresa el código manualmente")
                OutlinedTextField(
                    value = contenido, onValueChange = { contenido = it }, singleLine = true,
                    label = { Text("Token del QR") }, placeholder = { Text("3f1c9a2e-5b7d-4e8a-…") }, modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(onClick = { validar(contenido) }, enabled = !trabajando, modifier = Modifier.fillMaxWidth()) {
                    Text(if (trabajando) "Validando…" else "Continuar")
                }
            } else {
                Tarjeta {
                    Text("PAGO A", color = Colores.Verde, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(validado.establecimiento.nombre, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Etiqueta("RUC", validado.establecimiento.ruc)
                    validado.establecimiento.direccion?.let { Etiqueta("Dirección", it) }
                }
                Seccion("Cuenta de origen")
                if (cuentas.isEmpty()) Aviso("No tienes cuentas activas en USD para pagar.", error = true)
                cuentas.forEach { c ->
                    androidx.compose.material3.FilterChip(selected = c == cuenta, onClick = { cuenta = c },
                        label = { Text("${c.tipo} ${c.numeroCuenta} · ${dinero(c.saldo, c.moneda)}") }, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(
                    value = importe, onValueChange = { importe = it.replace(',', '.') }, singleLine = true,
                    label = { Text("Importe (USD)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    enabled = !trabajando && cuenta != null, modifier = Modifier.fillMaxWidth().height(52.dp),
                    onClick = {
                        val valor = importe.toBigDecimalOrNull()
                        if (valor == null || valor.signum() <= 0 || valor.scale() > 2) { error = "Ingresa un importe mayor que cero con hasta dos decimales."; return@Button }
                        if (valor > cuenta!!.saldo) { error = "Saldo insuficiente en la cuenta seleccionada."; return@Button }
                        trabajando = true; error = null
                        scope.launch {
                            try { EurekaApi.pagar(validado, cuenta!!.id, valor); alPagar() }
                            catch (e: ApiException) {
                                when {
                                    e.sesionExpirada -> alExpirar()
                                    e.codigo == 409 -> { error = e.message; qr = null }   // clave usada: escanear de nuevo
                                    else -> error = e.message
                                }
                            } finally { trabajando = false }
                        }
                    }
                ) { Text(if (trabajando) "Procesando pago…" else "Confirmar pago", fontWeight = FontWeight.Bold) }
                OutlinedButton(onClick = { qr = null; importe = ""; error = null }, enabled = !trabajando, modifier = Modifier.fillMaxWidth()) {
                    Text("Cancelar")
                }
            }
            error?.let { Aviso(it, error = true) }
        }
    }
}

@Composable
fun ComprobanteScreen(alInicio: () -> Unit) {
    val pago = EurekaApi.ultimoPago
    Pantalla("Comprobante", alVolver = alInicio) { padding ->
        Column(Modifier.padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (pago == null) { Aviso("No hay un pago para mostrar."); return@Column }
            Aviso("Pago realizado correctamente.")
            DetallePago(pago)
            Button(onClick = alInicio, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("Volver al inicio") }
        }
    }
}

@Composable
private fun DetallePago(p: Pago) {
    Tarjeta {
        Text("COMPROBANTE ELECTRÓNICO", color = Colores.Verde, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Text(dinero(p.importe, p.moneda), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Etiqueta("Comercio", p.establecimiento)
        Etiqueta("RUC", p.ruc)
        p.cliente?.let { Etiqueta("Cliente", it) }
        p.numeroCuenta?.let { Etiqueta("Cuenta de origen", it) }
        Etiqueta("Fecha", p.fecha ?: "")
        Etiqueta("Estado", p.estado, destacado = true)
        Text("Referencia: ${p.referencia}", color = Colores.Gris, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun HistorialScreen(alVolver: () -> Unit, alExpirar: () -> Unit) {
    val admin = EurekaApi.usuario?.esAdmin == true
    var estado by remember { mutableStateOf<Carga<List<Pago>>>(Carga.Cargando) }
    var recarga by remember { mutableIntStateOf(0) }
    LaunchedEffect(recarga) { estado = consultar(alExpirar) { EurekaApi.pagos() } }

    Pantalla(if (admin) "Pagos recibidos" else "Mis pagos QR", alVolver) { padding ->
        when (val e = estado) {
            Carga.Cargando -> Cargando()
            is Carga.Fallo -> ErrorConReintento(e.mensaje) { estado = Carga.Cargando; recarga++ }
            is Carga.Lista -> LazyColumn(
                Modifier.padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (admin && e.datos.isNotEmpty()) item {
                    val total = e.datos.filter { it.estado == "CONFIRMADO" }.fold(BigDecimal.ZERO) { a, p -> a + p.importe }
                    Tarjeta {
                        Etiqueta("Total recibido", dinero(total, "USD"), destacado = true)
                        Etiqueta("Pagos", e.datos.size.toString())
                        Etiqueta("Clientes distintos", e.datos.mapNotNull { it.cliente }.distinct().size.toString())
                    }
                }
                if (e.datos.isEmpty()) item { Aviso(if (admin) "Aún no se han recibido pagos." else "Aún no has realizado pagos con QR.") }
                items(e.datos, key = { it.referencia }) { DetallePago(it) }
            }
        }
    }
}
