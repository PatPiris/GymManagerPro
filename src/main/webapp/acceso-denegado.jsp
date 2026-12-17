<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="es">
<head>
    <script src="<%= request.getContextPath() %>/dist/js/gym-ui.js" data-licencia="no"></script>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>GymManagerPro | Acceso Denegado</title>
    <link rel="icon" type="image/png" href="<%= request.getContextPath() %>/imagenes/favicon.png">
    <link href="<%= request.getContextPath() %>/libs/bootstrap-4.6.0/css/bootstrap.min.css" rel="stylesheet">
    <link rel="stylesheet" href="<%= request.getContextPath() %>/libs/fontawesome/css/all.min.css">
    <style>
        :root { --bg-primary:#121824; --bg-card:#1E2A3A; --text-primary:#F5F0E8; --text-secondary:#A0AEC0; --border-color:#2D3748; --color-coral:#FF6B6B; --color-acento:#00E676; }
        body {
            background:var(--bg-primary); color:var(--text-primary); font-family:'Segoe UI',sans-serif;
            display:flex; align-items:center; justify-content:center; height:100vh; margin:0;
        }
        .card-denegado {
            background:var(--bg-card); border:1px solid var(--border-color); border-radius:16px;
            padding:50px 40px; text-align:center; max-width:450px;
        }
        .icono { font-size:64px; color:var(--color-coral); margin-bottom:20px; }
        .btn-volver { background:var(--color-acento); border:none; color:#000; font-weight:600; border-radius:8px; padding:10px 24px; }
    </style>
</head>
<body>
    <div class="card-denegado">
        <div class="icono"><i class="fas fa-lock"></i></div>
        <h3>Acceso Denegado</h3>
        <p style="color:var(--text-secondary);">No tenés permisos suficientes para acceder a esta sección con tu rol actual.</p>
        <a href="<%= request.getContextPath() %>/dashboard.jsp" class="btn btn-volver mt-2">
            <i class="fas fa-arrow-left mr-1"></i> Volver al Dashboard
        </a>
    </div>
</body>
</html>
