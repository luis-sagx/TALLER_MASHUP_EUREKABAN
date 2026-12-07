package ec.edu.monster.climov.data

import java.math.BigDecimal

/** Modelos que devuelve la API REST /api/movil del servidor EurekaBank (Java + MySQL). */

data class Usuario(val nombre: String, val username: String, val rol: String) {
    val esAdmin: Boolean get() = rol == "ADMIN"
}

data class Cuenta(
    val id: Long,
    val numeroCuenta: String,
    val tipo: String,
    val saldo: BigDecimal,
    val moneda: String,
    val estado: String
) {
    val activa: Boolean get() = estado == "ACTIVA"
}

data class Movimiento(
    val id: Long,
    val fecha: String?,
    val numeroCuenta: String,
    val tipo: String,
    val descripcion: String?,
    val valor: BigDecimal,
    val saldoResultante: BigDecimal
)

data class Conversion(
    val importeOriginal: BigDecimal,
    val monedaOrigen: String,
    val importeConvertido: BigDecimal,
    val monedaDestino: String,
    val tasa: BigDecimal,
    val fechaTasa: String
)

data class Establecimiento(val nombre: String, val ruc: String, val direccion: String?)

/** Código QR vigente de un comercio (solo ADMIN); imagen = PNG en Base64. */
data class CodigoQr(val id: Long, val token: String, val establecimiento: Establecimiento, val imagen: String)

/** QR validado por el servidor, con la clave de idempotencia para confirmar el pago. */
data class QrValidado(val token: String, val claveIdempotencia: String, val establecimiento: Establecimiento)

data class Pago(
    val referencia: String,
    val cliente: String?,
    val numeroCuenta: String?,
    val establecimiento: String,
    val ruc: String,
    val importe: BigDecimal,
    val moneda: String,
    val estado: String,
    val fecha: String?
)

data class Mensaje(val mensaje: String)

/** Error devuelto por la API ({"error": "..."}) o de conexión (codigo = 0). */
class ApiException(mensaje: String, val codigo: Int) : Exception(mensaje) {
    val sesionExpirada: Boolean get() = codigo == 401
}
