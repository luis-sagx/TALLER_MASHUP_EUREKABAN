<%@ include file="/WEB-INF/views/fragments/header.jspf" %>
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/pagos-qr.css">
<script src="https://unpkg.com/html5-qrcode@2.3.8/html5-qrcode.min.js"
        integrity="sha384-c9d8RFSL+u3exBOJ4Yp3HUJXS4znl9f+z66d1y54ig+ea249SpqR+w1wyvXz/lk+" crossorigin="anonymous"></script>

<section class="page-heading">
    <p class="eyebrow">PAGOS QR</p>
    <h1>Pagar con código QR</h1>
    <p class="muted">Apunte la cámara al código QR del establecimiento.</p>
</section>

<section class="panel qr-panel">
    <div id="reader" class="qr-reader"></div>
    <div id="mensaje" class="alert error" role="alert" hidden></div>

    <details class="qr-manual">
        <summary>¿No funciona la cámara? Ingrese el código manualmente</summary>
        <form id="formManual" class="stack">
            <label>Código del establecimiento
                <input type="text" id="tokenManual" autocomplete="off" spellcheck="false"
                       placeholder="ej. 3f1c9a2e-5b7d-4e8a-9c6f-1a2b3c4d5e6f" required>
            </label>
            <button type="submit" class="button primary full">Buscar establecimiento</button>
        </form>
    </details>
</section>

<script>
    const baseUrl = "${pageContext.request.contextPath}";
    const mensaje = document.getElementById("mensaje");

    function mostrarMensaje(texto) {
        mensaje.textContent = texto;
        mensaje.hidden = false;
    }

    // El QR contiene: EUREKABANK|PAY|<token>
    function procesarQR(contenido) {
        const partes = contenido.trim().split("|");
        if (partes.length !== 3 || partes[0] !== "EUREKABANK" || partes[1] !== "PAY") {
            mostrarMensaje("Este código QR no es de EurekaBank.");
            return false;
        }
        window.location.href = baseUrl + "/pago/qr?token=" + encodeURIComponent(partes[2]);
        return true;
    }

    if (typeof Html5QrcodeScanner !== "undefined") {
        const scanner = new Html5QrcodeScanner("reader", { fps: 10, qrbox: { width: 250, height: 250 } });
        scanner.render(
            (texto) => { if (procesarQR(texto)) { scanner.clear(); } },
            () => {}
        );
    } else {
        mostrarMensaje("No se pudo cargar el lector de QR. Use el ingreso manual.");
    }

    document.getElementById("formManual").addEventListener("submit", (e) => {
        e.preventDefault();
        procesarQR("EUREKABANK|PAY|" + document.getElementById("tokenManual").value);
    });
</script>
<%@ include file="/WEB-INF/views/fragments/footer.jspf" %>
