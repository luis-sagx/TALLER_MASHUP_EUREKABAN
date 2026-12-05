<%@ include file="/WEB-INF/views/fragments/header.jspf" %><%@ taglib prefix="c" uri="jakarta.tags.core" %>
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/pagos-qr.css">

<section class="page-heading">
    <p class="eyebrow">PAGOS QR</p>
    <h1>Confirmar pago</h1>
    <p class="muted">Revise a quién paga y el importe antes de confirmar.</p>
</section>

<section class="panel qr-panel">
    <div class="qr-comercio" aria-label="Establecimiento receptor">
        <p class="eyebrow">VA A PAGAR A</p>
        <p class="qr-comercio-nombre"><c:out value="${establecimiento.nombre}"/></p>
        <p class="muted">RUC <c:out value="${establecimiento.ruc}"/></p>
        <p class="muted"><c:out value="${establecimiento.direccion}"/></p>
    </div>

    <c:choose>
        <c:when test="${empty cuentas}">
            <div class="alert error">No tiene cuentas activas para realizar el pago.</div>
            <a class="text-link" href="${pageContext.request.contextPath}/pago-qr">Volver</a>
        </c:when>
        <c:otherwise>
            <form id="formPago" method="POST" action="${pageContext.request.contextPath}/pago/confirmar" class="stack">
                <input type="hidden" name="token" value="<c:out value='${token}'/>">
                <input type="hidden" name="claveIdempotencia" value="<c:out value='${claveIdempotencia}'/>">

                <label>Cuenta de origen
                    <select name="idCuenta" required>
                        <c:forEach var="cuenta" items="${cuentas}">
                            <option value="${cuenta.idCuenta}"><c:out value="${cuenta.tipo}"/> <c:out value="${cuenta.numeroCuenta}"/> · saldo <c:out value="${cuenta.moneda}"/> <c:out value="${cuenta.saldo}"/></option>
                        </c:forEach>
                    </select>
                </label>

                <label>Importe (USD)
                    <input type="number" name="importe" inputmode="decimal"
                           min="0.01" max="9999999999999.99" step="0.01" required>
                </label>

                <p class="muted small">El pago se debita de inmediato de la cuenta seleccionada.</p>

                <div class="qr-acciones">
                    <a class="text-link" href="${pageContext.request.contextPath}/pago-qr">Cancelar</a>
                    <button type="submit" id="btnConfirmar" class="button primary">Confirmar pago</button>
                </div>
            </form>
            <script>
                // Evita el doble clic (el servidor igual rechaza duplicados).
                document.getElementById("formPago").addEventListener("submit", () => {
                    const b = document.getElementById("btnConfirmar");
                    b.disabled = true;
                    b.textContent = "Procesando…";
                });
            </script>
        </c:otherwise>
    </c:choose>
</section>
<%@ include file="/WEB-INF/views/fragments/footer.jspf" %>
