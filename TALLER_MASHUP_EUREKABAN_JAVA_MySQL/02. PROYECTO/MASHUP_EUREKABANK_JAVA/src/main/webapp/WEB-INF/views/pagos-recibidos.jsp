<%@ include file="/WEB-INF/views/fragments/header.jspf" %><%@ taglib prefix="c" uri="jakarta.tags.core" %>
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/pagos-qr.css">

<section class="page-heading">
    <p class="eyebrow">ADMINISTRACIÓN</p>
    <h1>Pagos QR recibidos</h1>
    <p class="muted">Quién pagó, desde qué cuenta, a qué comercio y cuánto.</p>
</section>

<section class="qr-resumen">
    <div class="panel"><p class="eyebrow">PAGOS</p><p class="qr-cifra">${pagos.size()}</p></div>
    <div class="panel"><p class="eyebrow">TOTAL RECIBIDO</p><p class="qr-cifra">USD <c:out value="${totalRecibido}"/></p></div>
    <div class="panel"><p class="eyebrow">CLIENTES</p><p class="qr-cifra"><c:out value="${clientesDistintos}"/></p></div>
</section>

<section class="panel">
    <c:choose>
        <c:when test="${empty pagos}">
            <p class="muted">Todavía no hay pagos QR.</p>
        </c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead>
                    <tr><th>Fecha</th><th>Cliente</th><th>Cuenta origen</th><th>Comercio</th><th class="qr-num">Importe</th><th>Estado</th><th>Comprobante</th></tr>
                    </thead>
                    <tbody>
                    <c:forEach var="p" items="${pagos}">
                        <c:url var="urlComprobante" value="/pago/comprobante">
                            <c:param name="referencia" value="${p.referencia}"/>
                        </c:url>
                        <tr>
                            <td><c:out value="${p.fechaPagoTexto}"/></td>
                            <td><strong><c:out value="${p.cliente.nombreCompleto}"/></strong><br><span class="muted small">CI <c:out value="${p.cliente.identificacion}"/></span></td>
                            <td class="qr-mono"><c:out value="${p.cuentaOrigen.numeroCuenta}"/></td>
                            <td><c:out value="${p.establecimiento.nombre}"/></td>
                            <td class="qr-num"><strong><c:out value="${p.moneda}"/> <c:out value="${p.importe}"/></strong></td>
                            <td><c:out value="${p.estado}"/></td>
                            <td><a class="text-link" href="${urlComprobante}">Ver</a></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>
<%@ include file="/WEB-INF/views/fragments/footer.jspf" %>
