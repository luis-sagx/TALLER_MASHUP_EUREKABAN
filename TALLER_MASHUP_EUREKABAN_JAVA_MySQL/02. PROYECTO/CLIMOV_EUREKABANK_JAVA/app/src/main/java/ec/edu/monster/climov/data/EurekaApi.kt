package ec.edu.monster.climov.data

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import ec.edu.monster.climov.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.math.BigDecimal
import java.util.concurrent.TimeUnit

/**
 * Cliente de la API REST /api/movil del servidor EurekaBank (Payara + MySQL en AWS).
 * La sesión es la misma que la web: la cookie JSESSIONID se guarda en memoria.
 */
object EurekaApi {

    /** URL base del servidor, por ejemplo http://10.0.2.2:8080/EurekaBankMashup/ */
    val urlBase: String = BuildConfig.API_URL
    val urlAgencias: String get() = urlBase + "api/agencias"

    private val raiz = (urlBase + "api/movil/").toHttpUrl()
    private val json = "application/json; charset=utf-8".toMediaType()
    private val gson = Gson()

    /** Usuario con sesión iniciada (null si no hay sesión). */
    @Volatile var usuario: Usuario? = null
        private set

    /** Último pago confirmado, para mostrar el comprobante. */
    @Volatile var ultimoPago: Pago? = null

    private val cookies = mutableListOf<Cookie>()

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .cookieJar(object : CookieJar {
            override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) = synchronized(this@EurekaApi.cookies) {
                this@EurekaApi.cookies.removeAll { c -> cookies.any { it.name == c.name } }
                this@EurekaApi.cookies.addAll(cookies)
                Unit
            }

            override fun loadForRequest(url: HttpUrl): List<Cookie> = synchronized(cookies) {
                cookies.filter { it.matches(url) }
            }
        })
        .build()

    // ------------------------------------------------------------------ endpoints

    suspend fun login(username: String, password: String): Usuario =
        llamar<Usuario>("POST", "login", mapOf("username" to username, "password" to password))
            .also { usuario = it }

    suspend fun logout() {
        try { llamar<Unit>("POST", "logout") } catch (_: ApiException) { }
        usuario = null
        synchronized(cookies) { cookies.clear() }
    }

    suspend fun cuentas(): List<Cuenta> = llamar("GET", "cuentas")

    suspend fun movimientos(): List<Movimiento> = llamar("GET", "movimientos")

    suspend fun operar(cuentaId: Long, deposito: Boolean, monto: BigDecimal): Mensaje =
        llamar("POST", "operacion", mapOf("cuentaId" to cuentaId, "tipo" to if (deposito) "DEPOSITO" else "RETIRO", "monto" to monto))

    suspend fun monedas(): List<String> = llamar("GET", "monedas")

    suspend fun convertir(cuentaId: Long, moneda: String): Conversion =
        llamar("GET", "conversion", consulta = mapOf("cuentaId" to cuentaId.toString(), "moneda" to moneda))

    /** Envía el texto leído del QR (EUREKABANK|PAY|token, enlace o token) para validarlo. */
    suspend fun validarQr(contenido: String): QrValidado =
        llamar("GET", "qr", consulta = mapOf("contenido" to contenido))

    suspend fun pagar(qr: QrValidado, cuentaId: Long, importe: BigDecimal): Pago =
        llamar<Pago>("POST", "pagos", mapOf(
            "token" to qr.token, "cuentaId" to cuentaId, "importe" to importe,
            "claveIdempotencia" to qr.claveIdempotencia
        )).also { ultimoPago = it }

    suspend fun pagos(): List<Pago> = llamar("GET", "pagos")

    /** Códigos QR de los comercios para mostrarlos al cliente (solo ADMIN). */
    suspend fun codigosQr(): List<CodigoQr> = llamar("GET", "qr/codigos")

    /**
     * Agencias (endpoint público /api/agencias) como texto JSON para pasarlo al mapa.
     * Las descarga la app y no el WebView: así no influyen CORS ni la página de aviso de ngrok.
     */
    suspend fun agenciasJson(): String = withContext(Dispatchers.IO) {
        val peticion = Request.Builder().url(urlAgencias)
            .header("ngrok-skip-browser-warning", "true")
            .header("Accept", "application/json")
            .build()
        try {
            http.newCall(peticion).execute().use { r ->
                val texto = r.body?.string().orEmpty()
                if (!r.isSuccessful) throw ApiException(mensajeError(texto, r.code), r.code)
                // Se valida y se vuelve a serializar: el texto se inserta como literal en JavaScript.
                gson.toJson(JsonParser.parseString(texto).asJsonArray)
            }
        } catch (e: IOException) {
            throw ApiException("No se pudo conectar con el servidor EurekaBank ($urlBase). Verifica que Payara esté encendido.", 0)
        } catch (e: IllegalStateException) {
            throw ApiException("El servidor no devolvió la lista de agencias.", 0)
        } catch (e: com.google.gson.JsonParseException) {
            throw ApiException("El servidor no devolvió la lista de agencias.", 0)
        }
    }

    // ------------------------------------------------------------------ HTTP

    private suspend inline fun <reified T> llamar(
        metodo: String, ruta: String, cuerpo: Any? = null, consulta: Map<String, String> = emptyMap()
    ): T = withContext(Dispatchers.IO) {
        val url = raiz.newBuilder().addPathSegments(ruta).apply {
            consulta.forEach { (k, v) -> addQueryParameter(k, v) }
        }.build()
        val peticion = Request.Builder()
            .url(url)
            .header("X-EurekaBank-Client", "movil")
            .header("ngrok-skip-browser-warning", "true")   // túnel ngrok gratuito: evita su página de aviso
            .header("Accept", "application/json")
            .method(metodo, if (metodo == "POST") gson.toJson(cuerpo ?: emptyMap<String, Any>()).toRequestBody(json) else null)
            .build()
        try {
            http.newCall(peticion).execute().use { r ->
                val texto = r.body?.string().orEmpty()
                if (!r.isSuccessful) throw ApiException(mensajeError(texto, r.code), r.code)
                if (r.code == 204 || T::class == Unit::class) return@withContext Unit as T
                gson.fromJson<T>(texto, object : TypeToken<T>() {}.type)
            }
        } catch (e: IOException) {
            throw ApiException("No se pudo conectar con el servidor EurekaBank ($urlBase). Verifica que Payara esté encendido.", 0)
        }
    }

    private fun mensajeError(texto: String, codigo: Int): String =
        try {
            JsonParser.parseString(texto).asJsonObject.get("error").asString
        } catch (_: Exception) {
            "El servidor respondió con un error (HTTP $codigo)."
        }
}
