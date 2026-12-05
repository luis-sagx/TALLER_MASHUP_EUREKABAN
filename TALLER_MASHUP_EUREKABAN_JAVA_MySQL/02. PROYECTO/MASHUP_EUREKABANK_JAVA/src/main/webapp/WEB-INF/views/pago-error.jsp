<%@ include file="/WEB-INF/views/fragments/header.jspf" %><%@ taglib prefix="c" uri="jakarta.tags.core" %>
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/pagos-qr.css">

<section class="page-heading">
    <p class="eyebrow">PAGOS QR</p>
    <h1>No se realizó el pago</h1>
</section>

<section class="panel qr-panel">
    <div class="alert error" role="alert"><c:out value="${mensaje}"/></div>
    <div class="qr-acciones">
        <a class="text-link" href="${pageContext.request.contextPath}/pagos/historial">Ver historial</a>
        <a class="button primary" href="${pageContext.request.contextPath}/pago-qr">Escanear de nuevo</a>
    </div>
</section>
<%@ include file="/WEB-INF/views/fragments/footer.jspf" %>
