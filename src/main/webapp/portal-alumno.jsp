<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%
    response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);

    // Solo el alumno logueado con QR puede ver esta pagina
    Object rolSesion = session.getAttribute("rol");
    Object idSesion  = session.getAttribute("idAlumno");
    if (rolSesion == null || !"ALUMNO".equals(rolSesion.toString()) || !(idSesion instanceof Number)) {
        response.sendRedirect(request.getContextPath() + "/index.jsp");
        return;
    }
    int idAlumno = ((Number) idSesion).intValue();
    Object nombreSesion = session.getAttribute("nombre");
    String nombreAlumno = nombreSesion == null ? "" : nombreSesion.toString();
%>
<!DOCTYPE html>
<html lang="es">
<head>
    <script src="<%= request.getContextPath() %>/dist/js/gym-ui.js" data-licencia="no"></script>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>GymManagerPro | Mi portal</title>
    <link rel="icon" type="image/png" href="<%= request.getContextPath() %>/imagenes/favicon.png">
    <link rel="stylesheet" href="<%= request.getContextPath() %>/libs/bootstrap-4.6.0/css/bootstrap.min.css">
    <link rel="stylesheet" href="<%= request.getContextPath() %>/libs/fontawesome/css/all.min.css">
    <style>
        :root { --fondo:#11141a; --tarjeta:#1a1d24; --borde:#2d323f; --verde:#00e676; --texto:#e2e8f0; --apagado:#9aa4b2; }
        body { background:var(--fondo); color:var(--texto); min-height:100vh; padding-bottom:40px; }
        .topbar { background:#161a21; border-bottom:2px solid var(--verde); position:sticky; top:0; z-index:10; }
        .topbar .marca { display:flex; align-items:center; }
        .topbar img { height:40px; width:40px; object-fit:contain; margin-right:10px; }
        .topbar .nombre { font-size:.85rem; color:var(--apagado); line-height:1.1; }
        .btn-salir { border:1px solid var(--borde); color:var(--texto); }
        .btn-salir:hover { color:#fff; border-color:var(--verde); }
        .contenedor { max-width:880px; margin:0 auto; padding:0 14px; }
        .tarjeta { background:var(--tarjeta); border:1px solid var(--borde); border-radius:10px; margin-bottom:14px; overflow:hidden; }
        .tarjeta .cab { padding:10px 14px; border-bottom:1px solid var(--borde); font-weight:600; }
        .tarjeta .cab small { display:block; font-weight:400; color:var(--apagado); }
        .tarjeta .pie { padding:10px 14px; border-top:1px solid var(--borde); font-weight:600; }
        .aviso { padding:14px; color:var(--apagado); }
        .aviso.alerta { color:#ffc107; }
        .tabs { display:flex; gap:8px; margin:14px 0; }
        .tabs button { flex:1; background:var(--tarjeta); border:1px solid var(--borde); color:var(--texto); border-radius:10px; padding:10px; font-weight:600; }
        .tabs button.activa { background:var(--verde); border-color:var(--verde); color:#11141a; }
        .nav-dia { display:flex; align-items:center; justify-content:space-between; margin-bottom:12px; }
        .nav-dia .btn { background:var(--tarjeta); border:1px solid var(--borde); color:var(--texto); }
        .nav-dia h5 { margin:0; text-align:center; font-size:1.05rem; }
        .item { display:flex; align-items:flex-start; padding:12px 14px; border-bottom:1px solid var(--borde); }
        .item:last-child { border-bottom:0; }
        .item .texto { flex:1; padding-right:10px; }
        .item .titulo { font-weight:600; }
        .item.hecho .titulo { color:var(--verde); }
        .item .detalle { color:var(--apagado); font-size:.9rem; }
        .item .quien { color:var(--apagado); font-size:.75rem; }
        .switch { position:relative; width:52px; height:30px; flex:none; margin-top:2px; }
        .switch input { opacity:0; width:100%; height:100%; position:absolute; z-index:2; margin:0; cursor:pointer; }
        .switch .pista { position:absolute; inset:0; background:#3a4150; border-radius:30px; transition:.2s; }
        .switch .pista:before { content:''; position:absolute; width:24px; height:24px; left:3px; top:3px; background:#fff; border-radius:50%; transition:.2s; }
        .switch input:checked + .pista { background:var(--verde); }
        .switch input:checked + .pista:before { transform:translateX(22px); }
        .switch input:disabled { cursor:not-allowed; }
        .switch input:disabled + .pista { opacity:.45; }
        .barra { background:#252a34; border-radius:8px; height:14px; overflow:hidden; }
        .barra > div { height:100%; background:var(--verde); }
        .barra.azul > div { background:#17a2b8; }
        .resumen-semana { display:flex; gap:12px; flex-wrap:wrap; margin-bottom:14px; }
        .resumen-semana > div { flex:1; min-width:240px; }
        .resumen-semana small { color:var(--apagado); }
        .pago { padding:12px 14px; border-bottom:1px solid var(--borde); display:flex; justify-content:space-between; align-items:center; gap:10px; }
        .pago:last-child { border-bottom:0; }
        .pago .desc { font-weight:600; }
        .pago .meta { color:var(--apagado); font-size:.85rem; }
        .pago .monto { font-weight:700; white-space:nowrap; }
        .estado { display:inline-block; padding:2px 10px; border-radius:20px; font-size:.75rem; font-weight:700; }
        .estado.PAGADO { background:rgba(0,230,118,.15); color:var(--verde); }
        .estado.PENDIENTE { background:rgba(255,193,7,.15); color:#ffc107; }
        .estado.VENCIDO { background:rgba(220,53,69,.18); color:#ff6b7a; }
        .banner { border-radius:10px; padding:12px 14px; margin-bottom:14px; border:1px solid var(--borde); background:var(--tarjeta); }
        .banner.rojo { border-color:#dc3545; }
        .banner.amarillo { border-color:#ffc107; }
        .banner.verde { border-color:var(--verde); }
    </style>
</head>
<body>

<div class="topbar">
    <div class="contenedor d-flex align-items-center justify-content-between py-2">
        <div class="marca">
            <img src="<%= request.getContextPath() %>/imagenes/logo_transparente.png" alt="GymManagerPro IA">
            <div>
                <strong>GymManagerPro</strong>
                <div class="nombre" id="saludo">Hola<%= nombreAlumno.isEmpty() ? "" : ", " + nombreAlumno.replace("<", "&lt;").replace(">", "&gt;") %></div>
            </div>
        </div>
        <a href="LoginQRServlet" class="btn btn-sm btn-salir"><i class="fas fa-sign-out-alt"></i> Salir</a>
    </div>
</div>

<div class="contenedor">
    <div class="tabs">
        <button id="tabDia" class="activa" onclick="mostrar('dia')"><i class="fas fa-clipboard-check"></i> Mi día</button>
        <button id="tabPagos" onclick="mostrar('pagos')"><i class="fas fa-calendar-alt"></i> Mis vencimientos</button>
    </div>

    <div id="vistaDia"><div class="aviso">Cargando...</div></div>
    <div id="vistaPagos" style="display:none;"><div class="aviso">Cargando...</div></div>
</div>

<script src="<%= request.getContextPath() %>/libs/jquery/jquery-3.6.0.min.js"></script>
<script src="<%= request.getContextPath() %>/libs/sweetalert2/sweetalert2.all.min.js"></script>
<script>
    var ID_ALUMNO = <%= idAlumno %>;
    var fechaActual = '';          // yyyy-MM-dd; vacío = hoy según el servidor
    var COMIDAS = {DESAYUNO: 'Desayuno', MEDIA_MANANA: 'Media mañana', ALMUERZO: 'Almuerzo', MERIENDA: 'Merienda', CENA: 'Cena'};

    function esc(s) {
        return String(s == null ? '' : s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
    }
    function dma(iso) {
        if (!iso) return '-';
        var p = iso.split('-');
        return p[2] + '/' + p[1] + '/' + p[0];
    }
    function gs(v) {
        var n = Math.round(parseFloat(v || 0));
        return '₲ ' + String(n).replace(/\B(?=(\d{3})+(?!\d))/g, '.');
    }
    function sumarDias(iso, n) {
        var p = iso.split('-');
        var d = new Date(parseInt(p[0], 10), parseInt(p[1], 10) - 1, parseInt(p[2], 10) + n);
        var mm = ('0' + (d.getMonth() + 1)).slice(-2), dd = ('0' + d.getDate()).slice(-2);
        return d.getFullYear() + '-' + mm + '-' + dd;
    }

    function mostrar(vista) {
        $('#vistaDia').toggle(vista === 'dia');
        $('#vistaPagos').toggle(vista === 'pagos');
        $('#tabDia').toggleClass('activa', vista === 'dia');
        $('#tabPagos').toggleClass('activa', vista === 'pagos');
        if (vista === 'pagos') cargarVencimientos();
    }

    // Mi día
    function barra(titulo, r, clase) {
        var total = r ? r.total : 0, cum = r ? r.cumplidos : 0;
        var pct = total > 0 ? Math.min(100, Math.round(cum * 100 / total)) : 0;
        var txt = total > 0 ? cum + ' de ' + total + ' (' + pct + '%)' : 'Sin actividades planificadas';
        return '<div><small>' + titulo + '</small><div class="barra ' + clase + '"><div style="width:' + pct + '%"></div></div><small>' + txt + '</small></div>';
    }

    function lista(tipo, b, puedeMarcar, vacio, icono, titulo) {
        var h = '<div class="tarjeta"><div class="cab"><i class="' + icono + ' mr-2"></i>' + titulo;
        if (b.plan && b.plan.nombre) {
            h += '<small>Plan: ' + esc(b.plan.nombre) + (b.plan.desde && b.plan.hasta ? ' · del ' + dma(b.plan.desde) + ' al ' + dma(b.plan.hasta) : '') + '</small>';
        }
        h += '</div>';
        if (!b.plan) {
            h += '<div class="aviso"><i class="fas fa-info-circle mr-1"></i>Todavía no tenés un plan asignado. Consultá con tu entrenador.</div>';
        } else if (b.plan.estado === 'SIN_INICIAR') {
            h += '<div class="aviso"><i class="fas fa-hourglass-start mr-1"></i>Tu plan empieza el ' + dma(b.plan.desde) + '.</div>';
        } else if (b.plan.estado === 'VENCIDO') {
            h += '<div class="aviso alerta"><i class="fas fa-calendar-times mr-1"></i>Tu plan venció el ' + dma(b.plan.hasta) + '. Pedile uno nuevo a tu entrenador.</div>';
        } else if (b.total === 0) {
            h += '<div class="aviso"><i class="fas fa-bed mr-1"></i>' + vacio + '</div>';
        } else {
            for (var i = 0; i < b.items.length; i++) {
                var it = b.items[i];
                var nombre = tipo === 'NUTRICION' ? (COMIDAS[it.titulo] || it.titulo) : it.titulo;
                var quien = it.marcadoPor ? '<div class="quien">' + (it.cumplido ? 'Marcado' : 'Desmarcado') + ' por ' + esc(it.marcadoPor) + (it.marcadoRol ? ' (' + esc(it.marcadoRol.toLowerCase()) + ')' : '') + '</div>' : '';
                h += '<div class="item' + (it.cumplido ? ' hecho' : '') + '"><div class="texto"><div class="titulo">' + esc(nombre) + '</div>' +
                     '<div class="detalle">' + esc(it.detalle) + '</div>' + quien + '</div>' +
                     '<label class="switch"><input type="checkbox"' + (it.cumplido ? ' checked' : '') + (puedeMarcar ? '' : ' disabled') +
                     ' onchange="marcar(\'' + tipo + '\',' + it.idDetalle + ',this)"><span class="pista"></span></label></div>';
            }
            h += '<div class="pie">Hoy: ' + b.cumplidos + ' de ' + b.total + ' cumplidos</div>';
        }
        return h + '</div>';
    }

    function cargarDia() {
        $.ajax({
            url: 'SeguimientoDiarioServlet',
            data: {action: 'listar', id_alumno: ID_ALUMNO, fecha: fechaActual},
            dataType: 'json',
            success: function (r) {
                fechaActual = r.fecha;
                var esHoy = r.fecha === r.hoy;
                var h = '<div class="nav-dia"><button class="btn" onclick="cambiarDia(-1)"><i class="fas fa-chevron-left"></i></button>' +
                        '<h5>' + esc(r.diaNombre) + ' ' + dma(r.fecha) + (esHoy ? ' <span class="badge badge-success">Hoy</span>' : '') + '</h5>' +
                        '<button class="btn" onclick="cambiarDia(1)"><i class="fas fa-chevron-right"></i></button></div>';
                if (!esHoy) h += '<div class="text-center mb-3"><button class="btn btn-sm btn-outline-success" onclick="irHoy()">Volver a hoy</button></div>';

                if (r.esFuturo) {
                    h += '<div class="banner"><i class="fas fa-calendar-alt mr-1"></i>Es una fecha futura: ves lo que toca ese día, pero todavía no se puede marcar.</div>';
                } else if (!r.puedeMarcar) {
                    h += '<div class="banner"><i class="fas fa-eye mr-1"></i>Solo podés marcar lo de hoy y lo de ayer. Esta fecha es solo de lectura.</div>';
                }
                h += '<div class="resumen-semana">' + barra('Entrenamiento de la semana', r.semana.entrenamiento, '') + barra('Alimentación de la semana', r.semana.nutricion, 'azul') + '</div>';
                h += lista('ENTRENAMIENTO', r.entrenamiento, r.puedeMarcar, 'Día de descanso: no hay ejercicios programados.', 'fas fa-dumbbell', 'Ejercicios del día');
                h += lista('NUTRICION', r.nutricion, r.puedeMarcar, 'No hay comidas cargadas para este día.', 'fas fa-utensils', 'Dieta del día');
                $('#vistaDia').html(h);
            },
            error: function (xhr) {
                var msg = (xhr.responseJSON && xhr.responseJSON.error) ? xhr.responseJSON.error : 'No se pudo cargar tu seguimiento';
                $('#vistaDia').html('<div class="banner rojo"><i class="fas fa-exclamation-triangle mr-1"></i>' + esc(msg) + '</div>');
            }
        });
    }

    function cambiarDia(n) { if (fechaActual) { fechaActual = sumarDias(fechaActual, n); cargarDia(); } }
    function irHoy() { fechaActual = ''; cargarDia(); }

    function marcar(tipo, idDetalle, chk) {
        var marcado = chk.checked;
        $.ajax({
            url: 'SeguimientoDiarioServlet',
            type: 'POST',
            dataType: 'json',
            data: {action: 'marcar', id_alumno: ID_ALUMNO, tipo: tipo, id_detalle: idDetalle, fecha: fechaActual, cumplido: marcado},
            success: function (r) {
                if (r.success) { cargarDia(); }
                else { chk.checked = !marcado; Swal.fire('Error', r.mensaje || 'No se pudo guardar', 'error'); }
            },
            error: function (xhr) {
                chk.checked = !marcado;
                var msg = (xhr.responseJSON && xhr.responseJSON.error) ? xhr.responseJSON.error : 'Error de comunicación con el servidor';
                Swal.fire('Error', msg, 'error');
            }
        });
    }

    // Mis vencimientos
    function cargarVencimientos() {
        $.ajax({
            url: 'PortalAlumnoServlet', data: {action: 'vencimientos'}, dataType: 'json',
            success: function (r) {
                var h = '';
                if (r.vencidos > 0) {
                    h += '<div class="banner rojo"><i class="fas fa-exclamation-circle mr-1"></i>Tenés <strong>' + r.vencidos + '</strong> ' + (r.vencidos === 1 ? 'cuota vencida' : 'cuotas vencidas') + '. Acercate a recepción para regularizar.</div>';
                } else if (r.pendientes > 0) {
                    h += '<div class="banner amarillo"><i class="fas fa-clock mr-1"></i>Tenés <strong>' + r.pendientes + '</strong> ' + (r.pendientes === 1 ? 'cuota pendiente' : 'cuotas pendientes') +
                         (r.proximoVencimiento ? '. Próximo vencimiento: <strong>' + dma(r.proximoVencimiento) + '</strong>' : '') + '.</div>';
                } else {
                    h += '<div class="banner verde"><i class="fas fa-check-circle mr-1"></i>Estás al día, no tenés cuotas pendientes.</div>';
                }
                h += '<div class="tarjeta"><div class="cab"><i class="fas fa-calendar-alt mr-2"></i>Mis cuotas y pagos</div>';
                if (!r.pagos.length) {
                    h += '<div class="aviso">Todavía no hay pagos registrados.</div>';
                }
                for (var i = 0; i < r.pagos.length; i++) {
                    var p = r.pagos[i], meta = '';
                    if (p.estado === 'PAGADO') {
                        meta = 'Pagado el ' + dma(p.fechaPago);
                    } else if (p.fechaVencimiento) {
                        meta = 'Vence el ' + dma(p.fechaVencimiento);
                        if (typeof p.dias === 'number') {
                            if (p.dias < 0) meta += ' · ' + Math.abs(p.dias) + (Math.abs(p.dias) === 1 ? ' día' : ' días') + ' de atraso';
                            else if (p.dias === 0) meta += ' · vence hoy';
                            else meta += ' · faltan ' + p.dias + (p.dias === 1 ? ' día' : ' días');
                        }
                    } else {
                        meta = 'Sin fecha de vencimiento';
                    }
                    h += '<div class="pago"><div><div class="desc">' + esc(p.descripcion || 'Pago') + '</div><div class="meta">' + meta + '</div></div>' +
                         '<div class="text-right"><div class="monto">' + gs(p.monto) + '</div><span class="estado ' + esc(p.estado) + '">' + esc(p.estado) + '</span></div></div>';
                }
                h += '</div>';
                $('#vistaPagos').html(h);
            },
            error: function (xhr) {
                var msg = (xhr.responseJSON && xhr.responseJSON.error) ? xhr.responseJSON.error : 'No se pudieron cargar los vencimientos';
                $('#vistaPagos').html('<div class="banner rojo"><i class="fas fa-exclamation-triangle mr-1"></i>' + esc(msg) + '</div>');
            }
        });
    }

    $(function () { cargarDia(); });
</script>
</body>
</html>
