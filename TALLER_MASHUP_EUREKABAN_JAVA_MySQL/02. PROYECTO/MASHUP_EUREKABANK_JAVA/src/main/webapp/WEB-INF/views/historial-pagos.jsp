<%@ include file="/WEB-INF/views/fragments/header.jspf" %><%@ taglib prefix="c" uri="jakarta.tags.core" %>
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/pagos-qr.css">

<section class="page-heading hero">
    <div>
        <p class="eyebrow">PAGOS QR</p>
        <h1>Historial de pagos</h1>
        <p class="muted">Pagos realizados a establecimientos con código QR.</p>
    </div>
    <a class="button primary" href="${pageContext.request.contextPath}/pago-qr">Nuevo pago QR</a>
</section>

<section class="panel">
    <c:choose>
        <c:when test="${empty pagos}">
            <p class="muted">Todavía no ha realizado pagos con QR.</p>
        </c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead>
                    <tr><th>Fecha</th><th>Establecimiento</th><th class="qr-num">Importe</th><th>Estado</th><th>Comprobante</th></tr>
                    </thead>
                    <tbody>
                    <c:forEach var="p" items="${pagos}">
                        <c:url var="urlComprobante" value="/pago/comprobante">
                            <c:param name="referencia" value="${p.referencia}"/>
                        </c:url>
                        <tr>
                            <td><c:out value="${p.fechaPagoTexto}"/></td>
                            <td><c:out value="${p.establecimiento.nombre}"/></td>
                            <td class="qr-num"><strong><c:out value="${p.moneda}"/> <c:out value="${p.importe}"/></strong></td>
                            <td><c:out value="${p.estado}"/></td>
                            <td><a class="text-link qr-mono" href="${urlComprobante}"><c:out value="${p.referencia}"/></a></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>
<%@ include file="/WEB-INF/views/fragments/footer.jspf" %>
