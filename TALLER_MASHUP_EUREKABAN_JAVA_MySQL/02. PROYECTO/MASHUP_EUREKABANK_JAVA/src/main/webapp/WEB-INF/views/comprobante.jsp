<%@ include file="/WEB-INF/views/fragments/header.jspf" %><%@ taglib prefix="c" uri="jakarta.tags.core" %>
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/pagos-qr.css">

<section class="panel qr-panel qr-comprobante">
    <span class="badge">Pago <c:out value="${pago.estado}"/></span>
    <p class="qr-monto"><c:out value="${pago.moneda}"/> <c:out value="${pago.importe}"/></p>
    <p class="muted">Comprobante electrónico de pago QR</p>

    <dl class="qr-datos">
        <dt>Institución</dt>        <dd>EurekaBank</dd>
        <dt>Referencia</dt>         <dd class="qr-mono"><c:out value="${pago.referencia}"/></dd>
        <dt>Cliente</dt>            <dd><c:out value="${pago.cliente.nombreCompleto}"/></dd>
        <dt>Establecimiento</dt>    <dd><c:out value="${pago.establecimiento.nombre}"/></dd>
        <dt>RUC</dt>                <dd><c:out value="${pago.establecimiento.ruc}"/></dd>
        <dt>Tipo de operación</dt>  <dd>Pago QR</dd>
        <dt>Cuenta de origen</dt>   <dd class="qr-mono"><c:out value="${pago.cuentaOrigen.numeroCuenta}"/></dd>
        <dt>Fecha</dt>              <dd><c:out value="${pago.fechaPagoTexto}"/></dd>
    </dl>

    <div class="qr-acciones qr-no-imprimir">
        <a class="text-link" href="${pageContext.request.contextPath}/pagos/historial">Ver historial</a>
        <button type="button" class="button primary" onclick="window.print()">Imprimir</button>
    </div>
</section>
<%@ include file="/WEB-INF/views/fragments/footer.jspf" %>
