// =====================================================================
// EurekaBank - Mashup de agencias y mejor ruta (Parte 3 del taller)
// Integra: Geolocation API (navegador) + /api/agencias (SQL Server vía ASP.NET Core)
//          + OSRM (rutas) + Leaflet/OpenStreetMap (mapa).
// =====================================================================
(function () {
    'use strict';

    const OSRM_URL = 'https://router.project-osrm.org/route/v1/driving/';
    const OSRM_TIMEOUT_MS = 15000;
    const QUITO = [-0.180653, -78.467834];   // vista inicial, NO es la ubicación del cliente

    const COLOR_RUTA = '#0e805b';        // --green de estilos.css
    const COLOR_ALTERNATIVA = '#8aa39a';

    // ------------------------------------------------------------------
    // Elementos de la página
    // ------------------------------------------------------------------
    const elMapa = document.getElementById('map');
    const elEstado = document.getElementById('estadoUbicacion');
    const elAgencia = document.getElementById('agencia');
    const elDatos = document.getElementById('datosAgencia');
    const elCriterio = document.getElementById('criterio');
    const elRutas = document.getElementById('resultadosRutas');
    const elInstrucciones = document.getElementById('instrucciones');
    const btnUbicacion = document.getElementById('btnUbicacion');
    const btnRutas = document.getElementById('btnRutas');

    if (typeof L === 'undefined') {
        elEstado.textContent = 'No se pudo cargar el mapa. Revise su conexión a internet.';
        return;
    }

    // ------------------------------------------------------------------
    // 1. Inicializar el mapa
    // ------------------------------------------------------------------
    const mapa = L.map('map').setView(QUITO, 12);
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
        maxZoom: 19,
        attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
    }).addTo(mapa);

    let ubicacionCliente = null;      // [lat, lng]
    let marcadorCliente = null;
    let agencias = [];
    const marcadoresAgencia = new Map();  // idAgencia -> marcador
    let capasRutas = [];
    let rutasDisponibles = [];

    // ------------------------------------------------------------------
    // Utilidades
    // ------------------------------------------------------------------
    function escapeHTML(valor) {
        return String(valor ?? '').replace(/[&<>"']/g, c => ({
            '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
        })[c]);
    }

    function posicionDe(agencia) {
        return [Number(agencia.latitud), Number(agencia.longitud)];
    }

    // Distancia en línea recta (km), solo para ordenar las agencias por cercanía.
    function distanciaKm([lat1, lon1], [lat2, lon2]) {
        const rad = g => g * Math.PI / 180;
        const dLat = rad(lat2 - lat1);
        const dLon = rad(lon2 - lon1);
        const a = Math.sin(dLat / 2) ** 2 +
                  Math.cos(rad(lat1)) * Math.cos(rad(lat2)) * Math.sin(dLon / 2) ** 2;
        return 6371 * 2 * Math.asin(Math.sqrt(a));
    }

    function formatoKm(metros) {
        return (metros / 1000).toLocaleString('es-EC', { minimumFractionDigits: 1, maximumFractionDigits: 1 }) + ' km';
    }

    function formatoTiempo(segundos) {
        const minutos = Math.max(1, Math.round(segundos / 60));
        if (minutos < 60) {
            return minutos + ' min';
        }
        return Math.floor(minutos / 60) + ' h ' + (minutos % 60) + ' min';
    }

    function agenciaSeleccionada() {
        return agencias.find(a => String(a.idAgencia) === elAgencia.value);
    }

    function mensajeRutas(texto) {
        elRutas.replaceChildren();
        elInstrucciones.replaceChildren();
        const p = document.createElement('p');
        p.className = 'muted small';
        p.textContent = texto;
        elRutas.appendChild(p);
    }

    // ------------------------------------------------------------------
    // 2. Ubicación del cliente (GPS o tocando el mapa)
    // ------------------------------------------------------------------
    const iconoCliente = L.divIcon({ className: '', html: '<div class="mapa-yo"></div>', iconSize: [18, 18] });

    function fijarUbicacion(latlng, origen) {
        ubicacionCliente = latlng;
        if (marcadorCliente) {
            marcadorCliente.setLatLng(latlng);
        } else {
            marcadorCliente = L.marker(latlng, { icon: iconoCliente, zIndexOffset: 1000, title: 'Mi ubicación' })
                .addTo(mapa)
                .bindPopup('<b>Mi ubicación</b>');
        }
        elEstado.textContent = origen === 'gps'
            ? 'Ubicación obtenida. Puedes tocar el mapa para corregirla.'
            : 'Ubicación marcada en el mapa.';
        ordenarAgenciasPorCercania();
        limpiarRutas();
        elRutas.replaceChildren();
        elInstrucciones.replaceChildren();
    }

    function obtenerUbicacion() {
        if (!navigator.geolocation) {
            elEstado.textContent = 'Tu navegador no permite obtener la ubicación. Toca el mapa para marcarla.';
            return;
        }
        elEstado.textContent = 'Obteniendo ubicación…';
        btnUbicacion.disabled = true;

        navigator.geolocation.getCurrentPosition(
            pos => {
                btnUbicacion.disabled = false;
                const latlng = [pos.coords.latitude, pos.coords.longitude];
                fijarUbicacion(latlng, 'gps');
                mapa.setView(latlng, 14);
            },
            error => {
                btnUbicacion.disabled = false;
                const mensajes = {
                    [error.PERMISSION_DENIED]: 'No autorizaste el acceso a tu ubicación.',
                    [error.POSITION_UNAVAILABLE]: 'No se pudo determinar tu ubicación.',
                    [error.TIMEOUT]: 'Se agotó el tiempo para obtener tu ubicación.'
                };
                // MAP06: se informa y se ofrece la alternativa manual.
                elEstado.textContent = (mensajes[error.code] || 'Error de geolocalización.') +
                    ' Toca el mapa para marcar dónde estás.';
            },
            { enableHighAccuracy: true, timeout: 15000, maximumAge: 0 }
        );
    }

    btnUbicacion.addEventListener('click', obtenerUbicacion);
    mapa.on('click', e => fijarUbicacion([e.latlng.lat, e.latlng.lng], 'manual'));

    // ------------------------------------------------------------------
    // 3. Agencias desde SQL Server (servicio REST de EurekaBank)
    // ------------------------------------------------------------------
    async function cargarAgencias() {
        try {
            const respuesta = await fetch(elMapa.dataset.api, { headers: { 'Accept': 'application/json' } });
            if (!respuesta.ok) {
                throw new Error('HTTP ' + respuesta.status);
            }
            agencias = await respuesta.json();
        } catch (error) {
            console.error('Error al cargar agencias', error);
            elAgencia.replaceChildren(new Option('No se pudieron cargar las agencias', ''));
            return;
        }

        if (agencias.length === 0) {
            elAgencia.replaceChildren(new Option('No hay agencias disponibles', ''));
            return;
        }

        const limites = [];
        agencias.forEach(a => {
            const posicion = posicionDe(a);
            limites.push(posicion);
            const marcador = L.marker(posicion, { title: a.nombre })
                .addTo(mapa)
                .bindPopup('<b>' + escapeHTML(a.nombre) + '</b><br>' + escapeHTML(a.direccion));
            marcador.on('click', () => {
                elAgencia.value = String(a.idAgencia);
                mostrarAgencia();
            });
            marcadoresAgencia.set(String(a.idAgencia), marcador);
        });
        llenarSelector(agencias.map(a => ({ agencia: a, km: null })));
        mapa.fitBounds(limites, { padding: [40, 40] });
    }

    function llenarSelector(lista) {
        const actual = elAgencia.value;
        const opciones = [new Option('Seleccione una agencia', '')];
        lista.forEach(({ agencia, km }) => {
            const texto = agencia.nombre + (km === null ? ' - ' + agencia.ciudad : ' · ' + formatoKm(km * 1000));
            opciones.push(new Option(texto, String(agencia.idAgencia)));
        });
        elAgencia.replaceChildren(...opciones);
        elAgencia.value = actual;
    }

    // Con la ubicación conocida: ordena por cercanía y propone la más cercana.
    function ordenarAgenciasPorCercania() {
        if (!ubicacionCliente || agencias.length === 0) {
            return;
        }
        const lista = agencias
            .map(a => ({ agencia: a, km: distanciaKm(ubicacionCliente, posicionDe(a)) }))
            .sort((x, y) => x.km - y.km);
        llenarSelector(lista);
        if (!elAgencia.value) {
            elAgencia.value = String(lista[0].agencia.idAgencia);
            mostrarAgencia();
            elEstado.textContent += ' La agencia más cercana es ' + lista[0].agencia.nombre + '.';
        }
    }

    // ------------------------------------------------------------------
    // 4. Datos de la agencia seleccionada
    // ------------------------------------------------------------------
    function mostrarAgencia() {
        const agencia = agenciaSeleccionada();
        limpiarRutas();
        elRutas.replaceChildren();
        elInstrucciones.replaceChildren();
        if (!agencia) {
            elDatos.hidden = true;
            return;
        }

        const filas = [
            ['strong', agencia.nombre],
            ['p', agencia.direccion + ', ' + agencia.ciudad],
            ['p', 'Teléfono: ' + (agencia.telefono || 'No disponible')],
            ['p', 'Horario: ' + (agencia.horario || 'No disponible')],
            ['p', 'Servicios: ' + (agencia.servicios || 'No disponibles')]
        ];
        elDatos.replaceChildren(...filas.map(([etiqueta, texto]) => {
            const el = document.createElement(etiqueta);
            el.textContent = texto;
            return el;
        }));
        elDatos.hidden = false;

        const marcador = marcadoresAgencia.get(String(agencia.idAgencia));
        if (marcador) {
            marcador.openPopup();
        }
        if (ubicacionCliente) {
            mapa.fitBounds([ubicacionCliente, posicionDe(agencia)], { padding: [50, 50] });
        } else {
            mapa.setView(posicionDe(agencia), 15);
        }
    }

    elAgencia.addEventListener('change', mostrarAgencia);

    // ------------------------------------------------------------------
    // 5. Rutas alternativas con OSRM (recibe longitud,latitud)
    // ------------------------------------------------------------------
    async function calcularRutas() {
        if (!ubicacionCliente) {
            mensajeRutas('Primero indica tu ubicación: usa el botón o toca el mapa.');
            return;
        }
        const agencia = agenciaSeleccionada();
        if (!agencia) {
            mensajeRutas('Selecciona una agencia de destino.');
            return;
        }

        const [latO, lonO] = ubicacionCliente;
        const [latD, lonD] = posicionDe(agencia);
        const url = OSRM_URL + lonO + ',' + latO + ';' + lonD + ',' + latD +
            '?alternatives=true&overview=full&geometries=geojson&steps=true';

        mensajeRutas('Calculando rutas…');
        btnRutas.disabled = true;
        const control = new AbortController();
        const temporizador = setTimeout(() => control.abort(), OSRM_TIMEOUT_MS);

        try {
            const respuesta = await fetch(url, { signal: control.signal });
            if (!respuesta.ok) {
                throw new Error('OSRM respondió ' + respuesta.status);
            }
            const datos = await respuesta.json();
            if (datos.code !== 'Ok' || !datos.routes || datos.routes.length === 0) {
                mensajeRutas('No se encontró una ruta en auto hasta esa agencia desde tu ubicación.');
                return;
            }
            mostrarRutas(datos.routes);
        } catch (error) {
            // MAP11: el servicio de rutas falla, pero el resto de la página sigue funcionando.
            console.error('Error al calcular rutas', error);
            mensajeRutas(error.name === 'AbortError'
                ? 'El servicio de rutas tardó demasiado. Intenta nuevamente.'
                : 'El servicio de rutas no está disponible en este momento. Intenta nuevamente.');
        } finally {
            clearTimeout(temporizador);
            btnRutas.disabled = false;
        }
    }

    btnRutas.addEventListener('click', calcularRutas);

    // ------------------------------------------------------------------
    // 6. Mostrar y comparar las rutas
    // ------------------------------------------------------------------
    function indiceMejor(rutas, criterio) {
        const valor = r => criterio === 'distancia' ? r.distance : r.duration;
        return rutas.reduce((mejor, r, i) => valor(r) < valor(rutas[mejor]) ? i : mejor, 0);
    }

    function mostrarRutas(rutas) {
        rutasDisponibles = rutas;
        const rapida = indiceMejor(rutas, 'tiempo');
        const corta = indiceMejor(rutas, 'distancia');

        elRutas.replaceChildren();
        if (rutas.length === 1) {
            const nota = document.createElement('p');
            nota.className = 'muted small';
            nota.textContent = 'OSRM encontró una sola ruta para este trayecto.';
            elRutas.appendChild(nota);
        }

        rutas.forEach((ruta, i) => {
            const tarjeta = document.createElement('button');
            tarjeta.type = 'button';
            tarjeta.className = 'mapa-ruta';
            tarjeta.setAttribute('aria-pressed', 'false');
            tarjeta.dataset.indice = String(i);

            const titulo = document.createElement('span');
            titulo.className = 'mapa-ruta-titulo';
            titulo.textContent = 'Ruta ' + (i + 1);

            const tiempo = document.createElement('span');
            tiempo.className = 'mapa-ruta-tiempo';
            tiempo.textContent = formatoTiempo(ruta.duration);

            const distancia = document.createElement('span');
            distancia.className = 'mapa-ruta-distancia';
            distancia.textContent = formatoKm(ruta.distance);

            const etiquetas = document.createElement('span');
            etiquetas.className = 'mapa-etiquetas';
            if (rutas.length > 1 && i === rapida) {
                etiquetas.appendChild(etiqueta('Más rápida'));
            }
            if (rutas.length > 1 && i === corta) {
                etiquetas.appendChild(etiqueta('Más corta'));
            }

            tarjeta.append(titulo, tiempo, distancia, etiquetas);
            tarjeta.addEventListener('click', () => seleccionarRuta(i));
            elRutas.appendChild(tarjeta);
        });

        seleccionarRuta(indiceMejor(rutas, elCriterio.value));
    }

    function etiqueta(texto) {
        const span = document.createElement('span');
        span.className = 'mapa-etiqueta';
        span.textContent = texto;
        return span;
    }

    // ------------------------------------------------------------------
    // 7. Dibujar la ruta elegida (las alternativas quedan en gris)
    // ------------------------------------------------------------------
    function seleccionarRuta(indice) {
        limpiarRutas();

        rutasDisponibles.forEach((ruta, i) => {
            if (i === indice) {
                return;
            }
            const capa = L.geoJSON(ruta.geometry, {
                bubblingMouseEvents: false,   // tocar la ruta no debe mover "mi ubicación"
                style: { color: COLOR_ALTERNATIVA, weight: 5, opacity: 0.7, dashArray: '6 8' }
            }).addTo(mapa);
            capa.on('click', () => seleccionarRuta(i));
            capasRutas.push(capa);
        });

        const elegida = rutasDisponibles[indice];
        const linea = L.geoJSON(elegida.geometry, {
            bubblingMouseEvents: false,
            style: { color: COLOR_RUTA, weight: 7, opacity: 0.9 }
        }).addTo(mapa);
        capasRutas.push(linea);
        mapa.fitBounds(linea.getBounds(), { padding: [40, 40] });

        elRutas.querySelectorAll('.mapa-ruta').forEach(t =>
            t.setAttribute('aria-pressed', String(Number(t.dataset.indice) === indice)));

        elEstado.textContent = 'Ruta ' + (indice + 1) + ': ' + formatoKm(elegida.distance) +
            ', unos ' + formatoTiempo(elegida.duration) + '.';
        mostrarInstrucciones(elegida);
    }

    function limpiarRutas() {
        capasRutas.forEach(capa => mapa.removeLayer(capa));
        capasRutas = [];
    }

    // El criterio se puede cambiar sin volver a consultar OSRM.
    elCriterio.addEventListener('change', () => {
        if (rutasDisponibles.length > 0 && capasRutas.length > 0) {
            seleccionarRuta(indiceMejor(rutasDisponibles, elCriterio.value));
        }
    });

    // ------------------------------------------------------------------
    // 8. Instrucciones del recorrido (steps=true)
    // ------------------------------------------------------------------
    const MANIOBRAS = {
        'depart': 'Sal', 'arrive': 'Llegas a la agencia', 'turn': 'Gira', 'new name': 'Continúa',
        'continue': 'Continúa', 'merge': 'Incorpórate', 'on ramp': 'Toma la entrada',
        'off ramp': 'Toma la salida', 'fork': 'En la bifurcación, ve', 'end of road': 'Al final de la vía, gira',
        'roundabout': 'En el redondel, toma la salida', 'rotary': 'En el redondel, toma la salida',
        'roundabout turn': 'En el redondel, gira', 'exit roundabout': 'Sal del redondel',
        'exit rotary': 'Sal del redondel', 'notification': 'Continúa'
    };
    const DIRECCIONES = {
        'left': 'a la izquierda', 'right': 'a la derecha', 'slight left': 'ligeramente a la izquierda',
        'slight right': 'ligeramente a la derecha', 'sharp left': 'cerrado a la izquierda',
        'sharp right': 'cerrado a la derecha', 'straight': 'recto', 'uturn': 'en U'
    };

    function textoPaso(paso) {
        const m = paso.maneuver || {};
        let texto = MANIOBRAS[m.type] || 'Continúa';
        if (m.exit && (m.type === 'roundabout' || m.type === 'rotary')) {
            texto += ' ' + m.exit;
        } else if (m.modifier && m.type !== 'depart' && m.type !== 'arrive') {
            texto += ' ' + (DIRECCIONES[m.modifier] || '');
        }
        if (paso.name && m.type !== 'arrive') {
            texto += ' por ' + paso.name;
        }
        return texto.replace(/\s+/g, ' ').trim();
    }

    function mostrarInstrucciones(ruta) {
        elInstrucciones.replaceChildren();
        const pasos = (ruta.legs || []).flatMap(tramo => tramo.steps || []);
        if (pasos.length === 0) {
            return;
        }
        const detalles = document.createElement('details');
        detalles.className = 'mapa-instrucciones';
        const resumen = document.createElement('summary');
        resumen.textContent = 'Instrucciones paso a paso (' + pasos.length + ')';
        const lista = document.createElement('ol');
        pasos.forEach(paso => {
            const li = document.createElement('li');
            li.textContent = textoPaso(paso) + ' ';
            if (paso.distance > 0) {
                const dist = document.createElement('span');
                dist.textContent = paso.distance >= 1000 ? formatoKm(paso.distance) : Math.round(paso.distance) + ' m';
                li.appendChild(dist);
            }
            lista.appendChild(li);
        });
        detalles.append(resumen, lista);
        elInstrucciones.appendChild(detalles);
    }

    cargarAgencias().catch(error => console.error('Error inesperado al iniciar el mapa', error));
})();
