<%@ include file="/WEB-INF/views/fragments/header.jspf" %><%@ taglib prefix="c" uri="jakarta.tags.core" %>
<section class="hero"><div><p class="eyebrow">PANEL PERSONAL</p><h1>Hola, <c:out value="${cliente.nombre}"/>.</h1><p class="muted">Tus servicios bancarios y herramientas de conversión.</p></div><span class="badge">Sesión protegida</span></section>
<c:if test="${sessionScope.rol == 'ADMIN'}">
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/pagos-qr.css">
<section class="panel">
    <div class="section-heading"><div><p class="eyebrow">ADMINISTRACIÓN</p><h2>Códigos QR de los comercios</h2><p class="muted">El cliente escanea estos códigos desde <strong>Pagar con QR</strong> para pagar al comercio.</p></div><a class="button primary" href="${pageContext.request.contextPath}/admin/pagos">Ver pagos recibidos</a></div>
    <c:choose>
        <c:when test="${empty codigosQR}"><p class="muted">No hay códigos QR activos.</p></c:when>
        <c:otherwise>
            <div class="qr-galeria">
                <c:forEach var="qr" items="${codigosQR}">
                    <figure class="qr-tarjeta">
                        <img src="${pageContext.request.contextPath}/qr/imagen?id=${qr.idQR}" width="220" height="220" alt="Código QR de <c:out value='${qr.establecimiento.nombre}'/>">
                        <figcaption>
                            <strong><c:out value="${qr.establecimiento.nombre}"/></strong>
                            <span class="muted small">RUC <c:out value="${qr.establecimiento.ruc}"/></span>
                            <span class="qr-mono small"><c:out value="${qr.token}"/></span>
                        </figcaption>
                    </figure>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
</section>
</c:if>
<section class="cards"><a class="card feature" href="${pageContext.request.contextPath}/cuentas"><span class="icon">$</span><h2>Mis cuentas</h2><p>Consulta saldos y registra depósitos o retiros de demostración.</p><strong>Ver cuentas →</strong></a><a class="card feature" href="${pageContext.request.contextPath}/movimientos"><span class="icon">↕</span><h2>Movimientos</h2><p>Revisa las operaciones registradas en tus cuentas.</p><strong>Ver movimientos →</strong></a><a class="card feature accent" href="${pageContext.request.contextPath}/conversion"><span class="icon">⇄</span><h2>Conversión</h2><p>Consulta el equivalente de un saldo con tasas de Frankfurter.</p><strong>Convertir saldo →</strong></a><a class="card feature" href="${pageContext.request.contextPath}/pago-qr"><span class="icon">▦</span><h2>Pagar con QR</h2><p>Escanea el código QR de un comercio y paga desde tu cuenta.</p><strong>Escanear QR →</strong></a><a class="card feature" href="${pageContext.request.contextPath}/pagos/historial"><span class="icon">≡</span><h2>Historial de pagos</h2><p>Consulta tus pagos QR y descarga sus comprobantes.</p><strong>Ver pagos →</strong></a><a class="card feature" href="${pageContext.request.contextPath}/agencias"><span class="icon">⌖</span><h2>Agencias</h2><p>Encuentra la agencia más cercana y la mejor ruta para llegar.</p><strong>Ver mapa →</strong></a></section>
<section class="panel"><div class="section-heading"><div><p class="eyebrow">RESUMEN</p><h2>Tus cuentas</h2></div><a class="text-link" href="${pageContext.request.contextPath}/cuentas">Ver todas</a></div><c:choose><c:when test="${empty cuentas}"><p class="muted">No tienes cuentas registradas.</p></c:when><c:otherwise><div class="table-wrap"><table><thead><tr><th>Número</th><th>Tipo</th><th>Saldo disponible</th><th>Estado</th></tr></thead><tbody><c:forEach var="cuenta" items="${cuentas}"><tr><td><c:out value="${cuenta.numeroCuenta}"/></td><td><c:out value="${cuenta.tipo}"/></td><td><strong><c:out value="${cuenta.moneda}"/> <c:out value="${cuenta.saldo}"/></strong></td><td><c:out value="${cuenta.estado}"/></td></tr></c:forEach></tbody></table></div></c:otherwise></c:choose></section>
<%@ include file="/WEB-INF/views/fragments/footer.jspf" %>
