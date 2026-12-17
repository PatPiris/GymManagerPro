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
    <title>GymManagerPro | Ejercicios</title>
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
    </style>
</head>
<body>
<div class="container-fluid" style="max-width:1400px; margin:0 auto;">

    <div class="d-flex flex-wrap justify-content-between align-items-center mb-4">
        <div>
            <h1 style="font-weight:700;"><i class="fas fa-dumbbell" style="color:var(--color-acento);"></i> Ejercicios</h1>
            <p style="color:var(--text-secondary);">Base de ejercicios que usa el generador de planes</p>
        </div>
        <div>
            <button class="btn btn-acento mr-2" onclick="abrirNuevo()"><i class="fas fa-plus mr-1"></i>Nuevo Ejercicio</button>
            <a href="<%= request.getContextPath() %>/dashboard.jsp" class="btn btn-secondary"><i class="fas fa-arrow-left"></i> Volver</a>
        </div>
    </div>

    <div class="card mb-3">
        <div class="card-body">
            <div class="row">
                <div class="col-md-4 form-group mb-2">
                    <label>Buscar</label>
                    <input type="text" id="filtroTexto" class="form-control" placeholder="Nombre o descripción..." oninput="pintarTabla()">
                </div>
                <div class="col-md-3 form-group mb-2">
                    <label>Grupo muscular</label>
                    <select id="filtroGrupo" class="form-control" onchange="pintarTabla()"><option value="">Todos</option></select>
                </div>
                <div class="col-md-3 form-group mb-2">
                    <label>Nivel</label>
                    <select id="filtroNivel" class="form-control" onchange="pintarTabla()"><option value="">Todos</option></select>
                </div>
                <div class="col-md-2 form-group mb-2">
                    <label>Estado</label>
                    <select id="filtroEstado" class="form-control" onchange="pintarTabla()">
                        <option value="">Todos</option>
                        <option value="1">Activos</option>
                        <option value="0">Inactivos</option>
                    </select>
                </div>
            </div>
        </div>
    </div>

    <div class="card">
        <div class="card-header d-flex align-items-center">
            <span class="mr-auto"><i class="fas fa-list mr-2"></i>Lista de ejercicios</span>
            <span class="badge badge-secondary" id="totalEj">Cargando...</span>
        </div>
        <div class="card-body p-0">
            <div class="table-responsive">
                <table class="table mb-0">
                    <thead>
                        <tr>
                            <th>ID</th><th>Ejercicio</th><th>Grupo muscular</th>
                            <th class="text-center">Nivel</th><th>Objetivo</th>
                            <th class="text-center">Estado</th><th class="text-center">Acciones</th>
                        </tr>
                    </thead>
                    <tbody id="bodyEj">
                        <tr><td colspan="7" class="text-center py-4"><i class="fas fa-spinner fa-spin mr-2"></i>Cargando...</td></tr>
                    </tbody>
                </table>
            </div>
        </div>
    </div>
</div>

<!-- MODAL ALTA / EDICIÓN -->
<div class="modal fade" id="modalEj" tabindex="-1">
    <div class="modal-dialog modal-lg">
        <div class="modal-content">
            <div class="modal-header">
                <h5 class="modal-title" id="modalEjTitulo"><i class="fas fa-dumbbell mr-2" style="color:var(--color-acento);"></i>Nuevo Ejercicio</h5>
                <button type="button" class="close" data-dismiss="modal">&times;</button>
            </div>
            <div class="modal-body">
                <input type="hidden" id="ejId">
                <div class="row">
                    <div class="col-md-8 form-group">
                        <label>Nombre *</label>
                        <input type="text" id="ejNombre" class="form-control" maxlength="100" placeholder="Ej: Press de banca">
                    </div>
                    <div class="col-md-4 form-group">
                        <label>Grupo muscular *</label>
                        <input type="text" id="ejGrupo" class="form-control" list="listaGrupos" placeholder="Ej: Pecho">
                        <datalist id="listaGrupos"></datalist>
                    </div>
                    <div class="col-md-4 form-group">
                        <label>Nivel</label>
                        <select id="ejNivel" class="form-control">
                            <option value="">(sin definir)</option>
                            <option value="PRINCIPIANTE">Principiante</option>
                            <option value="INTERMEDIO">Intermedio</option>
                            <option value="AVANZADO">Avanzado</option>
                        </select>
                    </div>
                    <div class="col-md-4 form-group">
                        <label>Objetivo principal</label>
                        <select id="ejObjetivo" class="form-control">
                            <option value="">(sin definir)</option>
                            <option value="GANAR_MUSCULO">Ganar Músculo</option>
                            <option value="BAJAR_PESO">Bajar Peso</option>
                            <option value="MANTENIMIENTO">Mantenimiento</option>
                        </select>
                    </div>
                    <div class="col-md-4 form-group">
                        <label>Estado</label>
                        <select id="ejActivo" class="form-control">
                            <option value="true">Activo (se ofrece en los planes)</option>
                            <option value="false">Inactivo</option>
                        </select>
                    </div>
                    <div class="col-md-12 form-group">
                        <label>Descripción</label>
                        <textarea id="ejDescripcion" class="form-control" rows="3" placeholder="Cómo se ejecuta, músculos trabajados, consejos..."></textarea>
                    </div>
                    <div class="col-md-6 form-group">
                        <label>Enlace de video (opcional)</label>
                        <input type="text" id="ejVideo" class="form-control" placeholder="https://...">
                    </div>
                    <div class="col-md-6 form-group">
                        <label>Imagen de referencia (opcional)</label>
                        <input type="text" id="ejImagen" class="form-control" placeholder="Nombre o ruta de la imagen">
                    </div>
                </div>
            </div>
            <div class="modal-footer">
                <button class="btn btn-secondary" data-dismiss="modal">Cancelar</button>
                <button class="btn btn-acento" onclick="guardarEjercicio()"><i class="fas fa-save mr-1"></i>Guardar</button>
            </div>
        </div>
    </div>
</div>

<script>
var ctx = '<%= request.getContextPath() %>';
var ejercicios = [];
var ETIQ_NIVEL = { 'PRINCIPIANTE':'Principiante', 'INTERMEDIO':'Intermedio', 'AVANZADO':'Avanzado' };
var ETIQ_OBJ   = { 'GANAR_MUSCULO':'Ganar Músculo', 'BAJAR_PESO':'Bajar Peso', 'MANTENIMIENTO':'Mantenimiento' };

$(document).ready(function() { cargarOpciones(); cargarEjercicios(); });

// Nivel y objetivo salen de los tipos ENUM de la base: asi el desplegable siempre coincide con lo permitido
function cargarOpciones() {
    $.ajax({
        url: ctx + '/EjercicioServlet?action=opciones', dataType: 'json',
        success: function(o) {
            llenarSelect('#ejNivel', o.nivel, ETIQ_NIVEL);
            llenarSelect('#ejObjetivo', o.objetivo, ETIQ_OBJ);
        }
    });
}

function llenarSelect(sel, valores, etiquetas) {
    var h = '<option value="">(sin definir)</option>';
    (valores || []).forEach(function(v) { h += '<option value="' + esc(v) + '">' + esc(etiquetas[v] || v) + '</option>'; });
    $(sel).html(h);
}

function esc(t) { return $('<div>').text(t == null ? '' : t).html(); }
function etiqueta(mapa, v) { return v ? (mapa[v] || v) : '-'; }

function cargarEjercicios() {
    $.ajax({
        url: ctx + '/EjercicioServlet?action=listar', dataType: 'json',
        success: function(data) {
            ejercicios = data || [];
            llenarFiltros();
            pintarTabla();
        },
        error: function() {
            $('#bodyEj').html('<tr><td colspan="7" class="text-center py-4 text-danger">Error al cargar los ejercicios</td></tr>');
            $('#totalEj').text('Error');
        }
    });
}

function llenarFiltros() {
    var grupos = {}, niveles = {};
    ejercicios.forEach(function(e) {
        if (e.grupoMuscular) grupos[e.grupoMuscular] = true;
        if (e.nivel) niveles[e.nivel] = true;
    });
    var g = $('#filtroGrupo').val(), n = $('#filtroNivel').val();
    var hg = '<option value="">Todos</option>', dl = '';
    Object.keys(grupos).sort().forEach(function(k) { hg += '<option value="' + esc(k) + '">' + esc(k) + '</option>'; dl += '<option value="' + esc(k) + '">'; });
    var hn = '<option value="">Todos</option>';
    Object.keys(niveles).sort().forEach(function(k) { hn += '<option value="' + esc(k) + '">' + esc(etiqueta(ETIQ_NIVEL, k)) + '</option>'; });
    $('#filtroGrupo').html(hg).val(g);
    $('#filtroNivel').html(hn).val(n);
    $('#listaGrupos').html(dl);
}

function pintarTabla() {
    var txt = ($('#filtroTexto').val() || '').toLowerCase();
    var g = $('#filtroGrupo').val(), n = $('#filtroNivel').val(), s = $('#filtroEstado').val();
    var filas = '', visibles = 0;
    ejercicios.forEach(function(e) {
        if (g && e.grupoMuscular !== g) return;
        if (n && e.nivel !== n) return;
        if (s === '1' && !e.activo) return;
        if (s === '0' && e.activo) return;
        if (txt && ((e.nombre || '') + ' ' + (e.descripcion || '')).toLowerCase().indexOf(txt) < 0) return;
        visibles++;
        filas += '<tr class="' + (e.activo ? '' : 'inactivo') + '">'
              + '<td>' + e.idEjercicio + '</td>'
              + '<td><strong>' + esc(e.nombre) + '</strong>'
              + (e.descripcion ? '<div class="desc-corta">' + esc(e.descripcion.length > 90 ? e.descripcion.substring(0, 90) + '…' : e.descripcion) + '</div>' : '')
              + '</td>'
              + '<td>' + esc(e.grupoMuscular) + '</td>'
              + '<td class="text-center">' + (e.nivel ? '<span class="badge-nivel">' + esc(etiqueta(ETIQ_NIVEL, e.nivel)) + '</span>' : '-') + '</td>'
              + '<td>' + esc(etiqueta(ETIQ_OBJ, e.objetivoPrincipal)) + '</td>'
              + '<td class="text-center"><span class="badge-estado ' + (e.activo ? 'badge-on' : 'badge-off') + '">' + (e.activo ? 'Activo' : 'Inactivo') + '</span></td>'
              + '<td class="text-center" style="white-space:nowrap;">'
              + (e.urlVideo && /^https?:\/\//i.test(e.urlVideo) ? '<a class="btn btn-sm btn-gris mr-1" href="' + esc(e.urlVideo) + '" target="_blank" rel="noopener" title="Ver video"><i class="fas fa-play"></i></a>' : '')
              + '<button class="btn btn-warning-custom btn-sm mr-1" onclick="editar(' + e.idEjercicio + ')" title="Editar"><i class="fas fa-edit"></i></button>'
              + '<button class="btn btn-gris btn-sm mr-1" onclick="cambiarEstado(' + e.idEjercicio + ',' + (!e.activo) + ')" title="' + (e.activo ? 'Desactivar' : 'Activar') + '"><i class="fas fa-' + (e.activo ? 'eye-slash' : 'eye') + '"></i></button>'
              + '<button class="btn btn-danger-custom btn-sm" onclick="eliminar(' + e.idEjercicio + ')" title="Eliminar"><i class="fas fa-trash"></i></button>'
              + '</td></tr>';
    });
    $('#totalEj').text(visibles + ' de ' + ejercicios.length + ' ejercicios');
    $('#bodyEj').html(filas || '<tr><td colspan="7" class="text-center py-4 text-muted">No hay ejercicios que coincidan</td></tr>');
}

// Si el valor guardado no esta en el desplegable (datos viejos), se agrega para no perderlo al editar
function fijarSelect(sel, valor) {
    if (valor && $(sel + ' option[value="' + valor + '"]').length === 0) {
        $(sel).append($('<option>').val(valor).text(valor));
    }
    $(sel).val(valor || '');
}

function abrirNuevo() {
    $('#ejId').val('');
    $('#ejNombre, #ejGrupo, #ejDescripcion, #ejVideo, #ejImagen').val('');
    $('#ejNivel, #ejObjetivo').val('');
    $('#ejActivo').val('true');
    $('#modalEjTitulo').html('<i class="fas fa-plus mr-2" style="color:var(--color-acento);"></i>Nuevo Ejercicio');
    $('#modalEj').modal('show');
}

function editar(id) {
    var e = ejercicios.filter(function(x) { return x.idEjercicio === id; })[0];
    if (!e) return;
    $('#ejId').val(e.idEjercicio);
    $('#ejNombre').val(e.nombre || '');
    $('#ejGrupo').val(e.grupoMuscular || '');
    fijarSelect('#ejNivel', e.nivel);
    fijarSelect('#ejObjetivo', e.objetivoPrincipal);
    $('#ejActivo').val(e.activo ? 'true' : 'false');
    $('#ejDescripcion').val(e.descripcion || '');
    $('#ejVideo').val(e.urlVideo || '');
    $('#ejImagen').val(e.imagenReferencia || '');
    $('#modalEjTitulo').html('<i class="fas fa-edit mr-2" style="color:#F39C12;"></i>Editar Ejercicio');
    $('#modalEj').modal('show');
}

function guardarEjercicio() {
    var nombre = $.trim($('#ejNombre').val()), grupo = $.trim($('#ejGrupo').val());
    if (!nombre) { Swal.fire('Atención', 'Ingresá el nombre del ejercicio', 'warning'); return; }
    if (!grupo)  { Swal.fire('Atención', 'Ingresá el grupo muscular', 'warning'); return; }

    $.ajax({
        url: ctx + '/EjercicioServlet', method: 'POST', dataType: 'json',
        data: {
            action: 'guardar', id: $('#ejId').val(), nombre: nombre, grupoMuscular: grupo,
            nivel: $('#ejNivel').val(), objetivoPrincipal: $('#ejObjetivo').val(),
            activo: $('#ejActivo').val(), descripcion: $('#ejDescripcion').val(),
            urlVideo: $('#ejVideo').val(), imagenReferencia: $('#ejImagen').val()
        },
        success: function(r) {
            if (r.success) {
                $('#modalEj').modal('hide');
                Swal.fire({ icon: 'success', title: r.mensaje, timer: 1500, showConfirmButton: false });
                cargarEjercicios();
            } else {
                Swal.fire('Error', r.mensaje || 'No se pudo guardar', 'error');
            }
        },
        error: function() { Swal.fire('Error', 'Error al conectar con el servidor', 'error'); }
    });
}

function cambiarEstado(id, activo) {
    $.ajax({
        url: ctx + '/EjercicioServlet', method: 'POST', dataType: 'json',
        data: { action: 'estado', id: id, activo: activo },
        success: function(r) {
            if (r.success) cargarEjercicios();
            else Swal.fire('Error', r.mensaje || 'No se pudo cambiar el estado', 'error');
        },
        error: function() { Swal.fire('Error', 'Error al conectar con el servidor', 'error'); }
    });
}

function eliminar(id) {
    Swal.fire({
        title: '¿Eliminar ejercicio?',
        text: 'Si ya forma parte de algún plan, se desactivará en lugar de eliminarse.',
        icon: 'warning', showCancelButton: true,
        confirmButtonColor: '#FF6B6B', cancelButtonColor: '#6c757d',
        confirmButtonText: 'Sí, continuar', cancelButtonText: 'Cancelar'
    }).then(function(res) {
        if (!res.isConfirmed) return;
        $.ajax({
            url: ctx + '/EjercicioServlet', method: 'POST', dataType: 'json',
            data: { action: 'eliminar', id: id },
            success: function(r) {
                if (r.success) {
                    Swal.fire(r.desactivado ? 'Desactivado' : 'Eliminado', r.mensaje, r.desactivado ? 'info' : 'success');
                    cargarEjercicios();
                } else {
                    Swal.fire('Error', r.mensaje || 'No se pudo eliminar', 'error');
                }
            },
            error: function() { Swal.fire('Error', 'Error al conectar con el servidor', 'error'); }
        });
    });
}
</script>
</body>
</html>
