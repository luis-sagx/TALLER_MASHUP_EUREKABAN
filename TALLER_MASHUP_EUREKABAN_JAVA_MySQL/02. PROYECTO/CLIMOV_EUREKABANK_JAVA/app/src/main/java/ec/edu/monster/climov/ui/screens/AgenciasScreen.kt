package ec.edu.monster.climov.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import ec.edu.monster.climov.data.ApiException
import ec.edu.monster.climov.data.EurekaApi
import ec.edu.monster.climov.ui.Cargando
import ec.edu.monster.climov.ui.ErrorConReintento
import ec.edu.monster.climov.ui.Pantalla
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Mashup de agencias: el mapa (Leaflet + OpenStreetMap + OSRM) está en assets/mapa_agencias.html.
 * La página se carga con la URL del servidor como base, así consulta /api/agencias en el mismo origen.
 * La app obtiene la ubicación del teléfono y se la pasa a la página.
 */
@Composable
fun AgenciasScreen(alVolver: () -> Unit) {
    val contexto = LocalContext.current
    var permisoResuelto by remember { mutableStateOf(tienePermiso(contexto)) }
    var ubicacion by remember { mutableStateOf<Location?>(null) }
    var ubicacionLista by remember { mutableStateOf(false) }
    var agencias by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var intento by remember { mutableStateOf(0) }
    LaunchedEffect(intento) {
        error = null
        try { agencias = EurekaApi.agenciasJson() } catch (e: ApiException) { error = e.message }
    }

    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        permisoResuelto = true
    }
    LaunchedEffect(Unit) {
        if (!permisoResuelto) pedirPermiso.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }
    LaunchedEffect(permisoResuelto) {
        if (permisoResuelto) {
            ubicacion = if (tienePermiso(contexto)) withTimeoutOrNull(8_000) { ubicacionActual(contexto) } else null
            ubicacionLista = true
        }
    }

    Pantalla("Agencias cercanas", alVolver) { padding ->
        error?.let { ErrorConReintento(it) { intento++ }; return@Pantalla }
        val datos = agencias
        if (!ubicacionLista || datos == null) { Cargando(); return@Pantalla }
        val html = remember { contexto.assets.open("mapa_agencias.html").bufferedReader().use { it.readText() } }
        val lat = ubicacion?.latitude?.toString() ?: "null"
        val lon = ubicacion?.longitude?.toString() ?: "null"
        AndroidView(
            modifier = Modifier.padding(padding).fillMaxSize(),
            factory = { ctx ->
                @SuppressLint("SetJavaScriptEnabled")
                val web = WebView(ctx).apply {
                    // Sin esto el WebView mide lo que su contenido (WRAP_CONTENT) y el mapa, que usa
                    // alturas en %, queda con 0 px: solo se veía una franja con el texto de estado.
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView, url: String?) {
                            view.evaluateJavascript("iniciar($datos, $lat, $lon);", null)
                        }
                    }
                    loadDataWithBaseURL(EurekaApi.urlBase, html, "text/html", "UTF-8", null)
                }
                web
            }
        )
    }
}

private fun tienePermiso(contexto: Context) =
    ContextCompat.checkSelfPermission(contexto, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(contexto, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

@SuppressLint("MissingPermission")
private suspend fun ubicacionActual(contexto: Context): Location? {
    val lm = contexto.getSystemService(LocationManager::class.java) ?: return null
    val proveedor = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        .firstOrNull { lm.isProviderEnabled(it) } ?: return null
    return suspendCancellableCoroutine { cont ->
        val cancelar = CancellationSignal()
        cont.invokeOnCancellation { cancelar.cancel() }
        LocationManagerCompat.getCurrentLocation(lm, proveedor, cancelar, ContextCompat.getMainExecutor(contexto)) { loc ->
            if (cont.isActive) cont.resume(loc ?: lm.getLastKnownLocation(proveedor))
        }
    }
}
