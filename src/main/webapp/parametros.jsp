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
    <title>GymManagerPro | Parámetros generales</title>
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
            .nav-tabs { border-bottom:1px solid var(--border-color); }
        .nav-tabs .nav-link { color:var(--text-secondary); border:none; border-bottom:3px solid transparent; background:transparent; }
        .nav-tabs .nav-link:hover { color:var(--text-primary); border-color:transparent transparent var(--border-color); }
        .nav-tabs .nav-link.active { color:var(--color-acento); background:transparent; border-bottom:3px solid var(--color-acento); }
        .ayuda { color:var(--text-secondary); font-size:.8rem; }
        .badge-lic { padding:5px 12px; border-radius:20px; font-size:.85rem; font-weight:600; }
        .alert { border-radius:10px; color:var(--text-primary); }
        .alert-success { background:rgba(46,204,113,.15); border:1px solid rgba(46,204,113,.45); }
        .alert-warning { background:rgba(243,156,18,.15); border:1px solid rgba(243,156,18,.45); }
        .alert-danger  { background:rgba(231,76,60,.15);  border:1px solid rgba(231,76,60,.45); }
        .ejemplo { color:var(--text-secondary); font-size:.8rem; white-space:nowrap; }
        .num { font-variant-numeric:tabular-nums; }
    </style>
</head>
<body>
<div class="container-fluid" style="max-width:1400px; margin:0 auto;">

    <div class="d-flex flex-wrap justify-content-between align-items-center mb-4">
        <div>
            <h1 style="font-weight:700;"><i class="fas fa-cogs" style="color:var(--color-acento);"></i> Parámetros generales</h1>
            <p style="color:var(--text-secondary);">Configuración del gimnasio, de la inteligencia artificial y de los pagos</p>
        </div>
        <a href="<%= request.getContextPath() %>/dashboard.jsp" class="btn btn-secondary"><i class="fas fa-arrow-left"></i> Volver</a>
    </div>

    <ul class="nav nav-tabs mb-3" role="tablist">
        <li class="nav-item"><a class="nav-link active" data-toggle="tab" href="#tabGeneral"><i class="fas fa-building mr-1"></i>Gimnasio y sistema</a></li>
        <li class="nav-item"><a class="nav-link" data-toggle="tab" href="#tabReglas"><i class="fas fa-brain mr-1"></i>Reglas de la IA</a></li>
        <li class="nav-item"><a class="nav-link" data-toggle="tab" href="#tabConceptos"><i class="fas fa-receipt mr-1"></i>Conceptos de pago</a></li>
        <li class="nav-item"><a class="nav-link" data-toggle="tab" href="#tabTimbrado"><i class="fas fa-stamp mr-1"></i>Timbrado</a></li>
        <li class="nav-item"><a class="nav-link" data-toggle="tab" href="#tabLicencia"><i class="fas fa-key mr-1"></i>Licencia</a></li>
    </ul>

    <div class="tab-content">

        <!-- GIMNASIO Y SISTEMA -->
        <div class="tab-pane fade show active" id="tabGeneral">
            <div class="card">
                <div class="card-header"><i class="fas fa-building mr-2"></i>Datos y valores del sistema</div>
                <div class="card-body">
                    <form id="formParams" onsubmit="return false;">
                        <div id="camposParams" class="row"><div class="col-12 text-center py-3"><i class="fas fa-spinner fa-spin mr-2"></i>Cargando...</div></div>
                    </form>
                </div>
                <div class="card-footer text-right" style="background:var(--bg-secondary); border-top:1px solid var(--border-color);">
                    <button class="btn btn-acento" onclick="guardarParametros()"><i class="fas fa-save mr-1"></i>Guardar cambios</button>
                </div>
            </div>
        </div>

        <!-- REGLAS DE LA IA -->
        <div class="tab-pane fade" id="tabReglas">
            <div class="card">
                <div class="card-header d-flex align-items-center">
                    <span class="mr-auto"><i class="fas fa-brain mr-2"></i>Reglas nutricionales que usa el generador de planes</span>
                    <button class="btn btn-acento btn-sm" onclick="abrirRegla()"><i class="fas fa-plus mr-1"></i>Nueva regla</button>
                </div>
                <div class="card-body p-0">
                    <div class="p-3 ayuda">
                        Las calorías se calculan como <strong>calorías basales × factor</strong>; las proteínas, carbohidratos y grasas se multiplican por el peso del alumno.
                        La columna «Ejemplo» muestra el resultado para una persona de 70 kg y 1,70 m.
                    </div>
                    <div class="table-responsive">
                        <table class="table mb-0">
                            <thead><tr>
                                <th>Regla</th><th>Objetivo</th><th class="text-right">Factor kcal</th>
                                <th class="text-right">Prot. g/kg</th><th class="text-right">Carb. g/kg</th><th class="text-right">Grasas g/kg</th>
                                <th>Ejemplo (70 kg)</th><th class="text-center">Prioridad</th><th class="text-center">Estado</th><th class="text-center">Acciones</th>
                            </tr></thead>
                            <tbody id="bodyReglas"><tr><td colspan="10" class="text-center py-4"><i class="fas fa-spinner fa-spin mr-2"></i>Cargando...</td></tr></tbody>
                        </table>
                    </div>
                </div>
            </div>
        </div>

        <!-- CONCEPTOS DE PAGO -->
        <div class="tab-pane fade" id="tabConceptos">
            <div class="card">
                <div class="card-header d-flex align-items-center">
                    <span class="mr-auto"><i class="fas fa-receipt mr-2"></i>Conceptos que aparecen al registrar un pago</span>
                    <button class="btn btn-acento btn-sm" onclick="abrirConcepto()"><i class="fas fa-plus mr-1"></i>Nuevo concepto</button>
                </div>
                <div class="card-body p-0">
                    <div class="p-3 ayuda">
                        En la plantilla podés usar <code>{MES}</code> y <code>{AÑO}</code>: se reemplazan por el mes y el año actuales al registrar el pago.
                        Los conceptos no se eliminan para no afectar a los pagos ya registrados; se pueden desactivar.
                    </div>
                    <div class="table-responsive">
                        <table class="table mb-0">
                            <thead><tr>
                                <th>Orden</th><th>Código</th><th>Nombre</th><th>Plantilla del detalle</th>
                                <th class="text-center">Estado</th><th class="text-center">Acciones</th>
                            </tr></thead>
                            <tbody id="bodyConceptos"><tr><td colspan="6" class="text-center py-4"><i class="fas fa-spinner fa-spin mr-2"></i>Cargando...</td></tr></tbody>
                        </table>
                    </div>
                </div>
            </div>
        </div>

        <!-- TIMBRADO -->
        <div class="tab-pane fade" id="tabTimbrado">
            <div class="card">
                <div class="card-header"><i class="fas fa-stamp mr-2"></i>Timbrado de facturación</div>
                <div class="card-body">
                    <p>El timbrado vigente se administra desde el módulo de <strong>Pagos</strong> (botón «Timbrado»), donde se ve el número actual, su vencimiento y se carga uno nuevo.</p>
                    <a href="<%= request.getContextPath() %>/pagos.jsp" class="btn btn-acento"><i class="fas fa-external-link-alt mr-1"></i>Ir a Pagos</a>
                </div>
            </div>
        </div>

        <!-- LICENCIA -->
        <div class="tab-pane fade" id="tabLicencia">
            <div class="row">
                <div class="col-lg-6 mb-3">
                    <div class="card h-100">
                        <div class="card-header"><i class="fas fa-id-card mr-2"></i>Estado de la licencia</div>
                        <div class="card-body" id="licEstado"><div class="text-center py-3"><i class="fas fa-spinner fa-spin mr-2"></i>Cargando...</div></div>
                    </div>
                </div>
                <div class="col-lg-6 mb-3">
                    <div class="card h-100">
                        <div class="card-header"><i class="fas fa-key mr-2"></i>Activar una licencia</div>
                        <div class="card-body">
                            <div class="form-group"><label>Titular de la licencia *</label>
                                <input type="text" id="licTitular" class="form-control" maxlength="120" placeholder="Ej: Gimnasio Fitness Center"></div>
                            <div class="form-group"><label>Clave de licencia *</label>
                                <input type="text" id="licClave" class="form-control" maxlength="40" placeholder="GMP-XXXX-AAAAMMDD-XXXXXXXXXXXX" style="text-transform:uppercase;">
                                <div class="ayuda">Las claves <strong>DEMO</strong> habilitan la versión de demostración (con límites y fecha de vencimiento). Las claves <strong>COMPLETA</strong> quitan los límites.</div></div>
                        </div>
                        <div class="card-footer text-right" style="background:var(--bg-secondary); border-top:1px solid var(--border-color);">
                            <button class="btn btn-gris mr-2" onclick="quitarLicencia()"><i class="fas fa-times mr-1"></i>Quitar licencia</button>
                            <button class="btn btn-acento" onclick="activarLicencia()"><i class="fas fa-check mr-1"></i>Activar</button>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>
</div>

<!-- MODAL REGLA -->
<div class="modal fade" id="modalRegla" tabindex="-1">
    <div class="modal-dialog modal-lg"><div class="modal-content">
        <div class="modal-header">
            <h5 class="modal-title" id="modalReglaTitulo">Nueva regla</h5>
            <button type="button" class="close" data-dismiss="modal">&times;</button>
        </div>
        <div class="modal-body">
            <input type="hidden" id="rgId">
            <div class="row">
                <div class="col-md-8 form-group"><label>Nombre *</label><input type="text" id="rgNombre" class="form-control" maxlength="100" placeholder="Ej: Regla Bajar Peso"></div>
                <div class="col-md-4 form-group"><label>Objetivo *</label><select id="rgObjetivo" class="form-control"></select></div>
                <div class="col-md-12 form-group"><label>Descripción</label><input type="text" id="rgDescripcion" class="form-control" placeholder="Ej: Déficit calórico para pérdida de peso"></div>
                <div class="col-md-3 form-group"><label>Factor de calorías *</label><input type="number" id="rgFactor" class="form-control" min="0.5" max="2.5" step="0.01"><div class="ayuda">1,00 = mantener</div></div>
                <div class="col-md-3 form-group"><label>Proteínas (g/kg) *</label><input type="number" id="rgProt" class="form-control" min="0" max="10" step="0.01"></div>
                <div class="col-md-3 form-group"><label>Carbohidratos (g/kg) *</label><input type="number" id="rgCarb" class="form-control" min="0" max="10" step="0.01"></div>
                <div class="col-md-3 form-group"><label>Grasas (g/kg) *</label><input type="number" id="rgGras" class="form-control" min="0" max="10" step="0.01"></div>
                <div class="col-md-4 form-group"><label>Prioridad</label><input type="number" id="rgPrioridad" class="form-control" min="1" max="99" value="1"><div class="ayuda">1 = se usa primero</div></div>
                <div class="col-md-4 form-group"><label>Estado</label>
                    <select id="rgActiva" class="form-control"><option value="true">Activa</option><option value="false">Inactiva</option></select></div>
                <div class="col-md-4 form-group"><label>Ejemplo (70 kg, 1,70 m)</label><div id="rgEjemplo" class="form-control" style="height:auto; color:var(--text-secondary);">-</div></div>
            </div>
        </div>
        <div class="modal-footer">
            <button class="btn btn-secondary" data-dismiss="modal">Cancelar</button>
            <button class="btn btn-acento" onclick="guardarRegla()"><i class="fas fa-save mr-1"></i>Guardar</button>
        </div>
    </div></div>
</div>

<!-- MODAL CONCEPTO -->
<div class="modal fade" id="modalConcepto" tabindex="-1">
    <div class="modal-dialog"><div class="modal-content">
        <div class="modal-header">
            <h5 class="modal-title" id="modalConceptoTitulo">Nuevo concepto</h5>
            <button type="button" class="close" data-dismiss="modal">&times;</button>
        </div>
        <div class="modal-body">
            <input type="hidden" id="cnId">
            <div class="form-group"><label>Código *</label><input type="text" id="cnCodigo" class="form-control" maxlength="30" placeholder="Ej: CUOTA_SEMANAL" style="text-transform:uppercase;"><div class="ayuda" id="cnCodigoAyuda">Letras, números y guion bajo. No se puede cambiar después.</div></div>
            <div class="form-group"><label>Nombre *</label><input type="text" id="cnNombre" class="form-control" maxlength="60" placeholder="Ej: Cuota semanal"></div>
            <div class="form-group"><label>Plantilla del detalle</label><input type="text" id="cnPlantilla" class="form-control" maxlength="150" placeholder="Ej: Cuota semanal - {MES} {AÑO}"></div>
            <div class="row">
                <div class="col-6 form-group"><label>Orden</label><input type="number" id="cnOrden" class="form-control" min="0" max="999" value="0"></div>
                <div class="col-6 form-group"><label>Estado</label><select id="cnActivo" class="form-control"><option value="true">Activo</option><option value="false">Inactivo</option></select></div>
            </div>
        </div>
        <div class="modal-footer">
            <button class="btn btn-secondary" data-dismiss="modal">Cancelar</button>
            <button class="btn btn-acento" onclick="guardarConcepto()"><i class="fas fa-save mr-1"></i>Guardar</button>
        </div>
    </div></div>
</div>

<script>
var ctx = '<%= request.getContextPath() %>';
var reglas = [], conceptos = [], params = [];
var ETIQ_OBJ = { 'GANAR_MUSCULO':'Ganar Músculo', 'BAJAR_PESO':'Bajar Peso', 'MANTENIMIENTO':'Mantenimiento' };

$(document).ready(function() {
    cargarParametros(); cargarObjetivos(); cargarReglas(); cargarConceptos(); cargarLicencia();
    $('#rgFactor, #rgProt, #rgCarb, #rgGras').on('input', ejemploModal);
});

function esc(t) { return $('<div>').text(t == null ? '' : t).html(); }
function post(data, ok) {
    $.ajax({ url: ctx + '/ParametroServlet', method: 'POST', dataType: 'json', data: data,
        success: function(r) { ok(r); },
        error: function() { Swal.fire('Error', 'Error al conectar con el servidor', 'error'); } });
}
function exito(r, modalSel, recargar) {
    if (r.success) {
        if (modalSel) $(modalSel).modal('hide');
        Swal.fire({ icon: 'success', title: r.mensaje, timer: 1500, showConfirmButton: false });
        recargar();
    } else {
        Swal.fire('Atención', r.mensaje || 'No se pudo completar la acción', 'warning');
    }
}

/* LICENCIA */
function cargarLicencia() {
    $.getJSON(ctx + '/LicenciaServlet?action=estado', function(l) {
        var etiqueta, clase;
        if (l.vencida)                 { etiqueta = 'Vencida';        clase = 'badge-danger'; }
        else if (l.tipo === 'COMPLETA'){ etiqueta = 'Completa';      clase = 'badge-success'; }
        else if (l.tipo === 'DEMO')    { etiqueta = 'Demostración';   clase = 'badge-warning'; }
        else                           { etiqueta = 'Sin licencia (límites de demostración)'; clase = 'badge-secondary'; }
        var venc = !l.tieneLicencia ? '-' : (l.sinVencimiento ? 'Sin vencimiento' : l.vencimiento + (l.diasRestantes != null && !l.vencida ? ' (quedan ' + l.diasRestantes + ' días)' : ''));
        var lim = function(uso, max) { return max < 0 ? uso + ' (sin límite)' : uso + ' de ' + max; };
        var h = '<table class="table table-sm mb-3"><tbody>'
              + '<tr><th style="width:42%">Tipo</th><td><span class="badge ' + clase + ' badge-lic">' + etiqueta + '</span></td></tr>'
              + '<tr><th>Titular</th><td>' + esc(l.titular || '-') + '</td></tr>'
              + '<tr><th>Vencimiento</th><td>' + esc(venc) + '</td></tr>'
              + '<tr><th>Alumnos activos</th><td>' + lim(l.alumnosActivos, l.limiteAlumnos) + '</td></tr>'
              + '<tr><th>Usuarios del personal</th><td>' + lim(l.usuarios, l.limiteUsuarios) + '</td></tr>'
              + '</tbody></table>';
        if (l.vencida) h += '<div class="alert alert-danger mb-0">La licencia está vencida: el sistema quedó en <strong>modo consulta</strong>. Activá una clave vigente para volver a modificar datos.</div>';
        else if (l.tipo !== 'COMPLETA') h += '<div class="alert alert-warning mb-0">Versión de demostración: hasta ' + l.limiteAlumnos + ' alumnos activos y ' + l.limiteUsuarios + ' usuarios. Con una licencia completa se quitan los límites.</div>';
        else h += '<div class="alert alert-success mb-0">Licencia completa activa. No hay límites de uso.</div>';
        $('#licEstado').html(h);
    }).fail(function() { $('#licEstado').html('<div class="text-danger">No se pudo consultar el estado de la licencia.</div>'); });
}
function activarLicencia() {
    $.ajax({ url: ctx + '/LicenciaServlet', method: 'POST', dataType: 'json',
        data: { action: 'activar', clave: $('#licClave').val(), titular: $('#licTitular').val() },
        success: function(r) { exito(r, null, function() { $('#licClave').val(''); cargarLicencia(); if (window.GymUI) GymUI.actualizarLicencia(); }); },
        error: function(x) { var m = 'No se pudo activar la licencia'; try { m = JSON.parse(x.responseText).mensaje || m; } catch (e) {} Swal.fire('Atención', m, 'warning'); } });
}
function quitarLicencia() {
    Swal.fire({ title: '¿Quitar la licencia?', text: 'El sistema volverá a los límites de la versión de demostración.', icon: 'question',
        showCancelButton: true, confirmButtonText: 'Sí, quitar', cancelButtonText: 'Cancelar' }).then(function(res) {
        if (!res.isConfirmed) return;
        $.ajax({ url: ctx + '/LicenciaServlet', method: 'POST', dataType: 'json', data: { action: 'quitar' },
            success: function(r) { exito(r, null, function() { cargarLicencia(); if (window.GymUI) GymUI.actualizarLicencia(); }); },
            error: function() { Swal.fire('Error', 'No se pudo quitar la licencia', 'error'); } });
    });
}

/* PARAMETROS GENERALES */
function cargarParametros() {
    $.getJSON(ctx + '/ParametroServlet?action=params', function(data) {
        params = data || [];
        if (!params.length) {
            $('#camposParams').html('<div class="col-12 text-center text-muted py-3">No hay parámetros cargados. Ejecutá el script <code>parametros_generales.sql</code>.</div>');
            return;
        }
        var h = '', grupo = null;
        params.forEach(function(p) {
            if (p.grupo !== grupo) {
                grupo = p.grupo;
                h += '<div class="col-12"><h6 style="color:var(--color-acento); margin:8px 0 12px;">' + (grupo === 'GIMNASIO' ? 'Datos del gimnasio' : 'Valores del sistema') + '</h6></div>';
            }
            var attrs = 'class="form-control" id="p_' + esc(p.clave) + '" data-clave="' + esc(p.clave) + '" value="' + esc(p.valor) + '"';
            var tipo = 'text', extra = '';
            if (p.tipo === 'ENTERO') { tipo = 'number'; extra = ' step="1"' + (p.minimo != null ? ' min="' + p.minimo + '"' : '') + (p.maximo != null ? ' max="' + p.maximo + '"' : ''); }
            else if (p.tipo === 'EMAIL') tipo = 'email';
            else extra = ' maxlength="255"';
            var rango = (p.tipo === 'ENTERO' && p.minimo != null && p.maximo != null) ? '<div class="ayuda">Entre ' + p.minimo + ' y ' + p.maximo + '</div>' : '';
            h += '<div class="col-md-6 form-group"><label>' + esc(p.descripcion) + (p.obligatorio ? ' *' : '') + '</label>'
               + '<input type="' + tipo + '" ' + attrs + extra + '>' + rango + '</div>';
        });
        $('#camposParams').html(h);
    }).fail(function() { $('#camposParams').html('<div class="col-12 text-danger text-center py-3">Error al cargar los parámetros</div>'); });
}

function guardarParametros() {
    var data = { action: 'params-guardar' };
    $('#camposParams input[data-clave]').each(function() { data['p_' + $(this).data('clave')] = $(this).val(); });
    post(data, function(r) { exito(r, null, cargarParametros); });
}

/* REGLAS IA */
function cargarObjetivos() {
    $.getJSON(ctx + '/ParametroServlet?action=opciones-reglas', function(o) {
        var h = '<option value="">Elegí...</option>';
        (o || []).forEach(function(v) { h += '<option value="' + esc(v) + '">' + esc(ETIQ_OBJ[v] || v) + '</option>'; });
        $('#rgObjetivo').html(h);
    });
}

// Misma formula que el generador: TMB (Mifflin-St Jeor, 25 años, hombre) x factor
function ejemplo(factor, prot, carb, gras) {
    var f = parseFloat(factor), p = parseFloat(prot), c = parseFloat(carb), g = parseFloat(gras);
    if (isNaN(f) || isNaN(p) || isNaN(c) || isNaN(g)) return null;
    var tmb = 10 * 70 + 6.25 * 170 - 5 * 25 + 5;
    return Math.round(tmb * f) + ' kcal · P ' + Math.round(p * 70) + ' g · C ' + Math.round(c * 70) + ' g · G ' + Math.round(g * 70) + ' g';
}
function ejemploModal() { $('#rgEjemplo').text(ejemplo($('#rgFactor').val(), $('#rgProt').val(), $('#rgCarb').val(), $('#rgGras').val()) || '-'); }

function cargarReglas() {
    $.getJSON(ctx + '/ParametroServlet?action=reglas', function(data) {
        reglas = data || [];
        var h = '';
        reglas.forEach(function(r) {
            h += '<tr class="' + (r.diasActiva ? '' : 'inactivo') + '">'
              + '<td><strong>' + esc(r.nombreRegla) + '</strong>' + (r.descripcion ? '<div class="ayuda">' + esc(r.descripcion) + '</div>' : '') + '</td>'
              + '<td><span class="badge-nivel">' + esc(ETIQ_OBJ[r.objetivo] || r.objetivo) + '</span></td>'
              + '<td class="text-right num">' + r.factorCalorias + '</td>'
              + '<td class="text-right num">' + r.proteinasPorKg + '</td>'
              + '<td class="text-right num">' + r.carbosPorKg + '</td>'
              + '<td class="text-right num">' + r.grasasPorKg + '</td>'
              + '<td class="ejemplo">' + esc(ejemplo(r.factorCalorias, r.proteinasPorKg, r.carbosPorKg, r.grasasPorKg) || '-') + '</td>'
              + '<td class="text-center">' + r.prioridad + '</td>'
              + '<td class="text-center"><span class="badge-estado ' + (r.diasActiva ? 'badge-on' : 'badge-off') + '">' + (r.diasActiva ? 'Activa' : 'Inactiva') + '</span></td>'
              + '<td class="text-center" style="white-space:nowrap;">'
              + '<button class="btn btn-warning-custom btn-sm mr-1" onclick="abrirRegla(' + r.idRegla + ')" title="Editar"><i class="fas fa-edit"></i></button>'
              + '<button class="btn btn-gris btn-sm mr-1" onclick="estadoRegla(' + r.idRegla + ',' + (!r.diasActiva) + ')" title="' + (r.diasActiva ? 'Desactivar' : 'Activar') + '"><i class="fas fa-' + (r.diasActiva ? 'eye-slash' : 'eye') + '"></i></button>'
              + '<button class="btn btn-danger-custom btn-sm" onclick="eliminarRegla(' + r.idRegla + ')" title="Eliminar"><i class="fas fa-trash"></i></button>'
              + '</td></tr>';
        });
        $('#bodyReglas').html(h || '<tr><td colspan="10" class="text-center py-4 text-muted">No hay reglas cargadas</td></tr>');
    }).fail(function() { $('#bodyReglas').html('<tr><td colspan="10" class="text-center py-4 text-danger">Error al cargar las reglas</td></tr>'); });
}

function abrirRegla(id) {
    var r = id ? reglas.filter(function(x) { return x.idRegla === id; })[0] : null;
    $('#rgId').val(r ? r.idRegla : '');
    $('#rgNombre').val(r ? r.nombreRegla : '');
    $('#rgObjetivo').val(r ? r.objetivo : '');
    $('#rgDescripcion').val(r ? (r.descripcion || '') : '');
    $('#rgFactor').val(r ? r.factorCalorias : '');
    $('#rgProt').val(r ? r.proteinasPorKg : '');
    $('#rgCarb').val(r ? r.carbosPorKg : '');
    $('#rgGras').val(r ? r.grasasPorKg : '');
    $('#rgPrioridad').val(r ? r.prioridad : 1);
    $('#rgActiva').val(r ? (r.diasActiva ? 'true' : 'false') : 'true');
    $('#modalReglaTitulo').html(r ? '<i class="fas fa-edit mr-2" style="color:#F39C12;"></i>Editar regla' : '<i class="fas fa-plus mr-2" style="color:var(--color-acento);"></i>Nueva regla');
    ejemploModal();
    $('#modalRegla').modal('show');
}

function guardarRegla() {
    if (!$.trim($('#rgNombre').val())) { Swal.fire('Atención', 'Ingresá el nombre de la regla', 'warning'); return; }
    if (!$('#rgObjetivo').val())       { Swal.fire('Atención', 'Elegí el objetivo', 'warning'); return; }
    var nums = [['#rgFactor','el factor de calorías'],['#rgProt','las proteínas por kg'],['#rgCarb','los carbohidratos por kg'],['#rgGras','las grasas por kg']];
    for (var i = 0; i < nums.length; i++) {
        if (isNaN(parseFloat($(nums[i][0]).val()))) { Swal.fire('Atención', 'Ingresá ' + nums[i][1], 'warning'); return; }
    }
    post({ action: 'regla-guardar', id: $('#rgId').val(), nombre: $('#rgNombre').val(), objetivo: $('#rgObjetivo').val(),
           descripcion: $('#rgDescripcion').val(), factorCalorias: $('#rgFactor').val(), proteinasPorKg: $('#rgProt').val(),
           carbosPorKg: $('#rgCarb').val(), grasasPorKg: $('#rgGras').val(), prioridad: $('#rgPrioridad').val(), activa: $('#rgActiva').val() },
         function(r) { exito(r, '#modalRegla', cargarReglas); });
}

function estadoRegla(id, activa) { post({ action: 'regla-estado', id: id, activa: activa }, function(r) { if (r.success) cargarReglas(); else Swal.fire('Atención', r.mensaje, 'warning'); }); }

function eliminarRegla(id) {
    Swal.fire({ title: '¿Eliminar regla?', text: 'La IA dejará de usarla para generar planes.', icon: 'warning', showCancelButton: true,
        confirmButtonColor: '#FF6B6B', cancelButtonColor: '#6c757d', confirmButtonText: 'Sí, eliminar', cancelButtonText: 'Cancelar'
    }).then(function(res) { if (res.isConfirmed) post({ action: 'regla-eliminar', id: id }, function(r) { exito(r, null, cargarReglas); }); });
}

/* CONCEPTOS DE PAGO */
function cargarConceptos() {
    $.getJSON(ctx + '/ParametroServlet?action=conceptos', function(data) {
        conceptos = data || [];
        var h = '';
        conceptos.forEach(function(c) {
            h += '<tr class="' + (c.activo ? '' : 'inactivo') + '">'
              + '<td>' + c.orden + '</td><td><code>' + esc(c.codigo) + '</code></td><td><strong>' + esc(c.nombre) + '</strong></td>'
              + '<td class="ayuda">' + esc(c.plantillaTexto || '-') + '</td>'
              + '<td class="text-center"><span class="badge-estado ' + (c.activo ? 'badge-on' : 'badge-off') + '">' + (c.activo ? 'Activo' : 'Inactivo') + '</span></td>'
              + '<td class="text-center" style="white-space:nowrap;">'
              + '<button class="btn btn-warning-custom btn-sm mr-1" onclick="abrirConcepto(' + c.idConcepto + ')" title="Editar"><i class="fas fa-edit"></i></button>'
              + '<button class="btn btn-gris btn-sm" onclick="estadoConcepto(' + c.idConcepto + ',' + (!c.activo) + ')" title="' + (c.activo ? 'Desactivar' : 'Activar') + '"><i class="fas fa-' + (c.activo ? 'eye-slash' : 'eye') + '"></i></button>'
              + '</td></tr>';
        });
        $('#bodyConceptos').html(h || '<tr><td colspan="6" class="text-center py-4 text-muted">No hay conceptos cargados</td></tr>');
    }).fail(function() { $('#bodyConceptos').html('<tr><td colspan="6" class="text-center py-4 text-danger">Error al cargar los conceptos</td></tr>'); });
}

function abrirConcepto(id) {
    var c = id ? conceptos.filter(function(x) { return x.idConcepto === id; })[0] : null;
    $('#cnId').val(c ? c.idConcepto : '');
    $('#cnCodigo').val(c ? c.codigo : '').prop('readonly', !!c);
    $('#cnNombre').val(c ? c.nombre : '');
    $('#cnPlantilla').val(c ? (c.plantillaTexto || '') : '');
    $('#cnOrden').val(c ? c.orden : (conceptos.length + 1));
    $('#cnActivo').val(c ? (c.activo ? 'true' : 'false') : 'true');
    $('#cnCodigoAyuda').toggle(!c);
    $('#modalConceptoTitulo').html(c ? '<i class="fas fa-edit mr-2" style="color:#F39C12;"></i>Editar concepto' : '<i class="fas fa-plus mr-2" style="color:var(--color-acento);"></i>Nuevo concepto');
    $('#modalConcepto').modal('show');
}

function guardarConcepto() {
    if (!$.trim($('#cnNombre').val())) { Swal.fire('Atención', 'Ingresá el nombre del concepto', 'warning'); return; }
    if (!$('#cnId').val() && !/^[A-Za-z0-9_]{2,30}$/.test($.trim($('#cnCodigo').val()))) {
        Swal.fire('Atención', 'El código debe tener entre 2 y 30 caracteres: letras, números o guion bajo', 'warning'); return;
    }
    post({ action: 'concepto-guardar', id: $('#cnId').val(), codigo: $('#cnCodigo').val(), nombre: $('#cnNombre').val(),
           plantillaTexto: $('#cnPlantilla').val(), orden: $('#cnOrden').val(), activo: $('#cnActivo').val() },
         function(r) { exito(r, '#modalConcepto', cargarConceptos); });
}

function estadoConcepto(id, activo) { post({ action: 'concepto-estado', id: id, activo: activo }, function(r) { if (r.success) cargarConceptos(); else Swal.fire('Atención', r.mensaje, 'warning'); }); }
</script>
</body>
</html>
