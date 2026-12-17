<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    if (session.getAttribute("username") == null) {
        response.sendRedirect(request.getContextPath() + "/index.jsp");
        return;
    }
    response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);
    String usuarioNombre = (String) session.getAttribute("usuarioNombre");
%>
<!DOCTYPE html>
<html lang="es">
<head>
    <script src="<%= request.getContextPath() %>/dist/js/gym-ui.js"></script>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>GymManagerPro | Planes Nutricionales</title>
    <link rel="icon" type="image/png" href="<%= request.getContextPath() %>/imagenes/favicon.png">
    <link href="<%= request.getContextPath() %>/libs/bootstrap-4.6.0/css/bootstrap.min.css" rel="stylesheet">
    <link rel="stylesheet" href="<%= request.getContextPath() %>/libs/fontawesome/css/all.min.css">
    <script src="<%= request.getContextPath() %>/libs/jquery/jquery-3.6.0.min.js"></script>
    <script src="<%= request.getContextPath() %>/libs/bootstrap-4.6.0/js/bootstrap.bundle.min.js"></script>
    <script src="<%= request.getContextPath() %>/libs/sweetalert2/sweetalert2.all.min.js"></script>
    <style>
        :root { --bg-primary:#121824; --bg-secondary:#1A2332; --bg-card:#1E2A3A; --text-primary:#F5F0E8; --text-secondary:#A0AEC0; --color-acento:#00E676; --color-info:#4A90E2; --color-coral:#FF6B6B; --border-color:#2D3748; }
        body { background:var(--bg-primary); color:var(--text-primary); font-family:'Segoe UI',sans-serif; padding:20px; }
        .card { background:var(--bg-card) !important; border:1px solid var(--border-color) !important; border-radius:12px !important; }
        .card-header { background:var(--bg-secondary) !important; border-bottom:1px solid var(--border-color) !important; color:var(--text-primary); font-weight:600; border-radius:12px 12px 0 0 !important; }
        .table { color:var(--text-primary) !important; }
        .table td, .table th { border-color:var(--border-color) !important; vertical-align:middle; }
        .table thead th { background:var(--bg-secondary); color:var(--text-secondary); font-size:.8rem; text-transform:uppercase; border:none; }
        .badge-obj { padding:4px 10px; border-radius:20px; font-size:.8rem; font-weight:600; }
        .badge-GANAR_MUSCULO { background:#F39C12; color:#000; }
        .badge-BAJAR_PESO { background:#3498DB; color:#fff; }
        .badge-MANTENIMIENTO { background:#2ECC71; color:#000; }
        .btn-acento { background:var(--color-acento); border:none; color:#000; font-weight:600; border-radius:8px; padding:6px 14px; }
        .btn-warning-custom { background:#F39C12; border:none; color:#000; font-weight:600; border-radius:8px; padding:6px 14px; }
        .btn-danger-custom { background:var(--color-coral); border:none; color:#000; border-radius:8px; padding:6px 14px; }
        .modal-content { background:var(--bg-card); color:var(--text-primary); border:1px solid var(--border-color); }
        .modal-header { background:var(--bg-secondary); border-bottom:1px solid var(--border-color); }
        .close { color:var(--text-primary) !important; }
        .macro-badge { display:inline-block; padding:6px 14px; border-radius:20px; font-weight:600; margin:4px; }
        .macro-cal  { background:var(--color-info); color:#fff; }
        .macro-prot { background:#2ECC71; color:#000; }
        .macro-carb { background:#F1C40F; color:#000; }
        .macro-gras { background:#E74C3C; color:#fff; }
        .comida-card { background:var(--bg-secondary); border-radius:8px; padding:14px; margin-bottom:10px; border-left:4px solid var(--color-info); }
        .comida-titulo { font-weight:700; margin-bottom:6px; }
        .comida-desc { color:var(--text-secondary); font-size:.9rem; line-height:1.5; }
        .tips-box { background:rgba(74,144,226,0.1); border:1px solid var(--color-info); border-radius:8px; padding:12px; margin-top:10px; }
        .form-control { background:var(--bg-secondary) !important; border:1px solid var(--border-color) !important; color:var(--text-primary) !important; border-radius:8px !important; }
        .form-control:focus { border-color:var(--color-acento) !important; box-shadow:0 0 0 .2rem rgba(0,230,118,.25) !important; }
        textarea.form-control { min-height:60px; }
        .dia-edit-block { background:var(--bg-secondary); border-radius:8px; padding:14px; margin-bottom:12px; border-left:4px solid var(--color-acento); }
        .dia-edit-titulo { font-weight:700; color:var(--color-acento); margin-bottom:10px; display:flex; justify-content:space-between; align-items:center; }
        label.small-label { color:var(--text-secondary); font-size:.75rem; margin-bottom:2px; display:block; }
        .comida-edit-row { margin-bottom:10px; }
    </style>
</head>
<body>
<div class="container-fluid" style="max-width:1400px; margin:0 auto;">

    <div class="d-flex justify-content-between align-items-center mb-4">
        <div>
            <h1 style="font-weight:700;"><i class="fas fa-apple-alt" style="color:var(--color-acento);"></i> Planes Nutricionales</h1>
            <p style="color:var(--text-secondary);">Planes de nutrición generados por IA</p>
        </div>
        <a href="<%= request.getContextPath() %>/dashboard.jsp" class="btn btn-secondary"><i class="fas fa-arrow-left"></i> Volver</a>
    </div>

    <div class="card">
        <div class="card-header d-flex align-items-center">
            <span class="mr-auto"><i class="fas fa-list mr-2"></i>Lista de Planes Nutricionales</span>
            <span class="badge badge-secondary" id="totalPlanes">Cargando...</span>
        </div>
        <div class="card-body p-0">
            <div class="table-responsive">
                <table class="table mb-0">
                    <thead>
                        <tr>
                            <th>ID</th><th>Alumno</th><th class="text-center">Objetivo</th>
                            <th class="text-center">Calorías</th><th class="text-center">Proteínas</th>
                            <th class="text-center">Carbos</th><th class="text-center">Grasas</th>
                            <th class="text-center">Fecha</th><th class="text-center">Acciones</th>
                        </tr>
                    </thead>
                    <tbody id="bodyPlanes">
                        <tr><td colspan="9" class="text-center py-4"><i class="fas fa-spinner fa-spin mr-2"></i>Cargando...</td></tr>
                    </tbody>
                </table>
            </div>
        </div>
    </div>
</div>

<!-- MODAL DETALLE (SOLO LECTURA) -->
<div class="modal fade" id="modalDetalle" tabindex="-1">
    <div class="modal-dialog modal-lg">
        <div class="modal-content">
            <div class="modal-header">
                <h5 class="modal-title"><i class="fas fa-utensils mr-2" style="color:var(--color-acento);"></i><span id="modalTitulo"></span></h5>
                <button type="button" class="close" data-dismiss="modal">&times;</button>
            </div>
            <div class="modal-body" id="modalCuerpo"></div>
            <div class="modal-footer">
                <button class="btn btn-secondary" data-dismiss="modal">Cerrar</button>
                <button class="btn btn-acento" onclick="imprimirPlan()"><i class="fas fa-print mr-1"></i>Imprimir</button>
            </div>
        </div>
    </div>
</div>

<!-- MODAL EDICIÓN -->
<div class="modal fade" id="modalEditar" tabindex="-1">
    <div class="modal-dialog modal-xl">
        <div class="modal-content">
            <div class="modal-header">
                <h5 class="modal-title"><i class="fas fa-edit mr-2" style="color:#F39C12;"></i>Editar Plan Nutricional</h5>
                <button type="button" class="close" data-dismiss="modal">&times;</button>
            </div>
            <div class="modal-body">
                <input type="hidden" id="editIdPlan">
                <div class="row mb-3">
                    <div class="col-md-4 form-group">
                        <label>Nombre del plan</label>
                        <input type="text" class="form-control" id="editNombre">
                    </div>
                    <div class="col-md-2 form-group">
                        <label>Objetivo</label>
                        <select class="form-control" id="editObjetivo">
                            <option value="GANAR_MUSCULO">Ganar Músculo</option>
                            <option value="BAJAR_PESO">Bajar Peso</option>
                            <option value="MANTENIMIENTO">Mantenimiento</option>
                        </select>
                    </div>
                    <div class="col-md-2 form-group">
                        <label>Calorías</label>
                        <input type="number" class="form-control" id="editCalorias">
                    </div>
                    <div class="col-md-2 form-group">
                        <label>Proteínas (g)</label>
                        <input type="number" class="form-control" id="editProteinas">
                    </div>
                    <div class="col-md-1 form-group">
                        <label>Carbos (g)</label>
                        <input type="number" class="form-control" id="editCarbohidratos">
                    </div>
                    <div class="col-md-1 form-group">
                        <label>Grasas (g)</label>
                        <input type="number" class="form-control" id="editGrasas">
                    </div>
                </div>
                <hr style="border-color:var(--border-color);">
                <h6 style="color:var(--color-acento);"><i class="fas fa-calendar-week mr-2"></i>Comidas por día</h6>
                <div id="diasEditContainer"></div>
            </div>
            <div class="modal-footer">
                <button class="btn btn-secondary" data-dismiss="modal">Cancelar</button>
                <button class="btn btn-acento" onclick="guardarEdicion()"><i class="fas fa-save mr-1"></i>Guardar cambios</button>
            </div>
        </div>
    </div>
</div>

<script>
var ctx = '<%= request.getContextPath() %>';
var detallesEliminados = [];
var diasNombre = ['', 'Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes', 'Sábado', 'Domingo'];
var etiquetasComida = { 'DESAYUNO':'Desayuno', 'MEDIA_MANANA':'Media Mañana', 'ALMUERZO':'Almuerzo', 'MERIENDA':'Merienda', 'CENA':'Cena' };
var ordenComidasFijo = ['DESAYUNO', 'MEDIA_MANANA', 'ALMUERZO', 'MERIENDA', 'CENA'];

$(document).ready(function() { cargarPlanes(); });

function cargarPlanes() {
    $.ajax({
        url: ctx + '/PlanNutricionalServlet?action=listar',
        dataType: 'json',
        success: function(data) {
            $('#totalPlanes').text(data.length + ' planes');
            if (data.length === 0) {
                $('#bodyPlanes').html('<tr><td colspan="9" class="text-center py-4 text-muted">No hay planes registrados</td></tr>');
                return;
            }
            var rows = '';
            for (var i = 0; i < data.length; i++) {
                var p = data[i];
                var objLabel = p.objetivo === 'GANAR_MUSCULO' ? 'Ganar Músculo' : p.objetivo === 'BAJAR_PESO' ? 'Bajar Peso' : 'Mantenimiento';
                rows += '<tr>';
                rows += '<td class="text-center">' + p.idPlanNutricional + '</td>';
                rows += '<td><strong>' + (p.nombreAlumno || 'Alumno #' + p.idAlumno) + '</strong></td>';
                rows += '<td class="text-center"><span class="badge-obj badge-' + p.objetivo + '">' + objLabel + '</span></td>';
                rows += '<td class="text-center">' + (p.caloriasDiarias || 0) + ' kcal</td>';
                rows += '<td class="text-center">' + (p.proteinasDiarias || 0) + 'g</td>';
                rows += '<td class="text-center">' + (p.carbosDiarios || 0) + 'g</td>';
                rows += '<td class="text-center">' + (p.grasasDiarias || 0) + 'g</td>';
                rows += '<td class="text-center">' + (p.fechaAsignacion || '-') + '</td>';
                rows += '<td class="text-center">';
                rows += '<button class="btn btn-acento btn-sm mr-1" onclick="verDetalle(' + p.idPlanNutricional + ', \'' + (p.nombreAlumno || 'Alumno') + '\', ' + p.caloriasDiarias + ', ' + p.proteinasDiarias + ', ' + p.carbosDiarios + ', ' + p.grasasDiarias + ')"><i class="fas fa-eye"></i></button>';
                rows += '<button class="btn btn-warning-custom btn-sm mr-1" onclick="abrirEdicion(' + p.idPlanNutricional + ', \'' + (p.nombre || '').replace(/'/g,"\\'") + '\', \'' + p.objetivo + '\', ' + p.caloriasDiarias + ', ' + p.proteinasDiarias + ', ' + p.carbosDiarios + ', ' + p.grasasDiarias + ')"><i class="fas fa-edit"></i></button>';
                rows += '<button class="btn btn-danger-custom btn-sm" onclick="eliminarPlan(' + p.idPlanNutricional + ')"><i class="fas fa-trash"></i></button>';
                rows += '</td></tr>';
            }
            $('#bodyPlanes').html(rows);
        },
        error: function() { $('#bodyPlanes').html('<tr><td colspan="9" class="text-center py-4 text-danger">Error al cargar</td></tr>'); }
    });
}

function verDetalle(idPlan, nombreAlumno, cal, prot, carb, gras) {
    $('#modalTitulo').text('Plan Nutricional — ' + nombreAlumno);
    var html = '<div class="mb-3">';
    html += '<span class="macro-badge macro-cal"><i class="fas fa-fire"></i> ' + cal + ' kcal/día</span>';
    html += '<span class="macro-badge macro-prot">Proteínas: ' + prot + 'g</span>';
    html += '<span class="macro-badge macro-carb">Carbos: ' + carb + 'g</span>';
    html += '<span class="macro-badge macro-gras">Grasas: ' + gras + 'g</span>';
    html += '</div>';
    html += '<div id="detalleComidas"><div class="text-center py-3"><i class="fas fa-spinner fa-spin" style="color:var(--color-acento);"></i> Cargando comidas...</div></div>';
    $('#modalCuerpo').html(html);
    $('#modalDetalle').modal('show');

    $.ajax({
        url: ctx + '/PlanNutricionalServlet?action=detalle&id=' + idPlan,
        dataType: 'json',
        success: function(data) {
            if (!data || data.length === 0) {
                $('#detalleComidas').html('<p class="text-muted text-center">No hay detalle de comidas registrado.</p>');
                return;
            }
            var iconos = { 'DESAYUNO':'fas fa-sun', 'MEDIA_MANANA':'fas fa-coffee', 'ALMUERZO':'fas fa-cloud-sun', 'MERIENDA':'fas fa-cookie', 'CENA':'fas fa-moon' };
            var coloresTipo = { 'estricto':'#00E676', 'flexible':'#F39C12', 'libre':'#9B59B6' };
            var etiquetasTipo = { 'estricto':'Estricto', 'flexible':'Flexible', 'libre':'Libre' };

            var porDia = {};
            var tieneDias = false;
            for (var i = 0; i < data.length; i++) {
                var c = data[i];
                if (c.diaSemana) {
                    tieneDias = true;
                    if (!porDia[c.diaSemana]) porDia[c.diaSemana] = { tipoDia: c.tipoDia, comidas: [] };
                    porDia[c.diaSemana].comidas.push(c);
                }
            }

            var html = '';
            if (tieneDias) {
                for (var dia = 1; dia <= 7; dia++) {
                    if (!porDia[dia]) continue;
                    var info = porDia[dia];
                    var colorTipo = coloresTipo[info.tipoDia] || '#00E676';
                    var etiquetaTipo = etiquetasTipo[info.tipoDia] || info.tipoDia || '';

                    html += '<div class="mb-3" style="border-left:4px solid ' + colorTipo + '; border-radius:8px; background:rgba(255,255,255,0.03); padding:14px;">';
                    html += '<div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:10px;">';
                    html += '<strong style="font-size:1.05rem;">' + diasNombre[dia] + '</strong>';
                    html += '<span style="font-size:.8rem; padding:3px 10px; border-radius:12px; background:' + colorTipo + '; color:#000;">' + etiquetaTipo + '</span>';
                    html += '</div>';

                    info.comidas.sort(function(a, b) { return ordenComidasFijo.indexOf(a.comida) - ordenComidasFijo.indexOf(b.comida); });

                    for (var j = 0; j < info.comidas.length; j++) {
                        var c = info.comidas[j];
                        var icon = iconos[c.comida] || 'fas fa-utensils';
                        var etiqueta = etiquetasComida[c.comida] || c.comida;
                        html += '<div class="comida-card" style="margin-bottom:6px;">';
                        html += '<div class="comida-titulo"><i class="' + icon + ' mr-2"></i>' + etiqueta + '</div>';
                        html += '<div class="comida-desc">' + (c.descripcion || '') + '</div>';
                        html += '</div>';
                    }
                    html += '</div>';
                }
            } else {
                for (var i = 0; i < data.length; i++) {
                    var c = data[i];
                    var icon = iconos[c.comida] || 'fas fa-utensils';
                    var etiqueta = etiquetasComida[c.comida] || c.comida;
                    html += '<div class="comida-card">'
                          + '<div class="comida-titulo"><i class="' + icon + ' mr-2"></i>' + etiqueta + '</div>'
                          + '<div class="comida-desc">' + (c.descripcion || '') + '</div>'
                          + '</div>';
                }
            }
            $('#detalleComidas').html(html);
        },
        error: function() { $('#detalleComidas').html('<p class="text-danger text-center">Error al cargar comidas.</p>'); }
    });
}

// EDICIÓN

function abrirEdicion(idPlan, nombre, objetivo, cal, prot, carb, gras) {
    $('#editIdPlan').val(idPlan);
    $('#editNombre').val(nombre);
    $('#editObjetivo').val(objetivo);
    $('#editCalorias').val(cal);
    $('#editProteinas').val(prot);
    $('#editCarbohidratos').val(carb);
    $('#editGrasas').val(gras);
    detallesEliminados = [];
    $('#diasEditContainer').html('<div class="text-center py-3"><i class="fas fa-spinner fa-spin" style="color:var(--color-acento);"></i></div>');
    $('#modalEditar').modal('show');

    $.ajax({
        url: ctx + '/PlanNutricionalServlet?action=detalle&id=' + idPlan,
        dataType: 'json',
        success: function(data) {
            // Agrupar por día — si no hay dia_semana, todo va al "día 0" (sin agrupar)
            var porDia = {};
            var tieneDias = false;
            for (var i = 0; i < data.length; i++) {
                var c = data[i];
                var dia = c.diaSemana || 0;
                if (c.diaSemana) tieneDias = true;
                if (!porDia[dia]) porDia[dia] = { tipoDia: c.tipoDia || 'estricto', comidas: {} };
                porDia[dia].comidas[c.comida] = c;
            }

            var html = '';
            if (tieneDias) {
                for (var dia = 1; dia <= 7; dia++) {
                    var info = porDia[dia] || { tipoDia: dia <= 5 ? 'estricto' : (dia === 6 ? 'flexible' : 'libre'), comidas: {} };
                    html += bloqueDiaEditHtml(dia, info);
                }
            } else {
                // Plan viejo sin días — mostrar edición simple sin agrupar por día
                html += '<p class="text-muted">Este plan no tiene desglose por día. Los cambios se guardarán como comidas generales.</p>';
                html += bloqueDiaEditHtml(0, porDia[0] || { tipoDia: 'estricto', comidas: {} });
            }
            $('#diasEditContainer').html(html);
        },
        error: function() { $('#diasEditContainer').html('<p class="text-danger text-center">Error al cargar el detalle.</p>'); }
    });
}

function bloqueDiaEditHtml(dia, info) {
    var titulo = dia > 0 ? diasNombre[dia] : 'Comidas generales';
    var html = '<div class="dia-edit-block" data-dia="' + dia + '">';
    html += '<div class="dia-edit-titulo"><span>' + titulo + '</span>';
    if (dia > 0) {
        html += '<select class="form-control tipo-dia-select" style="width:150px; display:inline-block;">'
              + '<option value="estricto"' + (info.tipoDia === 'estricto' ? ' selected' : '') + '>Estricto</option>'
              + '<option value="flexible"' + (info.tipoDia === 'flexible' ? ' selected' : '') + '>Flexible</option>'
              + '<option value="libre"' + (info.tipoDia === 'libre' ? ' selected' : '') + '>Libre</option>'
              + '</select>';
    }
    html += '</div>';

    for (var i = 0; i < ordenComidasFijo.length; i++) {
        var tipoComida = ordenComidasFijo[i];
        var c = info.comidas[tipoComida];
        var idDetalle = c ? c.idDetalle : 0;
        var descripcion = c ? c.descripcion : '';
        html += '<div class="comida-edit-row">';
        html += '<label class="small-label">' + etiquetasComida[tipoComida] + '</label>';
        html += '<input type="hidden" class="det-idDetalle" value="' + idDetalle + '">';
        html += '<input type="hidden" class="det-comida" value="' + tipoComida + '">';
        html += '<textarea class="form-control det-descripcion" rows="2" placeholder="Descripción de la comida...">' + (descripcion || '').replace(/</g,'&lt;') + '</textarea>';
        html += '</div>';
    }
    html += '</div>';
    return html;
}

function guardarEdicion() {
    var idPlan = $('#editIdPlan').val();
    var params = new URLSearchParams();
    params.append('action', 'guardar-editado');
    params.append('idPlan', idPlan);
    params.append('nombre', $('#editNombre').val());
    params.append('objetivo', $('#editObjetivo').val());
    params.append('calorias', $('#editCalorias').val());
    params.append('proteinas', $('#editProteinas').val());
    params.append('carbohidratos', $('#editCarbohidratos').val());
    params.append('grasas', $('#editGrasas').val());

    $('.dia-edit-block').each(function() {
        var dia = $(this).data('dia');
        var tipoDia = $(this).find('.tipo-dia-select').val() || 'estricto';

        $(this).find('.comida-edit-row').each(function() {
            var descripcion = $(this).find('.det-descripcion').val();
            if (!descripcion || !descripcion.trim()) return;

            params.append('idDetalle[]', $(this).find('.det-idDetalle').val());
            params.append('comida[]', $(this).find('.det-comida').val());
            params.append('descripcion[]', descripcion);
            params.append('diaSemana[]', dia);
            params.append('tipoDia[]', tipoDia);
            params.append('ordenComida[]', ordenComidasFijo.indexOf($(this).find('.det-comida').val()) + 1);
        });
    });

    detallesEliminados.forEach(function(id) { params.append('detallesEliminados[]', id); });

    $.ajax({
        url: ctx + '/PlanNutricionalServlet',
        method: 'POST',
        data: params.toString(),
        contentType: 'application/x-www-form-urlencoded',
        dataType: 'json',
        success: function(resp) {
            if (resp.success) {
                $('#modalEditar').modal('hide');
                Swal.fire('Guardado', 'Plan nutricional actualizado correctamente', 'success');
                cargarPlanes();
            } else {
                Swal.fire('Error', resp.mensaje || 'No se pudo guardar', 'error');
            }
        },
        error: function() { Swal.fire('Error', 'Error al guardar los cambios', 'error'); }
    });
}

function eliminarPlan(id) {
    Swal.fire({ title:'¿Eliminar plan?', text:'Se desactivará el plan nutricional.', icon:'warning', showCancelButton:true, confirmButtonColor:'#FF6B6B', cancelButtonColor:'#6c757d', confirmButtonText:'Sí, eliminar', cancelButtonText:'Cancelar' })
    .then(function(result) {
        if (result.isConfirmed) {
            $.ajax({
                url: ctx + '/PlanNutricionalServlet?action=eliminar&id=' + id,
                dataType: 'json',
                success: function(resp) {
                    if (resp.success) { Swal.fire('Eliminado','Plan eliminado','success'); cargarPlanes(); }
                    else { Swal.fire('Error','No se pudo eliminar','error'); }
                },
                error: function() { Swal.fire('Error','Error al eliminar','error'); }
            });
        }
    });
}

function imprimirPlan() {
    var contenido = $('#modalCuerpo').html();
    var titulo = $('#modalTitulo').text();
    var ventana = window.open('','_blank');
    ventana.document.write('<html><head><title>' + titulo + '</title><style>body{font-family:Arial,sans-serif;padding:20px;} .comida-card{border-left:4px solid #00E676;padding:10px;margin-bottom:10px;background:#f9f9f9;} .comida-titulo{font-weight:bold;} .comida-desc{color:#555;} .macro-badge{display:inline-block;padding:4px 10px;border-radius:10px;margin:3px;font-size:.85rem;}</style></head><body>');
    ventana.document.write('<h2>' + titulo + '</h2>' + contenido);
    ventana.document.write('</body></html>');
    ventana.document.close();
    ventana.print();
}
</script>
</body>
</html>
