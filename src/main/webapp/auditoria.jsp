<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    if (session.getAttribute("username") == null) {
        response.sendRedirect(request.getContextPath() + "/index.jsp");
        return;
    }
    response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);
%>
<!DOCTYPE html>
<html lang="es">
<head>
    <script src="<%= request.getContextPath() %>/dist/js/gym-ui.js"></script>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>GymManagerPro | Auditoría</title>
    <link rel="icon" type="image/png" href="<%= request.getContextPath() %>/imagenes/favicon.png">
    <link href="<%= request.getContextPath() %>/libs/bootstrap-4.6.0/css/bootstrap.min.css" rel="stylesheet">
    <link rel="stylesheet" href="<%= request.getContextPath() %>/libs/fontawesome/css/all.min.css">
    <script src="<%= request.getContextPath() %>/libs/jquery/jquery-3.6.0.min.js"></script>
    <script src="<%= request.getContextPath() %>/libs/bootstrap-4.6.0/js/bootstrap.bundle.min.js"></script>
    <script src="<%= request.getContextPath() %>/libs/sweetalert2/sweetalert2.all.min.js"></script>
    <style>
        :root { --bg-primary:#121824; --bg-secondary:#1A2332; --bg-card:#1E2A3A; --text-primary:#F5F0E8; --text-secondary:#A0AEC0; --color-acento:#00E676; --color-coral:#FF6B6B; --color-info:#4A90E2; --border-color:#2D3748; }
        body { background:var(--bg-primary); color:var(--text-primary); font-family:'Segoe UI',sans-serif; padding:20px; }
        .card { background:var(--bg-card) !important; border:1px solid var(--border-color) !important; border-radius:12px !important; }
        .card-header { background:var(--bg-secondary) !important; border-bottom:1px solid var(--border-color) !important; color:var(--text-primary); font-weight:600; border-radius:12px 12px 0 0 !important; }
        .table { color:var(--text-primary) !important; }
        .table td, .table th { border-color:var(--border-color) !important; vertical-align:middle; }
        .table thead th { background:var(--bg-secondary); color:var(--text-secondary); font-size:.8rem; text-transform:uppercase; border:none; }
        .table tbody tr:hover { background:rgba(255,255,255,0.03); }
        .form-control { background:var(--bg-secondary) !important; border:1px solid var(--border-color) !important; color:var(--text-primary) !important; border-radius:8px !important; }
        .form-control:focus { border-color:var(--color-acento) !important; box-shadow:0 0 0 .2rem rgba(0,230,118,.25) !important; }
        .form-control option { background:var(--bg-secondary); }
        label { color:var(--text-secondary); font-size:.85rem; font-weight:600; margin-bottom:4px; }
        .btn-acento { background:var(--color-acento); border:none; color:#000; font-weight:600; border-radius:8px; padding:8px 18px; }
        .btn-acento:hover { background:#00C853; }
        .btn-warning-custom { background:#F39C12; border:none; color:#000; font-weight:600; border-radius:8px; padding:6px 12px; }
        .btn-danger-custom { background:var(--color-coral); border:none; color:#000; border-radius:8px; padding:6px 12px; }
        .btn-gris { background:#4A5568; border:none; color:#fff; border-radius:8px; padding:6px 12px; }
        .modal-content { background:var(--bg-card); color:var(--text-primary); border:1px solid var(--border-color); }
        .modal-header { background:var(--bg-secondary); border-bottom:1px solid var(--border-color); }
        .modal-footer { border-top:1px solid var(--border-color); }
        .close { color:var(--text-primary) !important; }
        .badge-estado { padding:4px 10px; border-radius:20px; font-size:.8rem; font-weight:600; }
        .badge-on  { background:#2ECC71; color:#000; }
        .badge-off { background:#6c757d; color:#fff; }
        .badge-nivel { padding:4px 10px; border-radius:20px; font-size:.8rem; background:#2980B9; color:#fff; }
        .desc-corta { color:var(--text-secondary); font-size:.85rem; max-width:340px; }
        tr.inactivo td { opacity:.55; }
            .kpi { background:var(--bg-card); border:1px solid var(--border-color); border-radius:12px; padding:14px 18px; height:100%; }
        .kpi .num { font-size:1.8rem; font-weight:700; line-height:1.1; }
        .kpi .lbl { color:var(--text-secondary); font-size:.8rem; text-transform:uppercase; }
        .acc { padding:3px 10px; border-radius:20px; font-size:.75rem; font-weight:700; white-space:nowrap; }
        .acc-LOGIN { background:#2980B9; color:#fff; }
        .acc-LOGOUT { background:#4A5568; color:#fff; }
        .acc-LOGIN_FALLIDO { background:var(--color-coral); color:#000; }
        .acc-CREAR { background:#2ECC71; color:#000; }
        .acc-EDITAR { background:#F39C12; color:#000; }
        .acc-ELIMINAR { background:#C0392B; color:#fff; }
        .acc-ESTADO { background:#8E44AD; color:#fff; }
        .detalle { color:var(--text-secondary); font-size:.85rem; word-break:break-word; }
        tr.alerta td { background:rgba(255,107,107,.08); }
    </style>
</head>
<body>
<div class="container-fluid" style="max-width:1400px; margin:0 auto;">

    <div class="d-flex flex-wrap justify-content-between align-items-center mb-4">
        <div>
            <h1 style="font-weight:700;"><i class="fas fa-history" style="color:var(--color-acento);"></i> Auditoría</h1>
            <p style="color:var(--text-secondary);">Registro de quién hizo qué y cuándo, incluidos los intentos de ingreso fallidos</p>
        </div>
        <a href="<%= request.getContextPath() %>/dashboard.jsp" class="btn btn-secondary"><i class="fas fa-arrow-left"></i> Volver</a>
    </div>

    <div class="row mb-3">
        <div class="col-6 col-md-3 mb-2"><div class="kpi"><div class="num" id="kFallidos" style="color:var(--color-coral);">-</div><div class="lbl">Ingresos fallidos (24 h)</div></div></div>
        <div class="col-6 col-md-3 mb-2"><div class="kpi"><div class="num" id="kIngresos" style="color:var(--color-info);">-</div><div class="lbl">Ingresos correctos (24 h)</div></div></div>
        <div class="col-6 col-md-3 mb-2"><div class="kpi"><div class="num" id="kCambios" style="color:var(--color-acento);">-</div><div class="lbl">Cambios hoy</div></div></div>
        <div class="col-6 col-md-3 mb-2"><div class="kpi"><div class="num" id="kTotal">-</div><div class="lbl">Registros en total</div></div></div>
    </div>

    <div class="card mb-3">
        <div class="card-body">
            <div class="row">
                <div class="col-md-2 form-group mb-2"><label>Desde</label><input type="date" id="fDesde" class="form-control"></div>
                <div class="col-md-2 form-group mb-2"><label>Hasta</label><input type="date" id="fHasta" class="form-control"></div>
                <div class="col-md-3 form-group mb-2"><label>Acción</label><select id="fAccion" class="form-control"><option value="">Todas</option></select></div>
                <div class="col-md-3 form-group mb-2"><label>Buscar</label><input type="text" id="fTexto" class="form-control" placeholder="Usuario, tabla o detalle..."></div>
                <div class="col-md-2 form-group mb-2 d-flex align-items-end">
                    <button class="btn btn-acento btn-block" onclick="cargar()"><i class="fas fa-search mr-1"></i>Filtrar</button>
                </div>
            </div>
            <div class="d-flex flex-wrap">
                <button class="btn btn-sm btn-gris mr-2 mb-1" onclick="rapido('hoy')">Hoy</button>
                <button class="btn btn-sm btn-gris mr-2 mb-1" onclick="rapido('7')">Últimos 7 días</button>
                <button class="btn btn-sm btn-gris mr-2 mb-1" onclick="rapido('30')">Últimos 30 días</button>
                <button class="btn btn-sm btn-danger-custom mr-2 mb-1" onclick="soloFallidos()"><i class="fas fa-user-lock mr-1"></i>Solo ingresos fallidos</button>
                <button class="btn btn-sm btn-gris mb-1" onclick="limpiar()">Limpiar filtros</button>
            </div>
        </div>
    </div>

    <div class="card">
        <div class="card-header d-flex align-items-center">
            <span class="mr-auto"><i class="fas fa-list mr-2"></i>Registros</span>
            <span class="badge badge-secondary" id="totalReg">Cargando...</span>
        </div>
        <div class="card-body p-0">
            <div class="table-responsive">
                <table class="table mb-0">
                    <thead><tr>
                        <th>Fecha y hora</th><th>Usuario</th><th class="text-center">Acción</th><th>Módulo</th><th>N.° reg.</th><th>Detalle</th>
                    </tr></thead>
                    <tbody id="bodyAud"><tr><td colspan="6" class="text-center py-4"><i class="fas fa-spinner fa-spin mr-2"></i>Cargando...</td></tr></tbody>
                </table>
            </div>
        </div>
    </div>
    <p class="mt-2" style="color:var(--text-secondary); font-size:.8rem;">Se muestran como máximo los 300 registros más recientes que coinciden con el filtro. Acotá las fechas para ver períodos anteriores.</p>
</div>

<script>
var ctx = '<%= request.getContextPath() %>';
var ETIQ = { 'LOGIN':'Ingreso', 'LOGOUT':'Salida', 'LOGIN_FALLIDO':'Ingreso fallido', 'CREAR':'Alta', 'EDITAR':'Modificación', 'ELIMINAR':'Baja', 'ESTADO':'Cambio de estado' };
var MODULOS = { 'usuarios':'Usuarios', 'alumnos':'Alumnos', 'pagos':'Pagos', 'ejercicios':'Ejercicios', 'alimentos':'Alimentos',
                'reglas_ia':'Reglas de la IA', 'conceptos_pago':'Conceptos de pago', 'parametros_generales':'Parámetros generales' };

function esc(t) { return $('<div>').text(t == null ? '' : t).html(); }
function iso(d) { var m = d.getMonth() + 1, dd = d.getDate(); return d.getFullYear() + '-' + (m < 10 ? '0' : '') + m + '-' + (dd < 10 ? '0' : '') + dd; }

$(document).ready(function() {
    rapido('7');
    $('#fTexto').on('keydown', function(e) { if (e.key === 'Enter') cargar(); });
});

function rapido(r) {
    var hoy = new Date(), desde = new Date();
    if (r === '7') desde.setDate(hoy.getDate() - 6);
    else if (r === '30') desde.setDate(hoy.getDate() - 29);
    $('#fDesde').val(iso(desde)); $('#fHasta').val(iso(hoy));
    cargar();
}
function soloFallidos() { $('#fAccion').val('LOGIN_FALLIDO'); cargar(); }
function limpiar() { $('#fDesde, #fHasta, #fTexto').val(''); $('#fAccion').val(''); cargar(); }

function cargarAcciones() {
    $.getJSON(ctx + '/AuditoriaServlet?action=acciones', function(a) {
        var actual = $('#fAccion').val(), h = '<option value="">Todas</option>';
        (a || []).forEach(function(v) { h += '<option value="' + esc(v) + '">' + esc(ETIQ[v] || v) + '</option>'; });
        $('#fAccion').html(h).val(actual);
    });
}

function cargar() {
    $('#bodyAud').html('<tr><td colspan="6" class="text-center py-4"><i class="fas fa-spinner fa-spin mr-2"></i>Cargando...</td></tr>');
    $.ajax({
        url: ctx + '/AuditoriaServlet', dataType: 'json',
        data: { action: 'listar', desde: $('#fDesde').val(), hasta: $('#fHasta').val(), accion: $('#fAccion').val(), texto: $('#fTexto').val() },
        success: function(r) {
            var rs = r.registros || [], h = '';
            rs.forEach(function(x) {
                h += '<tr class="' + (x.accion === 'LOGIN_FALLIDO' ? 'alerta' : '') + '">'
                  + '<td style="white-space:nowrap;">' + esc(x.fecha) + '</td>'
                  + '<td><strong>' + esc(x.usuario) + '</strong>' + (x.nombreUsuario ? '<div class="detalle">' + esc(x.nombreUsuario) + '</div>' : '') + '</td>'
                  + '<td class="text-center"><span class="acc acc-' + esc(x.accion) + '">' + esc(ETIQ[x.accion] || x.accion) + '</span></td>'
                  + '<td>' + esc(MODULOS[x.tabla] || x.tabla) + '</td>'
                  + '<td>' + (x.idRegistro != null ? x.idRegistro : '-') + '</td>'
                  + '<td class="detalle">' + esc(x.detalle || '-') + '</td></tr>';
            });
            $('#bodyAud').html(h || '<tr><td colspan="6" class="text-center py-4 text-muted">No hay registros para ese filtro</td></tr>');
            $('#totalReg').text(rs.length + ' registros');
            var s = r.resumen || {};
            $('#kFallidos').text(s.loginsFallidos24h != null ? s.loginsFallidos24h : '-');
            $('#kIngresos').text(s.ingresos24h != null ? s.ingresos24h : '-');
            $('#kCambios').text(s.cambiosHoy != null ? s.cambiosHoy : '-');
            $('#kTotal').text(s.total != null ? s.total : '-');
            if (r.error) $('#bodyAud').html('<tr><td colspan="6" class="text-center py-4 text-danger">' + esc(r.error) + '</td></tr>');
            cargarAcciones();
        },
        error: function() {
            $('#bodyAud').html('<tr><td colspan="6" class="text-center py-4 text-danger">Error al cargar la auditoría</td></tr>');
            $('#totalReg').text('Error');
        }
    });
}
</script>
</body>
</html>
