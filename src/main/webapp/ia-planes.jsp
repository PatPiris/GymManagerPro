<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%
    HttpSession sesion = request.getSession(false);
    if (sesion == null || sesion.getAttribute("username") == null) {
        response.sendRedirect(request.getContextPath() + "/index.jsp");
        return;
    }
    String username = (String) sesion.getAttribute("username");
%>
<!DOCTYPE html>
<html lang="es">
<head>
    <script src="<%= request.getContextPath() %>/dist/js/gym-ui.js"></script>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>GymManagerPro | Planes con IA</title>
    <link rel="icon" type="image/png" href="<%= request.getContextPath() %>/imagenes/favicon.png">
    <link href="<%= request.getContextPath() %>/libs/bootstrap-4.6.0/css/bootstrap.min.css" rel="stylesheet">
    <link rel="stylesheet" href="<%= request.getContextPath() %>/libs/fontawesome/css/all.min.css">
    <link href="<%= request.getContextPath() %>/libs/select2/select2.min.css" rel="stylesheet">
    <script src="<%= request.getContextPath() %>/libs/jquery/jquery-3.6.0.min.js"></script>
    <script src="<%= request.getContextPath() %>/libs/bootstrap-4.6.0/js/bootstrap.bundle.min.js"></script>
    <script src="<%= request.getContextPath() %>/libs/sweetalert2/sweetalert2.all.min.js"></script>
    <script src="<%= request.getContextPath() %>/libs/select2/select2.min.js"></script>
    <style>
        :root {
            --bg-primary: #121824; --bg-secondary: #1A2332; --bg-card: #1E2A3A;
            --text-primary: #F5F0E8; --text-secondary: #A0AEC0;
            --color-acento: #00E676; --color-acento-hover: #00C853;
            --color-acento-light: #69F0AE; --color-coral: #FF6B6B;
            --color-info: #4A90E2; --border-color: #2D3748;
        }
        * { margin:0; padding:0; box-sizing:border-box; }
        body { background:var(--bg-primary); color:var(--text-primary); font-family:'Segoe UI',sans-serif; min-height:100vh; padding:20px; }
        .container-fluid { max-width:1400px; margin:0 auto; }
        .card { background:var(--bg-card) !important; border:1px solid var(--border-color) !important; border-radius:12px !important; box-shadow:0 4px 6px rgba(0,0,0,0.3); }
        .card-header { background:var(--bg-secondary) !important; border-bottom:1px solid var(--border-color) !important; color:var(--text-primary); font-weight:600; padding:15px 20px; border-radius:12px 12px 0 0 !important; }
        .card-body { padding:20px; color:var(--text-primary); }
        .btn { border-radius:8px !important; font-weight:600; transition:all 0.3s ease; padding:10px 20px; }
        .btn-success { background:var(--color-acento) !important; border:1px solid var(--color-acento) !important; color:#000 !important; }
        .btn-success:hover { background:var(--color-acento-hover) !important; transform:translateY(-2px); }
        .btn-info { background:var(--color-info) !important; border:1px solid var(--color-info) !important; color:#fff !important; }
        .btn-danger { background:var(--color-coral) !important; border:1px solid var(--color-coral) !important; color:#000 !important; }
        .btn:disabled { opacity:0.6; transform:none !important; cursor:not-allowed; }
        .form-control { background:var(--bg-secondary) !important; border:1px solid var(--border-color) !important; color:var(--text-primary) !important; border-radius:8px !important; padding:12px; width:100%; }
        .form-control option { background:var(--bg-secondary) !important; }
        .spinner { width:50px; height:50px; border:5px solid var(--border-color); border-top-color:var(--color-acento); border-radius:50%; animation:spin 0.8s linear infinite; margin:0 auto 20px; }
        @keyframes spin { to { transform:rotate(360deg); } }
        .resultado-card { background:var(--bg-secondary); border-radius:8px; padding:15px; margin-bottom:15px; border-left:4px solid var(--color-acento); }
        .titulo-dia { color:var(--color-acento-light); font-weight:600; }
        .resultado-card ul { list-style:none; padding-left:0; margin-top:10px; }
        .resultado-card ul li { padding:6px 0; border-bottom:1px solid var(--border-color); color:var(--text-secondary); }
        .resultado-card ul li:last-child { border-bottom:none; }
        .badge-macro { display:inline-block; padding:4px 12px; border-radius:20px; font-size:.85rem; font-weight:600; margin:3px; }
        .badge-proteinas    { background:#2ECC71; color:#000; }
        .badge-carbohidratos{ background:#F1C40F; color:#000; }
        .badge-grasas       { background:#E74C3C; color:#fff; }
        .badge-calorias     { background:var(--color-info); color:#fff; }
        .mensaje-exito { background:rgba(0,230,118,0.1); border:1px solid var(--color-acento); padding:12px; border-radius:8px; color:var(--color-acento-light); margin-top:15px; }
        .mensaje-error { background:rgba(255,107,107,0.1); border:1px solid var(--color-coral); padding:12px; border-radius:8px; color:var(--color-coral); }
        .semana-dia { background:var(--bg-secondary); border-radius:8px; padding:14px; margin-bottom:10px; }
        .semana-dia.estricto { border-left:4px solid var(--color-acento); }
        .semana-dia.flexible { border-left:4px solid #F39C12; }
        .semana-dia.libre    { border-left:4px solid #9B59B6; }
        .semana-titulo { font-weight:700; display:flex; justify-content:space-between; align-items:center; margin-bottom:8px; }
        .badge-tipo-dia { font-size:.75rem; padding:3px 10px; border-radius:12px; font-weight:600; }
        .badge-estricto { background:var(--color-acento); color:#000; }
        .badge-flexible { background:#F39C12; color:#000; }
        .badge-libre    { background:#9B59B6; color:#fff; }
        .comida-linea { color:var(--text-secondary); font-size:.9rem; padding:4px 0; }
        .comida-linea strong { color:var(--text-primary); }
        .tips-box { background:rgba(74,144,226,0.1); border:1px solid var(--color-info); border-radius:8px; padding:12px; margin-top:10px; }
        select.form-control { text-overflow:ellipsis; overflow:hidden; white-space:nowrap; }
        .select2-container .select2-selection--single { background:var(--bg-secondary) !important; border:1px solid var(--border-color) !important; border-radius:8px !important; height:46px !important; }
        .select2-container .select2-selection--single .select2-selection__rendered { color:var(--text-primary) !important; line-height:44px !important; padding-left:12px !important; }
        .select2-container .select2-selection--single .select2-selection__arrow { height:44px !important; }
        .select2-dropdown { background:var(--bg-secondary) !important; border:1px solid var(--border-color) !important; }
        .select2-results__option { color:var(--text-primary) !important; background:var(--bg-secondary) !important; }
        .select2-results__option--highlighted { background:var(--color-acento) !important; color:#000 !important; }
        .select2-search__field { background:var(--bg-primary) !important; color:var(--text-primary) !important; border:1px solid var(--border-color) !important; }
        #btnGuardar { display:none; }
    </style>
</head>
<body>
<div class="container-fluid">

    <div class="d-flex flex-wrap justify-content-between align-items-center mb-4">
        <div>
            <h1 style="font-weight:700;"><i class="fas fa-robot" style="color:var(--color-acento);"></i> Generador de Planes con IA</h1>
            <p style="color:var(--text-secondary);">Inteligencia Artificial para planes personalizados</p>
        </div>
        <div class="d-flex align-items-center" style="gap:15px;">
            <span><i class="fas fa-user-circle" style="color:var(--color-acento);"></i> <span style="color:var(--color-acento-light);"><%= username %></span></span>
            <a href="<%= request.getContextPath() %>/LogoutServlet" class="btn btn-danger"><i class="fas fa-sign-out-alt"></i> Cerrar Sesión</a>
        </div>
    </div>

    <div class="row">
        <div class="col-lg-6 col-md-6 mb-4">
            <div class="card">
                <div class="card-header"><i class="fas fa-user-graduate" style="color:var(--color-acento);"></i> Seleccionar Alumno</div>
                <div class="card-body">
                    <select id="alumnoSelect" class="form-control mb-3"><option value="">Cargando alumnos...</option></select>
                    <button class="btn btn-success btn-block mb-2" onclick="generarPlanes()" id="btnGenerar"><i class="fas fa-magic"></i> Generar Plan con IA</button>
                    <button class="btn btn-info btn-block" onclick="guardarPlan()" id="btnGuardar"><i class="fas fa-save"></i> Guardar Plan en BD</button>
                </div>
            </div>
        </div>
        <div class="col-lg-6 col-md-6 mb-4">
            <div class="card">
                <div class="card-header" style="background:var(--color-acento) !important; color:#000 !important;"><i class="fas fa-dumbbell"></i> Plan de Entrenamiento</div>
                <div class="card-body" id="planEntrenamiento"><p style="color:var(--text-secondary);"><i class="fas fa-info-circle"></i> Seleccioná un alumno y generá un plan</p></div>
            </div>
        </div>
    </div>

    <div class="row">
        <div class="col-12 mb-4">
            <div class="card">
                <div class="card-header" style="background:var(--color-info) !important; color:#fff !important;"><i class="fas fa-utensils"></i> Plan Nutricional Semanal</div>
                <div class="card-body" id="planNutricional"><p style="color:var(--text-secondary);"><i class="fas fa-info-circle"></i> Seleccioná un alumno y generá un plan</p></div>
            </div>
        </div>
    </div>
</div>

<script>
var ctx = '<%= request.getContextPath() %>';
var planActual = null;

$(document).ready(function() { cargarAlumnos(); });

function cargarAlumnos() {
    $.ajax({
        url: ctx + '/AlumnoServlet?action=listar',
        dataType: 'json',
        success: function (data) {
            var options = '<option value="">Seleccionar alumno...</option>';
            for (var i = 0; i < data.length; i++) {
                options += '<option value="' + data[i].idAlumno + '">' + data[i].nombre + ' ' + data[i].apellido + '</option>';
            }
            $('#alumnoSelect').html(options);
            $('#alumnoSelect').select2({ placeholder: 'Seleccionar alumno...', allowClear: true, width: '100%' });
        },
        error: function () { $('#alumnoSelect').html('<option value="">Error al cargar alumnos</option>'); }
    });
}

function generarPlanes() {
    var id = $('#alumnoSelect').val();
    if (!id) { Swal.fire('Atención', 'Seleccioná un alumno primero', 'warning'); return; }

    planActual = null;
    $('#btnGuardar').hide();
    $('#btnGenerar').prop('disabled', true).html('<i class="fas fa-spinner fa-spin"></i> Generando...');
    mostrarLoader('planEntrenamiento');
    mostrarLoader('planNutricional');

    $.ajax({
        url: ctx + '/AlumnoServlet?action=generar-plan-entrenamiento&id=' + id,
        dataType: 'json',
        timeout: 200000,
        success: function (data) {
            try {
                if (data.error) {
                    mostrarError('planEntrenamiento', data.error);
                    mostrarError('planNutricional', data.error);
                } else {
                    planActual = data;
                    planActual.idAlumno = id;
                    planActual.nombreAlumno = $('#alumnoSelect option:selected').text();
                    renderizarEntrenamiento(data);
                    renderizarNutricion(data);
                    $('#btnGuardar').show();
                }
            } catch (ex) {
                console.log('Error procesando respuesta:', ex);
                mostrarError('planEntrenamiento', 'Error procesando la respuesta: ' + ex.message);
                mostrarError('planNutricional', 'Error procesando la respuesta: ' + ex.message);
            }
            restaurarBoton();
        },
        error: function (xhr) {
            var msg = 'Error al generar el plan';
            try { var j = JSON.parse(xhr.responseText); if (j.error) msg = j.error; } catch(e) {}
            mostrarError('planEntrenamiento', msg);
            mostrarError('planNutricional', msg);
            restaurarBoton();
        }
    });
}

function guardarPlan() {
    if (!planActual) { Swal.fire('Error', 'No hay plan generado para guardar', 'error'); return; }

    $('#btnGuardar').prop('disabled', true).html('<i class="fas fa-spinner fa-spin"></i> Guardando...');

    var idEjercicios = [], diasEj = [], seriesArr = [], repsArr = [], pesosArr = [], descansosArr = [];

    if (planActual.rutina) {
        for (var i = 0; i < planActual.rutina.length; i++) {
            var dia = planActual.rutina[i];
            var numDia = i + 1;
            if (dia.ejercicios) {
                for (var j = 0; j < dia.ejercicios.length; j++) {
                    var ej = dia.ejercicios[j];
                    idEjercicios.push(ej.idEjercicio || 0);
                    diasEj.push(numDia);
                    seriesArr.push(ej.series || 0);
                    repsArr.push(ej.repeticiones || 0);
                    pesosArr.push(ej.pesoEstimado || 0);
                    descansosArr.push(String(ej.descanso || '0').replace('s', ''));
                }
            }
        }
    }

  // Enviar el plan semanal completo como JSON para que el servlet
    // guarde cada comida de cada día con su dia_semana y tipo_dia
    var planSemanalJson = planActual.plan_semanal ? JSON.stringify(planActual.plan_semanal) : '[]';

    $.ajax({
        url: ctx + '/GuardarPlanIAServlet',
        method: 'POST',
        data: {
            idAlumno: planActual.idAlumno,
            nombreAlumno: planActual.nombreAlumno,
            objetivo: planActual.objetivo || '',
            nivel: planActual.nivel || '',
            'idEjercicio[]': idEjercicios,
            'diaEjercicio[]': diasEj,
            'series[]': seriesArr,
            'repeticiones[]': repsArr,
            'peso[]': pesosArr,
            'descanso[]': descansosArr,
            calorias: planActual.calorias_diarias || 0,
            proteinas: planActual.proteinas || 0,
            carbohidratos: planActual.carbohidratos || 0,
            grasas: planActual.grasas || 0,
            planSemanalJson: planSemanalJson
        },
        dataType: 'json',
        success: function (resp) {
            if (resp.success) {
                Swal.fire({
                    icon: 'success', title: '¡Guardado!',
                    html: 'Plan guardado correctamente.<br><small>Entrenamiento ID: ' + resp.idPlanEntrenamiento + '<br>Nutricional ID: ' + resp.idPlanNutricional + '</small>',
                    confirmButtonColor: '#00E676'
                });
            } else {
                Swal.fire('Error', resp.mensaje || 'No se pudo guardar', 'error');
            }
            $('#btnGuardar').prop('disabled', false).html('<i class="fas fa-save"></i> Guardar Plan en BD');
        },
        error: function () {
            Swal.fire('Error', 'Error de conexión al guardar', 'error');
            $('#btnGuardar').prop('disabled', false).html('<i class="fas fa-save"></i> Guardar Plan en BD');
        }
    });
}

function restaurarBoton() {
    $('#btnGenerar').prop('disabled', false).html('<i class="fas fa-magic"></i> Generar Plan con IA');
}

function mostrarLoader(id) {
    $('#' + id).html('<div style="text-align:center; padding:40px 20px;"><div class="spinner"></div><div style="color:var(--text-secondary);"><i class="fas fa-brain" style="color:var(--color-acento);"></i> Generando plan personalizado...</div></div>');
}

function mostrarError(id, msg) {
    $('#' + id).html('<div class="mensaje-error"><i class="fas fa-exclamation-triangle"></i> ' + msg + '</div>');
}

function renderizarEntrenamiento(data) {
    var html = '<div class="resultado-card">'
             + '<h5><i class="fas fa-user" style="color:var(--color-acento);"></i> ' + (data.alumno || '') + '</h5>'
             + '<p><strong>Objetivo:</strong> ' + (data.objetivo || '-') + '</p>'
             + '<p><strong>Nivel:</strong> ' + (data.nivel || '-') + '</p>'
             + '<p><strong>Días/semana:</strong> ' + (data.dias_semana || '-') + '</p>'
             + '</div>';

    if (data.rutina && data.rutina.length > 0) {
        html += '<h6 class="mt-3" style="color:var(--color-acento-light);"><i class="fas fa-calendar-alt"></i> Rutina Semanal</h6>';
        for (var i = 0; i < data.rutina.length; i++) {
            var dia = data.rutina[i];
            html += '<div class="resultado-card"><div class="titulo-dia">' + dia.dia + ' — ' + dia.tipo + '</div><ul>';
            if (dia.ejercicios && dia.ejercicios.length > 0) {
                for (var j = 0; j < dia.ejercicios.length; j++) {
                    var ej = dia.ejercicios[j];
                    html += '<li><i class="fas fa-check-circle" style="color:var(--color-acento);"></i> <strong>' + (ej.nombre || '') + '</strong>: '
                          + ej.series + ' series × ' + ej.repeticiones + ' reps — Peso: ' + ej.pesoEstimado + ' kg'
                          + ' <span style="color:var(--text-secondary); font-size:.9rem;">(descanso ' + ej.descanso + ')</span></li>';
                }
            }
            html += '</ul></div>';
        }
    }
    if (data.mensaje) html += '<div class="mensaje-exito"><i class="fas fa-lightbulb"></i> ' + data.mensaje + '</div>';
    $('#planEntrenamiento').html(html);
}

function renderizarNutricion(data) {
    var html = '<div class="resultado-card">'
             + '<h6><i class="fas fa-chart-pie" style="color:var(--color-info);"></i> Resumen Nutricional</h6>'
             + '<div class="mt-2">'
             + '<span class="badge-macro badge-calorias"><i class="fas fa-fire"></i> ' + (data.calorias_diarias || 0) + ' kcal/día</span>'
             + '<span class="badge-macro badge-proteinas">Proteínas: ' + (data.proteinas || 0) + 'g</span>'
             + '<span class="badge-macro badge-carbohidratos">Carbos: ' + (data.carbohidratos || 0) + 'g</span>'
             + '<span class="badge-macro badge-grasas">Grasas: ' + (data.grasas || 0) + 'g</span>'
             + '</div></div>';

  // Plan semanal — el campo nuevo con manejo defensivo
    if (data.plan_semanal && data.plan_semanal.length > 0) {
        html += '<h6 class="mt-3" style="color:var(--color-acento-light);"><i class="fas fa-calendar-week"></i> Plan Semanal (adaptado a Paraguay)</h6>';

        var badges = { 'estricto': 'badge-estricto', 'flexible': 'badge-flexible', 'libre': 'badge-libre' };
        var etiquetas = { 'estricto': 'Estricto', 'flexible': 'Flexible', 'libre': 'Libre' };

        for (var i = 0; i < data.plan_semanal.length; i++) {
            var d = data.plan_semanal[i];
            var tipoDia = d.tipo_dia || 'estricto';
            var badgeClass = badges[tipoDia] || 'badge-estricto';
            var etiqueta = etiquetas[tipoDia] || tipoDia;

            html += '<div class="semana-dia ' + tipoDia + '">';
            html += '<div class="semana-titulo"><span>' + (d.dia || '') + '</span>'
                  + '<span class="badge-tipo-dia ' + badgeClass + '">' + etiqueta + '</span></div>';
            if (d.desayuno)      html += '<div class="comida-linea"><strong>Desayuno:</strong> ' + d.desayuno + '</div>';
            if (d.media_manana)  html += '<div class="comida-linea"><strong>Media Mañana:</strong> ' + d.media_manana + '</div>';
            if (d.almuerzo)      html += '<div class="comida-linea"><strong>Almuerzo:</strong> ' + d.almuerzo + '</div>';
            if (d.merienda)      html += '<div class="comida-linea"><strong>Merienda:</strong> ' + d.merienda + '</div>';
            if (d.cena)          html += '<div class="comida-linea"><strong>Cena:</strong> ' + d.cena + '</div>';
            html += '</div>';
        }
    } else {
        // Fallback al resumen simple si no viene plan_semanal
        var n = data.nutricion;
        if (n) {
            html += '<h6 class="mt-3" style="color:var(--color-acento-light);"><i class="fas fa-utensils"></i> Plan de Comidas</h6>';
            if (n.desayuno) html += '<div class="resultado-card"><strong>Desayuno:</strong> ' + n.desayuno + '</div>';
            if (n.almuerzo) html += '<div class="resultado-card"><strong>Almuerzo:</strong> ' + n.almuerzo + '</div>';
            if (n.cena)     html += '<div class="resultado-card"><strong>Cena:</strong> ' + n.cena + '</div>';
        }
    }

    if (data.nutricion && data.nutricion.tips) {
        html += '<div class="tips-box mt-2"><i class="fas fa-lightbulb" style="color:var(--color-info);"></i> <strong>Consejos:</strong> ' + data.nutricion.tips + '</div>';
    }
    if (data.mensaje) html += '<div class="mensaje-exito mt-3"><i class="fas fa-lightbulb"></i> ' + data.mensaje + '</div>';

    $('#planNutricional').html(html);
}
</script>
</body>
</html>
