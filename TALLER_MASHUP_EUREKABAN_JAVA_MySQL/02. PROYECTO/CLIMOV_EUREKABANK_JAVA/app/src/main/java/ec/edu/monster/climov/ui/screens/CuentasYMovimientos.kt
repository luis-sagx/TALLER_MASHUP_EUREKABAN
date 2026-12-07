package ec.edu.monster.climov.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import ec.edu.monster.climov.data.ApiException
import ec.edu.monster.climov.data.Cuenta
import ec.edu.monster.climov.data.EurekaApi
import ec.edu.monster.climov.data.Movimiento
import ec.edu.monster.climov.ui.Aviso
import ec.edu.monster.climov.ui.Cargando
import ec.edu.monster.climov.ui.ErrorConReintento
import ec.edu.monster.climov.ui.Etiqueta
import ec.edu.monster.climov.ui.Pantalla
import ec.edu.monster.climov.ui.Tarjeta
import ec.edu.monster.climov.ui.dinero
import ec.edu.monster.climov.ui.theme.Colores
import kotlinx.coroutines.launch

/** Estado de una consulta a la API. */
sealed interface Carga<out T> {
    data object Cargando : Carga<Nothing>
    data class Lista<T>(val datos: T) : Carga<T>
    data class Fallo(val mensaje: String) : Carga<Nothing>
}

/** Ejecuta la consulta; si la sesión expiró vuelve al login. */
suspend fun <T> consultar(alExpirar: () -> Unit, bloque: suspend () -> T): Carga<T> =
    try { Carga.Lista(bloque()) } catch (e: ApiException) {
        if (e.sesionExpirada) alExpirar()
        Carga.Fallo(e.message ?: "Error inesperado.")
    }

@Composable
fun CuentasScreen(alVolver: () -> Unit, alExpirar: () -> Unit) {
    var estado by remember { mutableStateOf<Carga<List<Cuenta>>>(Carga.Cargando) }
    var recarga by remember { mutableIntStateOf(0) }
    var operacion by remember { mutableStateOf<Pair<Cuenta, Boolean>?>(null) }   // cuenta, esDeposito
    var mensaje by remember { mutableStateOf<Pair<String, Boolean>?>(null) }     // texto, esError

    LaunchedEffect(recarga) { estado = consultar(alExpirar) { EurekaApi.cuentas() } }

    Pantalla("Mis cuentas", alVolver) { padding ->
        when (val e = estado) {
            Carga.Cargando -> Cargando()
            is Carga.Fallo -> ErrorConReintento(e.mensaje) { estado = Carga.Cargando; recarga++ }
            is Carga.Lista -> LazyColumn(
                Modifier.padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                mensaje?.let { (texto, error) -> item { Aviso(texto, error) } }
                if (e.datos.isEmpty()) item { Aviso("No tienes cuentas registradas.") }
                items(e.datos, key = { it.id }) { c ->
                    Tarjeta {
                        Text("${c.tipo} · ${c.numeroCuenta}", color = Colores.Gris, style = MaterialTheme.typography.bodyMedium)
                        Text(dinero(c.saldo, c.moneda), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(if (c.activa) "Cuenta activa" else "Cuenta ${c.estado.lowercase()}",
                            color = if (c.activa) Colores.Verde else Colores.Rojo, style = MaterialTheme.typography.bodySmall)
                        if (c.activa) Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { operacion = c to true }, modifier = Modifier.weight(1f)) { Text("Depositar") }
                            OutlinedButton(onClick = { operacion = c to false }, modifier = Modifier.weight(1f)) { Text("Retirar") }
                        }
                    }
                }
            }
        }
    }

    operacion?.let { (cuenta, deposito) ->
        DialogoOperacion(cuenta, deposito, alCerrar = { operacion = null }, alExpirar = alExpirar) { resultado ->
            operacion = null
            mensaje = resultado
            if (!resultado.second) { estado = Carga.Cargando; recarga++ }
        }
    }
}

@Composable
private fun DialogoOperacion(
    cuenta: Cuenta, deposito: Boolean, alCerrar: () -> Unit, alExpirar: () -> Unit, alTerminar: (Pair<String, Boolean>) -> Unit
) {
    var monto by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var enviando by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = { if (!enviando) alCerrar() },
        title = { Text(if (deposito) "Depósito simulado" else "Retiro simulado") },
        text = {
            androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Cuenta ${cuenta.numeroCuenta} · saldo ${dinero(cuenta.saldo, cuenta.moneda)}", color = Colores.Gris)
                OutlinedTextField(
                    value = monto, onValueChange = { monto = it.replace(',', '.') }, label = { Text("Monto (${cuenta.moneda})") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                error?.let { Aviso(it, error = true) }
            }
        },
        confirmButton = {
            Button(enabled = !enviando, onClick = {
                val valor = monto.toBigDecimalOrNull()
                if (valor == null || valor.signum() <= 0 || valor.scale() > 2) { error = "Ingresa un monto mayor que cero con hasta dos decimales."; return@Button }
                enviando = true
                scope.launch {
                    try { alTerminar(EurekaApi.operar(cuenta.id, deposito, valor).mensaje to false) }
                    catch (e: ApiException) {
                        if (e.sesionExpirada) alExpirar() else error = e.message
                    } finally { enviando = false }
                }
            }) { Text(if (enviando) "Procesando…" else "Confirmar") }
        },
        dismissButton = { TextButton(onClick = alCerrar, enabled = !enviando) { Text("Cancelar") } }
    )
}

@Composable
fun MovimientosScreen(alVolver: () -> Unit, alExpirar: () -> Unit) {
    var estado by remember { mutableStateOf<Carga<List<Movimiento>>>(Carga.Cargando) }
    var recarga by remember { mutableIntStateOf(0) }
    LaunchedEffect(recarga) { estado = consultar(alExpirar) { EurekaApi.movimientos() } }

    Pantalla("Movimientos", alVolver) { padding ->
        when (val e = estado) {
            Carga.Cargando -> Cargando()
            is Carga.Fallo -> ErrorConReintento(e.mensaje) { estado = Carga.Cargando; recarga++ }
            is Carga.Lista -> LazyColumn(
                Modifier.padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (e.datos.isEmpty()) item { Aviso("Todavía no hay movimientos.") }
                items(e.datos, key = { it.id }) { m ->
                    val entrada = m.tipo == "DEPOSITO" || m.tipo.endsWith("ENTRADA")
                    Tarjeta {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(m.tipo.replace('_', ' '), fontWeight = FontWeight.Bold)
                            Text((if (entrada) "+ " else "- ") + dinero(m.valor, "USD"),
                                color = if (entrada) Colores.Verde else Colores.Rojo, fontWeight = FontWeight.Bold)
                        }
                        m.descripcion?.let { Text(it, color = Colores.Tinta) }
                        Etiqueta("Cuenta ${m.numeroCuenta}", m.fecha ?: "")
                        Etiqueta("Saldo resultante", dinero(m.saldoResultante, "USD"))
                    }
                }
            }
        }
    }
}
