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
    <title>GymManagerPro | Evaluaciones Físicas</title>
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
        .form-control { background:var(--bg-secondary) !important; border:1px solid var(--border-color) !important; color:var(--text-primary) !important; border-radius:8px !important; }
        .form-control:focus { border-color:var(--color-acento) !important; box-shadow:0 0 0 .2rem rgba(0,230,118,.25) !important; }
        .form-control option { background:var(--bg-secondary); }
        .btn-acento { background:var(--color-acento); border:none; color:#000; font-weight:600; border-radius:8px; padding:8px 18px; }
        .btn-acento:hover { background:#00C853; }
        .btn-danger-custom { background:var(--color-coral); border:none; color:#000; border-radius:8px; padding:6px 12px; }
        .modal-content { background:var(--bg-card); color:var(--text-primary); border:1px solid var(--border-color); }
        .modal-header { background:var(--bg-secondary); border-bottom:1px solid var(--border-color); }
        .close { color:var(--text-primary) !important; }
        label { color:var(--text-secondary); font-size:.85rem; font-weight:600; margin-bottom:4px; }
        .imc-normal { color:#2ECC71; font-weight:700; }
        .imc-sobrepeso { color:#F39C12; font-weight:700; }
        .imc-obesidad { color:#E74C3C; font-weight:700; }
        .imc-bajo { color:#3498DB; font-weight:700; }
        .imc-preview { background:var(--bg-secondary); border-radius:8px; padding:12px; margin-top:10px; border:1px solid var(--border-color); }
    </style>
</head>
<body>
<div class="container-fluid" style="max-width:1400px; margin:0 auto;">

    <div class="d-flex justify-content-between align-items-center mb-4">
        <div>
            <h1 style="font-weight:700;"><i class="fas fa-heartbeat" style="color:var(--color-acento);"></i> Evaluaciones Físicas</h1>
            <p style="color:var(--text-secondary);">Registro y seguimiento de medidas corporales</p>
        </div>
        <div>
            <button class="btn btn-acento mr-2" onclick="abrirNueva()"><i class="fas fa-plus mr-1"></i>Nueva Evaluación</button>
            <a href="<%= request.getContextPath() %>/dashboard.jsp" class="btn btn-secondary"><i class="fas fa-arrow-left"></i> Volver</a>
        </div>
    </div>

    <div class="card">
        <div class="card-header d-flex align-items-center">
            <span class="mr-auto"><i class="fas fa-list mr-2"></i>Historial de Evaluaciones</span>
            <span class="badge badge-secondary" id="totalEvals">Cargando...</span>
        </div>
        <div class="card-body p-0">
            <div class="table-responsive">
                <table class="table mb-0">
                    <thead>
                        <tr>
                            <th>Alumno</th>
                            <th class="text-center">Fecha</th>
                            <th class="text-center">Peso (kg)</th>
                            <th class="text-center">Altura (m)</th>
                            <th class="text-center">IMC</th>
                            <th class="text-center">% Grasa</th>
                            <th class="text-center">Masa Muscular</th>
                            <th class="text-center">Evaluador</th>
                            <th class="text-center">Acciones</th>
                        </tr>
                    </thead>
                    <tbody id="bodyEvals">
                        <tr><td colspan="9" class="text-center py-4"><i class="fas fa-spinner fa-spin mr-2"></i>Cargando...</td></tr>
                    </tbody>
                </table>
            </div>
        </div>
    </div>
</div>

<!-- MODAL -->
<div class="modal fade" id="modalEval" tabindex="-1">
    <div class="modal-dialog modal-lg">
        <div class="modal-content">
            <div class="modal-header">
                <h5 class="modal-title" id="modalEvalTitulo">
                    <i class="fas fa-heartbeat mr-2" style="color:var(--color-acento);"></i>Nueva Evaluación
                </h5>
                <button type="button" class="close" data-dismiss="modal">&times;</button>
            </div>
            <div class="modal-body">
                <input type="hidden" id="evalId">
                <div class="row">
                    <div class="col-md-12 form-group">
                        <label>Alumno *</label>
                        <select class="form-control" id="evalAlumno">
                            <option value="">Seleccionar alumno...</option>
                        </select>
                    </div>
                    <div class="col-md-6 form-group">
                        <label>Fecha de Evaluación *</label>
                        <input type="date" class="form-control" id="evalFecha">
                    </div>
                    <div class="col-md-6 form-group">
                        <label>Evaluador</label>
                        <input type="text" class="form-control" id="evalEvaluador" placeholder="Nombre del evaluador">
                    </div>
                    <div class="col-md-4 form-group">
                        <label>Peso (kg) *</label>
                        <input type="number" step="0.01" class="form-control" id="evalPeso" placeholder="70.50" oninput="calcularIMC()">
                    </div>
                    <div class="col-md-4 form-group">
                        <label>Altura (m) *</label>
                        <input type="number" step="0.01" class="form-control" id="evalAltura" placeholder="1.75" oninput="calcularIMC()">
                    </div>
                    <div class="col-md-4 form-group">
                        <label>IMC (calculado automáticamente)</label>
                        <input type="number" step="0.01" class="form-control" id="evalIMC" readonly
                               style="background:var(--bg-primary) !important; cursor:not-allowed;">
                    </div>
                    <div class="col-md-6 form-group">
                        <label>% Grasa Corporal</label>
                        <input type="number" step="0.01" class="form-control" id="evalGrasa" placeholder="20.00">
                    </div>
                    <div class="col-md-6 form-group">
                        <label>Masa Muscular (kg)</label>
                        <input type="number" step="0.01" class="form-control" id="evalMuscular" placeholder="30.00">
                    </div>
                    <div class="col-md-12 form-group">
                        <label>Observaciones</label>
                        <textarea class="form-control" id="evalObservaciones" rows="3" placeholder="Observaciones adicionales..."></textarea>
                    </div>
                </div>
                <div id="imcPreview" style="display:none;" class="imc-preview">
                    <strong>Clasificación IMC: </strong><span id="imcClasificacion"></span>
                </div>
            </div>
            <div class="modal-footer">
                <button class="btn btn-secondary" data-dismiss="modal">Cancelar</button>
                <button class="btn btn-acento" onclick="guardarEvaluacion()">
                    <i class="fas fa-save mr-1"></i>Guardar
                </button>
            </div>
        </div>
    </div>
</div>

<script>
var ctx = '<%= request.getContextPath() %>';

$(document).ready(function() {
    cargarAlumnos();
    cargarEvaluaciones();
    $('#evalFecha').val(new Date().toISOString().split('T')[0]);
});

function cargarAlumnos() {
    $.ajax({
        url: ctx + '/AlumnoServlet?action=listar',
        dataType: 'json',
        success: function(data) {
            var opts = '<option value="">Seleccionar alumno...</option>';
            for (var i = 0; i < data.length; i++) {
                opts += '<option value="' + data[i].idAlumno + '">'
                      + data[i].nombre + ' ' + data[i].apellido + '</option>';
            }
            $('#evalAlumno').html(opts);
        },
        error: function() {
            console.log('Error cargando alumnos');
        }
    });
}

function cargarEvaluaciones() {
    $.ajax({
        url: ctx + '/EvaluacionFisicaServlet?action=listar',
        dataType: 'json',
        success: function(data) {
            $('#totalEvals').text(data.length + ' evaluaciones');
            if (data.length === 0) {
                $('#bodyEvals').html('<tr><td colspan="9" class="text-center py-4 text-muted">No hay evaluaciones registradas</td></tr>');
                return;
            }
            var rows = '';
            for (var i = 0; i < data.length; i++) {
                var e = data[i];
                var imc = parseFloat(e.imc || 0);
                var imcClass = imc < 18.5 ? 'imc-bajo'
                             : imc < 25   ? 'imc-normal'
                             : imc < 30   ? 'imc-sobrepeso'
                             : 'imc-obesidad';
                rows += '<tr>';
                rows += '<td><strong>' + (e.nombreAlumno || 'Alumno #' + e.idAlumno) + '</strong></td>';
                rows += '<td class="text-center">' + (e.fechaEvaluacion || '-') + '</td>';
                rows += '<td class="text-center">' + (e.peso || '-') + '</td>';
                rows += '<td class="text-center">' + (e.altura || '-') + '</td>';
                rows += '<td class="text-center"><span class="' + imcClass + '">' + (imc > 0 ? imc.toFixed(1) : '-') + '</span></td>';
                rows += '<td class="text-center">' + (e.porcentajeGrasa ? e.porcentajeGrasa + '%' : '-') + '</td>';
                rows += '<td class="text-center">' + (e.masaMuscular ? e.masaMuscular + ' kg' : '-') + '</td>';
                rows += '<td class="text-center">' + (e.evaluador || '-') + '</td>';
                rows += '<td class="text-center">';
                rows += '<button class="btn btn-warning btn-sm mr-1" onclick="editarEval(' + e.idEvaluacion + ')" title="Editar"><i class="fas fa-edit"></i></button>';
                rows += '<button class="btn btn-danger-custom btn-sm" onclick="eliminarEval(' + e.idEvaluacion + ')" title="Eliminar"><i class="fas fa-trash"></i></button>';
                rows += '</td></tr>';
            }
            $('#bodyEvals').html(rows);
        },
        error: function() {
            $('#bodyEvals').html('<tr><td colspan="9" class="text-center py-4 text-danger">Error al cargar evaluaciones</td></tr>');
        }
    });
}

function abrirNueva() {
    $('#evalId').val('');
    $('#evalAlumno').val('');
    $('#evalFecha').val(new Date().toISOString().split('T')[0]);
    $('#evalPeso, #evalAltura, #evalIMC, #evalGrasa, #evalMuscular, #evalEvaluador, #evalObservaciones').val('');
    $('#imcPreview').hide();
    $('#modalEvalTitulo').html('<i class="fas fa-heartbeat mr-2" style="color:var(--color-acento);"></i>Nueva Evaluación');
    $('#modalEval').modal('show');
}

function editarEval(id) {
    $.ajax({
        url: ctx + '/EvaluacionFisicaServlet?action=buscar&id=' + id,
        dataType: 'json',
        success: function(e) {
            $('#evalId').val(e.idEvaluacion);
            $('#evalAlumno').val(e.idAlumno);
            $('#evalFecha').val(e.fechaEvaluacion || '');
            $('#evalPeso').val(e.peso || '');
            $('#evalAltura').val(e.altura || '');
            $('#evalIMC').val(e.imc || '');
            $('#evalGrasa').val(e.porcentajeGrasa || '');
            $('#evalMuscular').val(e.masaMuscular || '');
            $('#evalEvaluador').val(e.evaluador || '');
            $('#evalObservaciones').val(e.observaciones || '');
            calcularIMC();
            $('#modalEvalTitulo').html('<i class="fas fa-edit mr-2" style="color:var(--color-acento);"></i>Editar Evaluación');
            $('#modalEval').modal('show');
        },
        error: function() {
            Swal.fire('Error', 'No se pudo cargar la evaluación', 'error');
        }
    });
}

function calcularIMC() {
    var peso   = parseFloat($('#evalPeso').val());
    var altura = parseFloat($('#evalAltura').val());
    if (peso > 0 && altura > 0) {
        var imc = (peso / (altura * altura)).toFixed(2);
        $('#evalIMC').val(imc);
        var clasif = '';
        var color  = '';
        if      (imc < 18.5) { clasif = 'Bajo peso';    color = '#3498DB'; }
        else if (imc < 25)   { clasif = 'Normal';     color = '#2ECC71'; }
        else if (imc < 30)   { clasif = 'Sobrepeso';    color = '#F39C12'; }
        else if (imc < 35)   { clasif = 'Obesidad I';   color = '#E74C3C'; }
        else                 { clasif = 'Obesidad II+'; color = '#C0392B'; }
        $('#imcClasificacion').html('<strong style="color:' + color + ';">' + imc + ' — ' + clasif + '</strong>');
        $('#imcPreview').show();
    } else {
        $('#evalIMC').val('');
        $('#imcPreview').hide();
    }
}

function guardarEvaluacion() {
    var idAlumno = $('#evalAlumno').val();
    var fecha    = $('#evalFecha').val();
    var peso     = $('#evalPeso').val();
    var altura   = $('#evalAltura').val();

    if (!idAlumno) { Swal.fire('Atención', 'Seleccioná un alumno', 'warning'); return; }
    if (!fecha)    { Swal.fire('Atención', 'Ingresá la fecha', 'warning'); return; }
    if (!peso)     { Swal.fire('Atención', 'Ingresá el peso', 'warning'); return; }
    if (!altura)   { Swal.fire('Atención', 'Ingresá la altura', 'warning'); return; }

    var postData = {
        action:          'guardar',
        id:              $('#evalId').val() || '',
        idAlumno:        idAlumno,
        fechaEvaluacion: fecha,
        peso:            peso,
        altura:          altura,
        imc:             $('#evalIMC').val() || '',
        porcentajeGrasa: $('#evalGrasa').val() || '',
        masaMuscular:    $('#evalMuscular').val() || '',
        evaluador:       $('#evalEvaluador').val() || '',
        observaciones:   $('#evalObservaciones').val() || ''
    };

    $.ajax({
        url:      ctx + '/EvaluacionFisicaServlet',
        method:   'POST',
        data:     postData,
        dataType: 'json',
        success: function(resp) {
            console.log('Respuesta servidor:', JSON.stringify(resp));
            if (resp.success) {
                $('#modalEval').modal('hide');
                Swal.fire('Éxito', 'Evaluación guardada correctamente', 'success');
                cargarEvaluaciones();
            } else {
                Swal.fire('Error', resp.mensaje || 'Error al guardar', 'error');
            }
        },
        error: function(xhr) {
            console.log('Error HTTP:', xhr.status, xhr.responseText);
            Swal.fire('Error', 'Error al conectar con el servidor', 'error');
        }
    });
}

function eliminarEval(id) {
    Swal.fire({
        title: '¿Eliminar evaluación?',
        icon: 'warning',
        showCancelButton: true,
        confirmButtonColor: '#FF6B6B',
        cancelButtonColor: '#6c757d',
        confirmButtonText: 'Sí, eliminar',
        cancelButtonText: 'Cancelar'
    }).then(function(result) {
        if (result.isConfirmed) {
            $.ajax({
                url: ctx + '/EvaluacionFisicaServlet?action=eliminar&id=' + id,
                dataType: 'json',
                success: function(resp) {
                    if (resp.success) {
                        Swal.fire('Eliminado', 'Evaluación eliminada', 'success');
                        cargarEvaluaciones();
                    } else {
                        Swal.fire('Error', 'No se pudo eliminar', 'error');
                    }
                },
                error: function() {
                    Swal.fire('Error', 'Error al eliminar', 'error');
                }
            });
        }
    });
}
</script>
</body>
</html>

                  