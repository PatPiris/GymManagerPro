<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <script src="<%= request.getContextPath() %>/dist/js/gym-ui.js" data-licencia="no"></script>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1, user-scalable=no">
    <title>GymManagerPro | Ingreso de alumnos</title>
    <link rel="icon" type="image/png" href="<%= request.getContextPath() %>/imagenes/favicon.png">

    <link rel="stylesheet" href="<%= request.getContextPath() %>/libs/fontawesome/css/all.min.css">
    <link rel="stylesheet" href="<%= request.getContextPath() %>/libs/bootstrap-4.6.0/css/bootstrap.min.css">
    <link rel="stylesheet" href="<%= request.getContextPath() %>/libs/adminlte/css/adminlte.min.css">

    <style>
        body {
            min-height: 100vh;
            background: linear-gradient(135deg, #1b2431 0%, #121824 100%);
            display: flex;
            align-items: center;
            justify-content: center;
        }
        .qr-card {
            width: 100%;
            max-width: 460px;
            border-radius: 18px;
            overflow: hidden;
            box-shadow: 0 10px 40px rgba(0,0,0,0.35);
        }
        .qr-card .card-header {
            background-color: #00E676;
            color: #10151d;
            text-align: center;
            padding: 1.5rem 1rem 1rem;
        }
        .qr-card .card-header h3 {
            margin: 0;
            font-weight: 700;
        }
        .qr-card .card-header small {
            color: #10151d;
            opacity: .8;
        }
        #lector-qr {
            width: 100%;
            border-radius: 10px;
            overflow: hidden;
            background: #000;
        }
        #estado-lectura {
            min-height: 48px;
        }
        .btn-volver {
            color: #ced4da;
        }
        .btn-volver:hover { color: #fff; }
    </style>
</head>
<body>

<div class="qr-card card">
    <div class="card-header">
        <h3><i class="fas fa-qrcode"></i> Ingreso Alumno</h3>
        <small>Escaneá tu código QR para entrar a tu progreso</small>
    </div>

    <div class="card-body bg-dark text-light p-3">

        <div id="lector-qr"></div>

        <div id="estado-lectura" class="text-center mt-3">
            <span class="text-muted"><i class="fas fa-camera"></i> Iniciando cámara…</span>
        </div>

        <div class="text-center mt-2">
            <button id="btnReintentar" class="btn btn-outline-light btn-sm d-none" onclick="reiniciarLector()">
                <i class="fas fa-redo"></i> Volver a intentar
            </button>
        </div>
    </div>

    <div class="card-footer bg-dark text-center border-top-0 pb-4">
        <a href="index.jsp" class="btn-volver small">
            <i class="fas fa-arrow-left"></i> Volver al login con usuario y contraseña
        </a>
    </div>
</div>

<script src="<%= request.getContextPath() %>/libs/html5-qrcode/html5-qrcode.min.js"></script>
<script>
    let html5QrCode = null;
    let procesando = false; // evita mandar el mismo QR varias veces mientras la cámara sigue leyendo

    function iniciarLector() {
        html5QrCode = new Html5Qrcode("lector-qr");

        const config = { fps: 10, qrbox: { width: 240, height: 240 } };

        html5QrCode.start(
            { facingMode: "environment" }, // cámara trasera en celulares
            config,
            onLecturaExitosa,
            onErrorLectura
        ).then(() => {
            document.getElementById('estado-lectura').innerHTML =
                '<span class="text-muted"><i class="fas fa-search"></i> Apuntá la cámara a tu QR</span>';
        }).catch(err => {
            mostrarError('No se pudo acceder a la cámara. Revisá los permisos del navegador.');
            console.error(err);
        });
    }

    function onErrorLectura(mensaje) {
        // Se dispara constantemente mientras no encuentra un QR en cuadro; se ignora.
    }

    function onLecturaExitosa(token) {
        if (procesando) return;
        procesando = true;

        document.getElementById('estado-lectura').innerHTML =
            '<span class="text-info"><i class="fas fa-spinner fa-spin"></i> Verificando…</span>';

        detenerLector();
        enviarLogin(token);
    }

    function enviarLogin(token) {
        const formData = new URLSearchParams();
        formData.append('token', token);

        fetch('LoginQRServlet', {
            method: 'POST',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
            body: formData
        })
        .then(resp => resp.json())
        .then(data => {
            if (data.success) {
                document.getElementById('estado-lectura').innerHTML =
                    '<span class="text-success"><i class="fas fa-check-circle"></i> ¡Bienvenido, ' + data.nombre + '!</span>';
                setTimeout(() => { window.location.href = data.redirect || 'portal-alumno.jsp'; }, 900);
            } else {
                mostrarError(data.error || 'QR no reconocido');
            }
        })
        .catch(err => {
            console.error(err);
            mostrarError('Error de conexión con el servidor');
        });
    }

    function mostrarError(mensaje) {
        document.getElementById('estado-lectura').innerHTML =
            '<span class="text-danger"><i class="fas fa-times-circle"></i> ' + mensaje + '</span>';
        document.getElementById('btnReintentar').classList.remove('d-none');
        procesando = false;
    }

    function detenerLector() {
        if (html5QrCode) {
            html5QrCode.stop().catch(() => {});
        }
    }

    function reiniciarLector() {
        document.getElementById('btnReintentar').classList.add('d-none');
        document.getElementById('estado-lectura').innerHTML =
            '<span class="text-muted"><i class="fas fa-camera"></i> Iniciando cámara…</span>';
        procesando = false;
        iniciarLector();
    }

    window.addEventListener('DOMContentLoaded', iniciarLector);
</script>

</body>
</html>
