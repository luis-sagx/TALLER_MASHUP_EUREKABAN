<%@ include file="/WEB-INF/views/fragments/header.jspf" %>
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"
      integrity="sha256-p4NxAoJBhIIN+hmNHrzRCf9tD/miZyoHS5obTRR9BMY=" crossorigin="anonymous">
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/mapa.css">

<section class="page-heading">
    <p class="eyebrow">AGENCIAS</p>
    <h1>Encuentra tu agencia</h1>
    <p class="muted">Ubícate en el mapa, elige una agencia y compara las rutas para llegar.</p>
</section>

<div class="mapa-layout">
    <aside class="panel mapa-panel">
        <div class="mapa-paso">
            <p class="eyebrow">1 · TU UBICACIÓN</p>
            <button id="btnUbicacion" type="button" class="button primary full">Usar mi ubicación actual</button>
            <output id="estadoUbicacion" class="muted small">También puedes tocar el mapa para marcar dónde estás.</output>
        </div>

        <div class="mapa-paso">
            <p class="eyebrow">2 · AGENCIA</p>
            <label>Agencia de destino
                <select id="agencia">
                    <option value="">Cargando agencias…</option>
                </select>
            </label>
            <div id="datosAgencia" class="mapa-agencia" hidden></div>
        </div>

        <div class="mapa-paso">
            <p class="eyebrow">3 · RUTA</p>
            <label>Criterio para elegir la ruta
                <select id="criterio">
                    <option value="tiempo">Ruta más rápida</option>
                    <option value="distancia">Ruta más corta</option>
                </select>
            </label>
            <button id="btnRutas" type="button" class="button primary full">Calcular rutas</button>
            <div id="resultadosRutas" class="mapa-rutas" aria-live="polite"></div>
            <div id="instrucciones"></div>
        </div>
    </aside>

    <section class="mapa-contenedor">
        <div id="map" data-api="${pageContext.request.contextPath}/api/agencias"
             role="application" aria-label="Mapa de agencias de EurekaBank"></div>
        <p class="muted small mapa-nota">Tiempos estimados por OSRM sin tráfico en tiempo real. Rutas en automóvil.</p>
    </section>
</div>

<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"
        integrity="sha256-20nQCchB9co0qIjJZRGuk2/Z9VM+kNiyxNV1lvTlZBo=" crossorigin="anonymous"></script>
<script src="${pageContext.request.contextPath}/js/mapa.js"></script>
<%@ include file="/WEB-INF/views/fragments/footer.jspf" %>
