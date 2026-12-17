<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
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
        <title>GymManagerPro | Planes de Entrenamiento</title>
        <link rel="icon" type="image/png" href="<%= request.getContextPath() %>/imagenes/favicon.png">
        <link href="<%= request.getContextPath() %>/libs/bootstrap-4.6.0/css/bootstrap.min.css" rel="stylesheet">
        <link rel="stylesheet" href="<%= request.getContextPath() %>/libs/fontawesome/css/all.min.css">
        <script src="<%= request.getContextPath() %>/libs/jquery/jquery-3.6.0.min.js"></script>
        <script src="<%= request.getContextPath() %>/libs/bootstrap-4.6.0/js/bootstrap.bundle.min.js"></script>
        <script src="<%= request.getContextPath() %>/libs/sweetalert2/sweetalert2.all.min.js"></script>
        <style>
            :root {
                --bg-primary:#121824; --bg-secondary:#1A2332; --bg-card:#1E2A3A;
                --text-primary:#F5F0E8; --text-secondary:#A0AEC0;
                --color-acento:#00E676; --color-acento-hover:#00C853;
                --color-coral:#FF6B6B; --color-info:#4A90E2; --border-color:#2D3748;
            }
            body { background:var(--bg-primary); color:var(--text-primary); font-family:'Segoe UI',sans-serif; padding:20px; }
            .card { background:var(--bg-card) !important; border:1px solid var(--border-color) !important; border-radius:12px !important; }
            .card-header { background:var(--bg-secondary) !important; border-bottom:1px solid var(--border-color) !important; color:var(--text-primary); font-weight:600; border-radius:12px 12px 0 0 !important; }
            .card-body { color:var(--text-primary); }
            .table { color:var(--text-primary) !important; }
            .table td, .table th { border-color:var(--border-color) !important; vertical-align:middle; }
            .table thead th { background:var(--bg-secondary); color:var(--text-secondary); font-size:.8rem; text-transform:uppercase; border:none; }
            .table tbody tr:hover { background:rgba(255,255,255,0.03); }
            .badge-objetivo { padding:4px 10px; border-radius:20px; font-size:.8rem; font-weight:600; }
            .badge-GANAR_MUSCULO { background:#F39C12; color:#000; }
            .badge-BAJAR_PESO { background:#3498DB; color:#fff; }
            .badge-MANTENIMIENTO { background:#2ECC71; color:#000; }
            .badge-nivel { padding:4px 10px; border-radius:20px; font-size:.8rem; }
            .badge-PRINCIPIANTE { background:#95A5A6; color:#000; }
            .badge-INTERMEDIO { background:#2980B9; color:#fff; }
            .badge-AVANZADO { background:#C0392B; color:#fff; }
            .btn-acento { background:var(--color-acento); border:none; color:#000; font-weight:600; border-radius:8px; padding:6px 14px; }
            .btn-acento:hover { background:var(--color-acento-hover); }
            .btn-warning-custom { background:#F39C12; border:none; color:#000; font-weight:600; border-radius:8px; padding:6px 14px; }
            .btn-danger-custom { background:var(--color-coral); border:none; color:#000; border-radius:8px; padding:6px 14px; }
            .modal-content { background:var(--bg-card); color:var(--text-primary); border:1px solid var(--border-color); }
            .modal-header { background:var(--bg-secondary); border-bottom:1px solid var(--border-color); }
            .dia-card { background:var(--bg-secondary); border-radius:8px; padding:15px; margin-bottom:12px; border-left:4px solid var(--color-acento); }
            .dia-titulo { color:var(--color-acento); font-weight:700; margin-bottom:10px; }
            .ejercicio-item { padding:8px 0; border-bottom:1px solid var(--border-color); display:flex; justify-content:space-between; align-items:center; }
            .ejercicio-item:last-child { border-bottom:none; }
            .ejercicio-nombre { font-weight:600; }
            .ejercicio-detalle { color:var(--text-secondary); font-size:.85rem; }
            .close { color:var(--text-primary) !important; }
            .form-control { background:var(--bg-secondary) !important; border:1px solid var(--border-color) !important; color:var(--text-primary) !important; border-radius:8px !important; }
            .form-control:focus { border-color:var(--color-acento) !important; box-shadow:0 0 0 .2rem rgba(0,230,118,.25) !important; }
            .ejercicio-edit-row { background:var(--bg-secondary); border-radius:8px; padding:10px; margin-bottom:8px; display:flex; gap:8px; align-items:center; flex-wrap:wrap; }
            .ejercicio-edit-row input, .ejercicio-edit-row select { width:auto; flex:1; min-width:100px; }
            .btn-remove-ej { background:var(--color-coral); border:none; color:#000; border-radius:6px; padding:4px 10px; }
            label.small-label { color:var(--text-secondary); font-size:.75rem; margin-bottom:2px; display:block; }
        </style>
    </head>
    <body>
        <div class="container-fluid" style="max-width:1400px; margin:0 auto;">

            <div class="d-flex justify-content-between align-items-center mb-4">
                <div>
                    <h1 style="font-weight:700;"><i class="fas fa-dumbbell" style="color:var(--color-acento);"></i> Planes de Entrenamiento</h1>
                    <p style="color:var(--text-secondary);">Planes generados por IA para los alumnos</p>
                </div>
                <div>
                    <a href="<%= request.getContextPath()%>/dashboard.jsp" class="btn btn-secondary"><i class="fas fa-arrow-left"></i> Volver</a>
                </div>
            </div>

            <div class="card mb-4">
                <div class="card-header d-flex align-items-center">
                    <span class="mr-auto"><i class="fas fa-list mr-2"></i>Lista de Planes</span>
                    <span class="badge badge-secondary" id="totalPlanes">Cargando...</span>
                </div>
                <div class="card-body p-0">
                    <div class="table-responsive">
                        <table class="table mb-0" id="tablaPlanes">
                            <thead>
                                <tr>
                                    <th>ID</th><th>Alumno</th>
                                    <th class="text-center">Objetivo</th><th class="text-center">Nivel</th>
                                    <th class="text-center">Fecha</th><th class="text-center">IA</th>
                                    <th class="text-center">Acciones</th>
                                </tr>
                            </thead>
                            <tbody id="bodyPlanes">
                                <tr><td colspan="7" class="text-center py-4"><i class="fas fa-spinner fa-spin mr-2"></i>Cargando planes...</td></tr>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>
        </div>

        <!-- MODAL DETALLE (SOLO LECTURA) -->
        <div class="modal fade" id="modalDetalle" tabindex="-1">
            <div class="modal-dialog modal-xl">
                <div class="modal-content">
                    <div class="modal-header">
                        <h5 class="modal-title"><i class="fas fa-dumbbell mr-2" style="color:var(--color-acento);"></i><span id="modalTitulo">Plan de Entrenamiento</span></h5>
                        <button type="button" class="close" data-dismiss="modal">&times;</button>
                    </div>
                    <div class="modal-body" id="modalCuerpo">
                        <div class="text-center py-4"><i class="fas fa-spinner fa-spin fa-2x" style="color:var(--color-acento);"></i></div>
                    </div>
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
                        <h5 class="modal-title"><i class="fas fa-edit mr-2" style="color:#F39C12;"></i>Editar Plan de Entrenamiento</h5>
                        <button type="button" class="close" data-dismiss="modal">&times;</button>
                    </div>
                    <div class="modal-body">
                        <input type="hidden" id="editIdPlan">
                        <div class="row mb-3">
                            <div class="col-md-6 form-group">
                                <label>Nombre del plan</label>
                                <input type="text" class="form-control" id="editNombre">
                            </div>
                            <div class="col-md-3 form-group">
                                <label>Objetivo</label>
                                <select class="form-control" id="editObjetivo">
                                    <option value="GANAR_MUSCULO">Ganar Músculo</option>
                                    <option value="BAJAR_PESO">Bajar Peso</option>
                                    <option value="MANTENIMIENTO">Mantenimiento</option>
                                </select>
                            </div>
                            <div class="col-md-3 form-group">
                                <label>Nivel</label>
                                <select class="form-control" id="editNivel">
                                    <option value="PRINCIPIANTE">Principiante</option>
                                    <option value="INTERMEDIO">Intermedio</option>
                                    <option value="AVANZADO">Avanzado</option>
                                </select>
                            </div>
                        </div>
                        <hr style="border-color:var(--border-color);">
                        <h6 style="color:var(--color-acento);"><i class="fas fa-list mr-2"></i>Ejercicios</h6>
                        <div id="listaEjerciciosEdit"></div>
                        <button class="btn btn-acento btn-sm mt-2" onclick="agregarFilaEjercicio()"><i class="fas fa-plus"></i> Agregar ejercicio</button>
                    </div>
                    <div class="modal-footer">
                        <button class="btn btn-secondary" data-dismiss="modal">Cancelar</button>
                        <button class="btn btn-acento" onclick="guardarEdicion()"><i class="fas fa-save mr-1"></i>Guardar cambios</button>
                    </div>
                </div>
            </div>
        </div>

        <script>
    var ctx = '<%= request.getContextPath()%>';
    var detallesEliminados = [];
    var contadorFilas = 0;

    $(document).ready(function () { cargarPlanes(); });

    function cargarPlanes() {
        $.ajax({
            url: ctx + '/PlanEntrenamientoServlet?action=listar',
            dataType: 'json',
            success: function (data) {
                $('#totalPlanes').text(data.length + ' planes');
                if (data.length === 0) {
                    $('#bodyPlanes').html('<tr><td colspan="7" class="text-center py-4 text-muted">No hay planes registrados</td></tr>');
                    return;
                }
                var rows = '';
                for (var i = 0; i < data.length; i++) {
                    var p = data[i];
                    var objClass = 'badge-' + (p.objetivo || 'MANTENIMIENTO');
                    var objLabel = p.objetivo === 'GANAR_MUSCULO' ? 'Ganar Músculo' : p.objetivo === 'BAJAR_PESO' ? 'Bajar Peso' : 'Mantenimiento';
                    var nivClass = 'badge-' + (p.nivel || 'PRINCIPIANTE');
                    var nivLabel = p.nivel === 'PRINCIPIANTE' ? 'Principiante' : p.nivel === 'INTERMEDIO' ? 'Intermedio' : 'Avanzado';
                    rows += '<tr>';
                    rows += '<td class="text-center">' + p.idPlanEntrenamiento + '</td>';
                    rows += '<td><strong>' + (p.nombreAlumno || 'Alumno #' + p.idAlumno) + '</strong></td>';
                    rows += '<td class="text-center"><span class="badge-objetivo ' + objClass + '">' + objLabel + '</span></td>';
                    rows += '<td class="text-center"><span class="badge-nivel ' + nivClass + '">' + nivLabel + '</span></td>';
                    rows += '<td class="text-center">' + (p.fechaAsignacion || '-') + '</td>';
                    rows += '<td class="text-center">' + (p.generadoPorIa ? '<i class="fas fa-robot" style="color:var(--color-acento);" title="Generado por IA"></i>' : '-') + '</td>';
                    rows += '<td class="text-center">';
                    rows += '<button class="btn btn-acento btn-sm mr-1" onclick="verDetalle(' + p.idPlanEntrenamiento + ', \'' + (p.nombreAlumno || 'Alumno') + '\')" title="Ver detalle"><i class="fas fa-eye"></i></button>';
                    rows += '<button class="btn btn-warning-custom btn-sm mr-1" onclick="abrirEdicion(' + p.idPlanEntrenamiento + ', \'' + (p.nombre || '').replace(/'/g,"\\'") + '\', \'' + p.objetivo + '\', \'' + p.nivel + '\')" title="Editar"><i class="fas fa-edit"></i></button>';
                    rows += '<button class="btn btn-danger-custom btn-sm" onclick="eliminarPlan(' + p.idPlanEntrenamiento + ')" title="Eliminar"><i class="fas fa-trash"></i></button>';
                    rows += '</td></tr>';
                }
                $('#bodyPlanes').html(rows);
            },
            error: function () { $('#bodyPlanes').html('<tr><td colspan="7" class="text-center py-4 text-danger">Error al cargar planes</td></tr>'); }
        });
    }

    function verDetalle(idPlan, nombreAlumno) {
        $('#modalTitulo').text('Plan de ' + nombreAlumno);
        $('#modalCuerpo').html('<div class="text-center py-4"><i class="fas fa-spinner fa-spin fa-2x" style="color:var(--color-acento);"></i><p class="mt-2">Cargando detalle...</p></div>');
        $('#modalDetalle').modal('show');

        $.ajax({
            url: ctx + '/PlanEntrenamientoServlet?action=detalle&id=' + idPlan,
            dataType: 'json',
            success: function (data) {
                if (!data || data.length === 0) {
                    $('#modalCuerpo').html('<p class="text-center text-muted">No hay ejercicios registrados para este plan.</p>');
                    return;
                }
                var dias = {};
                for (var i = 0; i < data.length; i++) {
                    var d = data[i];
                    if (!dias[d.diaSemana]) dias[d.diaSemana] = [];
                    dias[d.diaSemana].push(d);
                }
                var html = '';
                var diaNames = ['', 'Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes', 'Sábado', 'Domingo'];
                for (var dia in dias) {
                    html += '<div class="dia-card">';
                    html += '<div class="dia-titulo"><i class="fas fa-calendar-day mr-2"></i>' + (diaNames[dia] || 'Día ' + dia) + '</div>';
                    var ejercicios = dias[dia];
                    for (var j = 0; j < ejercicios.length; j++) {
                        var ej = ejercicios[j];
                        html += '<div class="ejercicio-item"><div>';
                        html += '<div class="ejercicio-nombre"><i class="fas fa-check-circle mr-2" style="color:var(--color-acento);"></i>' + (ej.nombreEjercicio || 'Ejercicio #' + ej.idEjercicio) + '</div>';
                        html += '<div class="ejercicio-detalle">' + ej.series + ' series × ' + ej.repeticiones + ' reps — Peso: ' + ej.pesoSugerido + ' kg — Descanso: ' + ej.descansoSegundos + 's</div>';
                        html += '</div></div>';
                    }
                    html += '</div>';
                }
                $('#modalCuerpo').html(html);
            },
            error: function () { $('#modalCuerpo').html('<p class="text-center text-danger">Error al cargar el detalle.</p>'); }
        });
    }

    // EDICIÓN

    function abrirEdicion(idPlan, nombre, objetivo, nivel) {
        $('#editIdPlan').val(idPlan);
        $('#editNombre').val(nombre);
        $('#editObjetivo').val(objetivo);
        $('#editNivel').val(nivel);
        detallesEliminados = [];
        contadorFilas = 0;
        $('#listaEjerciciosEdit').html('<div class="text-center py-3"><i class="fas fa-spinner fa-spin" style="color:var(--color-acento);"></i></div>');
        $('#modalEditar').modal('show');

        $.ajax({
            url: ctx + '/PlanEntrenamientoServlet?action=detalle&id=' + idPlan,
            dataType: 'json',
            success: function (data) {
                var html = '';
                if (data && data.length > 0) {
                    for (var i = 0; i < data.length; i++) {
                        html += filaEjercicioHtml(data[i]);
                    }
                } else {
                    html = '<p class="text-muted text-center">No hay ejercicios. Agregá uno nuevo.</p>';
                }
                $('#listaEjerciciosEdit').html(html);
            },
            error: function () {
                $('#listaEjerciciosEdit').html('<p class="text-danger text-center">Error al cargar ejercicios.</p>');
            }
        });
    }

    function filaEjercicioHtml(ej) {
        var fila = contadorFilas++;
        var idDetalle = ej ? ej.idDetalle : 0;
        var idEjercicio = ej ? ej.idEjercicio : '';
        var nombreEj = ej ? ej.nombreEjercicio : '';
        var dia = ej ? ej.diaSemana : 1;
        var series = ej ? ej.series : 3;
        var reps = ej ? ej.repeticiones : 10;
        var peso = ej ? ej.pesoSugerido : 0;
        var descanso = ej ? ej.descansoSegundos : 60;

        return '<div class="ejercicio-edit-row" data-fila="' + fila + '">'
            + '<input type="hidden" class="det-idDetalle" value="' + idDetalle + '">'
            + '<div><label class="small-label">ID Ejercicio</label><input type="number" class="form-control det-idEjercicio" value="' + idEjercicio + '" title="' + nombreEj + '"></div>'
            + '<div><label class="small-label">Día (1-7)</label><input type="number" min="1" max="7" class="form-control det-dia" value="' + dia + '"></div>'
            + '<div><label class="small-label">Series</label><input type="number" class="form-control det-series" value="' + series + '"></div>'
            + '<div><label class="small-label">Reps</label><input type="number" class="form-control det-reps" value="' + reps + '"></div>'
            + '<div><label class="small-label">Peso (kg)</label><input type="number" step="0.5" class="form-control det-peso" value="' + peso + '"></div>'
            + '<div><label class="small-label">Descanso (s)</label><input type="number" class="form-control det-descanso" value="' + descanso + '"></div>'
            + '<button class="btn-remove-ej" onclick="quitarFilaEjercicio(this, ' + idDetalle + ')"><i class="fas fa-trash"></i></button>'
            + '</div>';
    }

    function agregarFilaEjercicio() {
        if ($('#listaEjerciciosEdit p').length) $('#listaEjerciciosEdit').html('');
        $('#listaEjerciciosEdit').append(filaEjercicioHtml(null));
    }

    function quitarFilaEjercicio(btn, idDetalle) {
        if (idDetalle > 0) detallesEliminados.push(idDetalle);
        $(btn).closest('.ejercicio-edit-row').remove();
    }

    function guardarEdicion() {
        var idPlan = $('#editIdPlan').val();
        var params = new URLSearchParams();
        params.append('action', 'guardar-editado');
        params.append('idPlan', idPlan);
        params.append('nombre', $('#editNombre').val());
        params.append('objetivo', $('#editObjetivo').val());
        params.append('nivel', $('#editNivel').val());

        $('.ejercicio-edit-row').each(function () {
            params.append('idDetalle[]', $(this).find('.det-idDetalle').val());
            params.append('idEjercicio[]', $(this).find('.det-idEjercicio').val());
            params.append('diaSemana[]', $(this).find('.det-dia').val());
            params.append('series[]', $(this).find('.det-series').val());
            params.append('repeticiones[]', $(this).find('.det-reps').val());
            params.append('peso[]', $(this).find('.det-peso').val());
            params.append('descanso[]', $(this).find('.det-descanso').val());
        });

        detallesEliminados.forEach(function (id) { params.append('detallesEliminados[]', id); });

        $.ajax({
            url: ctx + '/PlanEntrenamientoServlet',
            method: 'POST',
            data: params.toString(),
            contentType: 'application/x-www-form-urlencoded',
            dataType: 'json',
            success: function (resp) {
                if (resp.success) {
                    $('#modalEditar').modal('hide');
                    Swal.fire('Guardado', 'Plan actualizado correctamente', 'success');
                    cargarPlanes();
                } else {
                    Swal.fire('Error', resp.mensaje || 'No se pudo guardar', 'error');
                }
            },
            error: function () { Swal.fire('Error', 'Error al guardar los cambios', 'error'); }
        });
    }

    function eliminarPlan(id) {
        Swal.fire({
            title: '¿Eliminar plan?', text: 'Esta acción desactivará el plan de entrenamiento.',
            icon: 'warning', showCancelButton: true, confirmButtonColor: '#FF6B6B',
            cancelButtonColor: '#6c757d', confirmButtonText: 'Sí, eliminar', cancelButtonText: 'Cancelar'
        }).then(function (result) {
            if (result.isConfirmed) {
                $.ajax({
                    url: ctx + '/PlanEntrenamientoServlet?action=eliminar&id=' + id,
                    dataType: 'json',
                    success: function (resp) {
                        if (resp.success) { Swal.fire('Eliminado', 'Plan eliminado correctamente', 'success'); cargarPlanes(); }
                        else { Swal.fire('Error', 'No se pudo eliminar el plan', 'error'); }
                    },
                    error: function () { Swal.fire('Error', 'Error al eliminar', 'error'); }
                });
            }
        });
    }

    function imprimirPlan() {
        var contenido = $('#modalCuerpo').html();
        var titulo = $('#modalTitulo').text();
        var ventana = window.open('', '_blank');
        ventana.document.write('<html><head><title>' + titulo + '</title>');
        ventana.document.write('<style>body{font-family:Arial,sans-serif;padding:20px;} .dia-card{border-left:4px solid #00E676;padding:10px;margin-bottom:15px;background:#f9f9f9;} .dia-titulo{font-weight:bold;font-size:1.1rem;margin-bottom:8px;} .ejercicio-item{padding:6px 0;border-bottom:1px solid #ddd;} .ejercicio-nombre{font-weight:600;} .ejercicio-detalle{color:#666;font-size:.9rem;}</style>');
        ventana.document.write('</head><body>');
        ventana.document.write('<h2>' + titulo + '</h2>');
        ventana.document.write(contenido);
        ventana.document.write('</body></html>');
        ventana.document.close();
        ventana.print();
    }
        </script>
    </body>
</html>
