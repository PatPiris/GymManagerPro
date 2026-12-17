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
    <title>GymManagerPro | Alimentos</title>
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
        .macro { font-variant-numeric:tabular-nums; }
        .desc-corta { color:var(--text-secondary); font-size:.85rem; max-width:340px; }
        tr.inactivo td { opacity:.55; }
    </style>
</head>
<body>
<div class="container-fluid" style="max-width:1400px; margin:0 auto;">

    <div class="d-flex flex-wrap justify-content-between align-items-center mb-4">
        <div>
            <h1 style="font-weight:700;"><i class="fas fa-apple-alt" style="color:var(--color-acento);"></i> Alimentos</h1>
            <p style="color:var(--text-secondary);">Base de alimentos que usan los planes nutricionales (valores nutricionales por 100 gramos)</p>
        </div>
        <div>
            <button class="btn btn-acento mr-2" onclick="abrirNuevo()"><i class="fas fa-plus mr-1"></i>Nuevo Alimento</button>
            <a href="<%= request.getContextPath() %>/dashboard.jsp" class="btn btn-secondary"><i class="fas fa-arrow-left"></i> Volver</a>
        </div>
    </div>

    <div class="card mb-3">
        <div class="card-body">
            <div class="row">
                <div class="col-md-5 form-group mb-2">
                    <label>Buscar</label>
                    <input type="text" id="filtroTexto" class="form-control" placeholder="Nombre del alimento..." oninput="pintarTabla()">
                </div>
                <div class="col-md-4 form-group mb-2">
                    <label>Categoría</label>
                    <select id="filtroCategoria" class="form-control" onchange="pintarTabla()"><option value="">Todas</option></select>
                </div>
                <div class="col-md-3 form-group mb-2">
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
            <span class="mr-auto"><i class="fas fa-list mr-2"></i>Lista de alimentos</span>
            <span class="badge badge-secondary" id="totalAl">Cargando...</span>
        </div>
        <div class="card-body p-0">
            <div class="table-responsive">
                <table class="table mb-0">
                    <thead>
                        <tr>
                            <th>ID</th><th>Alimento</th><th>Categoría</th><th>Unidad</th>
                            <th class="text-right">Calorías</th><th class="text-right">Prot. (g)</th>
                            <th class="text-right">Carb. (g)</th><th class="text-right">Grasas (g)</th>
                            <th class="text-center">Estado</th><th class="text-center">Acciones</th>
                        </tr>
                    </thead>
                    <tbody id="bodyAl">
                        <tr><td colspan="10" class="text-center py-4"><i class="fas fa-spinner fa-spin mr-2"></i>Cargando...</td></tr>
                    </tbody>
                </table>
            </div>
        </div>
    </div>
</div>

<!-- MODAL ALTA / EDICIÓN -->
<div class="modal fade" id="modalAl" tabindex="-1">
    <div class="modal-dialog modal-lg">
        <div class="modal-content">
            <div class="modal-header">
                <h5 class="modal-title" id="modalAlTitulo"><i class="fas fa-apple-alt mr-2" style="color:var(--color-acento);"></i>Nuevo Alimento</h5>
                <button type="button" class="close" data-dismiss="modal">&times;</button>
            </div>
            <div class="modal-body">
                <input type="hidden" id="alId">
                <div class="row">
                    <div class="col-md-6 form-group">
                        <label>Nombre *</label>
                        <input type="text" id="alNombre" class="form-control" maxlength="100" placeholder="Ej: Pechuga de pollo">
                    </div>
                    <div class="col-md-3 form-group">
                        <label>Categoría *</label>
                        <input type="text" id="alCategoria" class="form-control" list="listaCategorias" placeholder="Ej: Carnes">
                        <datalist id="listaCategorias"></datalist>
                    </div>
                    <div class="col-md-3 form-group">
                        <label>Unidad de medida</label>
                        <input type="text" id="alUnidad" class="form-control" list="listaUnidades" placeholder="Ej: gramos">
                        <datalist id="listaUnidades"></datalist>
                    </div>
                    <div class="col-md-3 form-group">
                        <label>Calorías (kcal) *</label>
                        <input type="number" id="alCalorias" class="form-control" min="0" max="1000" step="0.1">
                    </div>
                    <div class="col-md-3 form-group">
                        <label>Proteínas (g) *</label>
                        <input type="number" id="alProteinas" class="form-control" min="0" max="200" step="0.1">
                    </div>
                    <div class="col-md-3 form-group">
                        <label>Carbohidratos (g) *</label>
                        <input type="number" id="alCarbos" class="form-control" min="0" max="200" step="0.1">
                    </div>
                    <div class="col-md-3 form-group">
                        <label>Grasas (g) *</label>
                        <input type="number" id="alGrasas" class="form-control" min="0" max="200" step="0.1">
                    </div>
                    <div class="col-md-6 form-group">
                        <label>Estado</label>
                        <select id="alActivo" class="form-control">
                            <option value="true">Activo (se ofrece en los planes)</option>
                            <option value="false">Inactivo</option>
                        </select>
                    </div>
                    <div class="col-md-6 form-group">
                        <label>Control rápido</label>
                        <div id="alChequeo" class="form-control" style="height:auto; color:var(--text-secondary);">Kcal estimadas por macros: -</div>
                    </div>
                </div>
            </div>
            <div class="modal-footer">
                <button class="btn btn-secondary" data-dismiss="modal">Cancelar</button>
                <button class="btn btn-acento" onclick="guardarAlimento()"><i class="fas fa-save mr-1"></i>Guardar</button>
            </div>
        </div>
    </div>
</div>

<script>
var ctx = '<%= request.getContextPath() %>';
var alimentos = [];

$(document).ready(function() {
    cargarOpciones();
    cargarAlimentos();
    $('#alProteinas, #alCarbos, #alGrasas').on('input', chequeo);
});

function esc(t) { return $('<div>').text(t == null ? '' : t).html(); }
function num(v) { return (v == null || v === '') ? '-' : Number(v).toLocaleString('es-PY', { maximumFractionDigits: 1 }); }

// Ayuda visual: 4 kcal/g proteina y carbohidrato, 9 kcal/g grasa
function chequeo() {
    var p = parseFloat($('#alProteinas').val()), c = parseFloat($('#alCarbos').val()), g = parseFloat($('#alGrasas').val());
    if (isNaN(p) || isNaN(c) || isNaN(g)) { $('#alChequeo').text('Kcal estimadas por macros: -'); return; }
    $('#alChequeo').text('Kcal estimadas por macros: ' + Math.round(p * 4 + c * 4 + g * 9) + ' kcal');
}

function cargarOpciones() {
    $.ajax({
        url: ctx + '/AlimentoServlet?action=opciones', dataType: 'json',
        success: function(o) {
            var dc = '', du = '';
            (o.categorias || []).forEach(function(v) { dc += '<option value="' + esc(v) + '">'; });
            (o.unidades || []).forEach(function(v) { du += '<option value="' + esc(v) + '">'; });
            $('#listaCategorias').html(dc);
            $('#listaUnidades').html(du);
        }
    });
}

function cargarAlimentos() {
    $.ajax({
        url: ctx + '/AlimentoServlet?action=listar', dataType: 'json',
        success: function(data) {
            alimentos = data || [];
            llenarFiltro();
            pintarTabla();
        },
        error: function() {
            $('#bodyAl').html('<tr><td colspan="10" class="text-center py-4 text-danger">Error al cargar los alimentos</td></tr>');
            $('#totalAl').text('Error');
        }
    });
}

function llenarFiltro() {
    var cats = {};
    alimentos.forEach(function(a) { if (a.categoria) cats[a.categoria] = true; });
    var v = $('#filtroCategoria').val(), h = '<option value="">Todas</option>';
    Object.keys(cats).sort().forEach(function(k) { h += '<option value="' + esc(k) + '">' + esc(k) + '</option>'; });
    $('#filtroCategoria').html(h).val(v);
}

function pintarTabla() {
    var txt = ($('#filtroTexto').val() || '').toLowerCase();
    var c = $('#filtroCategoria').val(), s = $('#filtroEstado').val();
    var filas = '', visibles = 0;
    // orden: categoria y, dentro de cada una, nombre (A-Z)
    alimentos.sort(function(x, y) {
        return (x.categoria || '').localeCompare(y.categoria || '', 'es') || (x.nombre || '').localeCompare(y.nombre || '', 'es');
    });
    alimentos.forEach(function(a) {
        if (c && a.categoria !== c) return;
        if (s === '1' && !a.activo) return;
        if (s === '0' && a.activo) return;
        if (txt && (a.nombre || '').toLowerCase().indexOf(txt) < 0) return;
        visibles++;
        filas += '<tr class="' + (a.activo ? '' : 'inactivo') + '">'
              + '<td>' + a.idAlimento + '</td>'
              + '<td><strong>' + esc(a.nombre) + '</strong></td>'
              + '<td><span class="badge-nivel">' + esc(a.categoria || '-') + '</span></td>'
              + '<td>' + esc(a.unidadMedida || '-') + '</td>'
              + '<td class="text-right macro">' + num(a.calorias) + '</td>'
              + '<td class="text-right macro">' + num(a.proteinas) + '</td>'
              + '<td class="text-right macro">' + num(a.carbohidratos) + '</td>'
              + '<td class="text-right macro">' + num(a.grasas) + '</td>'
              + '<td class="text-center"><span class="badge-estado ' + (a.activo ? 'badge-on' : 'badge-off') + '">' + (a.activo ? 'Activo' : 'Inactivo') + '</span></td>'
              + '<td class="text-center" style="white-space:nowrap;">'
              + '<button class="btn btn-warning-custom btn-sm mr-1" onclick="editar(' + a.idAlimento + ')" title="Editar"><i class="fas fa-edit"></i></button>'
              + '<button class="btn btn-gris btn-sm mr-1" onclick="cambiarEstado(' + a.idAlimento + ',' + (!a.activo) + ')" title="' + (a.activo ? 'Desactivar' : 'Activar') + '"><i class="fas fa-' + (a.activo ? 'eye-slash' : 'eye') + '"></i></button>'
              + '<button class="btn btn-danger-custom btn-sm" onclick="eliminar(' + a.idAlimento + ')" title="Eliminar"><i class="fas fa-trash"></i></button>'
              + '</td></tr>';
    });
    $('#totalAl').text(visibles + ' de ' + alimentos.length + ' alimentos');
    $('#bodyAl').html(filas || '<tr><td colspan="10" class="text-center py-4 text-muted">No hay alimentos que coincidan</td></tr>');
}

function abrirNuevo() {
    $('#alId').val('');
    $('#alNombre, #alCategoria, #alCalorias, #alProteinas, #alCarbos, #alGrasas').val('');
    $('#alUnidad').val('gramos');
    $('#alActivo').val('true');
    chequeo();
    $('#modalAlTitulo').html('<i class="fas fa-plus mr-2" style="color:var(--color-acento);"></i>Nuevo Alimento');
    $('#modalAl').modal('show');
}

function editar(id) {
    var a = alimentos.filter(function(x) { return x.idAlimento === id; })[0];
    if (!a) return;
    $('#alId').val(a.idAlimento);
    $('#alNombre').val(a.nombre || '');
    $('#alCategoria').val(a.categoria || '');
    $('#alUnidad').val(a.unidadMedida || '');
    $('#alCalorias').val(a.calorias);
    $('#alProteinas').val(a.proteinas);
    $('#alCarbos').val(a.carbohidratos);
    $('#alGrasas').val(a.grasas);
    $('#alActivo').val(a.activo ? 'true' : 'false');
    chequeo();
    $('#modalAlTitulo').html('<i class="fas fa-edit mr-2" style="color:#F39C12;"></i>Editar Alimento');
    $('#modalAl').modal('show');
}

function guardarAlimento() {
    var nombre = $.trim($('#alNombre').val()), cat = $.trim($('#alCategoria').val());
    if (!nombre) { Swal.fire('Atención', 'Ingresá el nombre del alimento', 'warning'); return; }
    if (!cat)    { Swal.fire('Atención', 'Elegí o escribí la categoría', 'warning'); return; }
    var campos = [['#alCalorias', 'las calorías'], ['#alProteinas', 'las proteínas'], ['#alCarbos', 'los carbohidratos'], ['#alGrasas', 'las grasas']];
    for (var i = 0; i < campos.length; i++) {
        if ($.trim($(campos[i][0]).val()) === '' || isNaN(parseFloat($(campos[i][0]).val()))) {
            Swal.fire('Atención', 'Ingresá ' + campos[i][1] + ' (puede ser 0)', 'warning'); return;
        }
    }
    $.ajax({
        url: ctx + '/AlimentoServlet', method: 'POST', dataType: 'json',
        data: {
            action: 'guardar', id: $('#alId').val(), nombre: nombre, categoria: cat,
            unidadMedida: $.trim($('#alUnidad').val()), calorias: $('#alCalorias').val(),
            proteinas: $('#alProteinas').val(), carbohidratos: $('#alCarbos').val(),
            grasas: $('#alGrasas').val(), activo: $('#alActivo').val()
        },
        success: function(r) {
            if (r.success) {
                $('#modalAl').modal('hide');
                Swal.fire({ icon: 'success', title: r.mensaje, timer: 1500, showConfirmButton: false });
                cargarOpciones();
                cargarAlimentos();
            } else {
                Swal.fire('Error', r.mensaje || 'No se pudo guardar', 'error');
            }
        },
        error: function() { Swal.fire('Error', 'Error al conectar con el servidor', 'error'); }
    });
}

function cambiarEstado(id, activo) {
    $.ajax({
        url: ctx + '/AlimentoServlet', method: 'POST', dataType: 'json',
        data: { action: 'estado', id: id, activo: activo },
        success: function(r) {
            if (r.success) cargarAlimentos();
            else Swal.fire('Error', r.mensaje || 'No se pudo cambiar el estado', 'error');
        },
        error: function() { Swal.fire('Error', 'Error al conectar con el servidor', 'error'); }
    });
}

function eliminar(id) {
    Swal.fire({
        title: '¿Eliminar alimento?',
        text: 'Si ya forma parte de algún plan, se desactivará en lugar de eliminarse.',
        icon: 'warning', showCancelButton: true,
        confirmButtonColor: '#FF6B6B', cancelButtonColor: '#6c757d',
        confirmButtonText: 'Sí, continuar', cancelButtonText: 'Cancelar'
    }).then(function(res) {
        if (!res.isConfirmed) return;
        $.ajax({
            url: ctx + '/AlimentoServlet', method: 'POST', dataType: 'json',
            data: { action: 'eliminar', id: id },
            success: function(r) {
                if (r.success) {
                    Swal.fire(r.desactivado ? 'Desactivado' : 'Eliminado', r.mensaje, r.desactivado ? 'info' : 'success');
                    cargarAlimentos();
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
