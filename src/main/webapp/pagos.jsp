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
    <title>GymManagerPro | Pagos</title>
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
            --color-acento:#00E676; --color-coral:#FF6B6B; --color-info:#4A90E2;
            --border-color:#2D3748;
        }
        body { background:var(--bg-primary); color:var(--text-primary); font-family:'Segoe UI',sans-serif; padding:20px; }
        .card { background:var(--bg-card) !important; border:1px solid var(--border-color) !important; border-radius:12px !important; }
        .card-header { background:var(--bg-secondary) !important; border-bottom:1px solid var(--border-color) !important; color:var(--text-primary); font-weight:600; border-radius:12px 12px 0 0 !important; }
        .table { color:var(--text-primary) !important; }
        .table td, .table th { border-color:var(--border-color) !important; vertical-align:middle; }
        .table thead th { background:var(--bg-secondary); color:var(--text-secondary); font-size:.8rem; text-transform:uppercase; border:none; }
        .btn-acento { background:var(--color-acento); border:none; color:#000; font-weight:600; border-radius:8px; padding:6px 14px; }
        .btn-danger-custom { background:var(--color-coral); border:none; color:#000; border-radius:8px; padding:6px 14px; }
        .btn-factura { background:#F39C12; border:none; color:#000; border-radius:8px; padding:6px 14px; }
        .modal-content { background:var(--bg-card); color:var(--text-primary); border:1px solid var(--border-color); }
        .modal-header { background:var(--bg-secondary); border-bottom:1px solid var(--border-color); }
        .close { color:var(--text-primary) !important; }
        .form-control { background:var(--bg-secondary) !important; border:1px solid var(--border-color) !important; color:var(--text-primary) !important; border-radius:8px !important; }
        .badge-estado { padding:4px 10px; border-radius:20px; font-size:.8rem; font-weight:600; }
        .badge-PAGADO { background:#2ECC71; color:#000; }
        .badge-PENDIENTE { background:#F39C12; color:#000; }
        .badge-VENCIDO { background:#E74C3C; color:#fff; }
        .badge-POR_VENCER { background:#F39C12; color:#000; }
        .badge-AL_DIA { background:#2ECC71; color:#000; }
        .badge-SIN_CUOTAS { background:#6c757d; color:#fff; }
        .venc-chip { cursor:pointer; border:1px solid var(--border-color); border-radius:10px; padding:8px 12px; text-align:center; background:var(--bg-secondary); min-width:110px; }
        .venc-chip.activo { outline:2px solid var(--color-acento); }
        .venc-chip .n { font-size:1.5rem; font-weight:700; line-height:1.1; }
        .venc-chip .t { font-size:.75rem; color:var(--text-secondary); }
        .stat-card { background:var(--bg-secondary); border-radius:10px; padding:15px; text-align:center; border:1px solid var(--border-color); }
        .stat-valor { font-size:1.6rem; font-weight:700; color:var(--color-acento); }
        .stat-label { color:var(--text-secondary); font-size:.8rem; }
    </style>
</head>
<body>
<div class="container-fluid" style="max-width:1400px; margin:0 auto;">

    <div class="d-flex justify-content-between align-items-center mb-4">
        <div>
            <h1 style="font-weight:700;"><i class="fas fa-dollar-sign" style="color:var(--color-acento);"></i> Pagos</h1>
            <p style="color:var(--text-secondary);">Registro y facturación de pagos de alumnos</p>
        </div>
        <div>
            <button class="btn btn-acento mr-2" onclick="abrirNuevoPago()"><i class="fas fa-plus mr-1"></i>Nuevo Pago</button>
            <button class="btn btn-info mr-2" onclick="abrirVencimientos()"><i class="fas fa-calendar-check mr-1"></i>Vencimientos</button>
            <button class="btn btn-factura mr-2" onclick="abrirModalTimbrado()"><i class="fas fa-stamp mr-1"></i>Timbrado</button>
            <a href="<%= request.getContextPath() %>/dashboard.jsp" class="btn btn-secondary"><i class="fas fa-arrow-left"></i> Volver</a>
        </div>
    </div>

    <div class="row mb-4">
        <div class="col-md-6">
            <div class="stat-card">
                <div class="stat-valor" id="ingresosMes">₲ 0</div>
                <div class="stat-label">Ingresos del mes (pagados)</div>
            </div>
        </div>
        <div class="col-md-6">
            <div class="stat-card">
                <div class="stat-valor" id="pendientesTotal">0</div>
                <div class="stat-label">Pagos pendientes / vencidos</div>
            </div>
        </div>
    </div>

    <div class="card mb-4">
        <div class="card-header d-flex align-items-center">
            <span class="mr-auto"><i class="fas fa-file-invoice-dollar mr-2"></i>Facturación Rápida</span>
        </div>
        <div class="card-body">
            <div class="row align-items-end">
                <div class="col-md-8 form-group mb-md-0">
                    <label style="color:var(--text-secondary); font-size:.8rem;">Elegí un pago para generar su factura</label>
                    <select class="form-control" id="selectPagoFacturar">
                        <option value="">Cargando pagos...</option>
                    </select>
                </div>
                <div class="col-md-4 mb-md-0">
                    <button class="btn btn-factura btn-block" onclick="generarFacturaSeleccionada()">
                        <i class="fas fa-file-invoice mr-1"></i>Generar Factura
                    </button>
                </div>
            </div>
        </div>
    </div>

    <div class="card">
        <div class="card-header d-flex align-items-center">
            <span class="mr-auto"><i class="fas fa-list mr-2"></i>Lista de Pagos</span>
            <span class="badge badge-secondary" id="totalPagos">Cargando...</span>
        </div>
        <div class="card-body p-0">
            <div class="table-responsive">
                <table class="table mb-0">
                    <thead>
                        <tr>
                            <th>ID</th><th>Alumno</th><th>Descripción</th>
                            <th class="text-center">Monto</th><th class="text-center">Fecha Pago</th>
                            <th class="text-center">Vencimiento</th>
                            <th class="text-center">Estado</th><th class="text-center">Acciones</th>
                        </tr>
                    </thead>
                    <tbody id="bodyPagos">
                        <tr><td colspan="8" class="text-center py-4"><i class="fas fa-spinner fa-spin mr-2"></i>Cargando...</td></tr>
                    </tbody>
                </table>
            </div>
        </div>
    </div>
</div>

<!-- MODAL ADMINISTRAR TIMBRADO DEL SISTEMA -->
<!-- Modal: vencimientos de todos los alumnos -->
<div class="modal fade" id="modalVencimientos" tabindex="-1">
    <div class="modal-dialog modal-xl">
        <div class="modal-content">
            <div class="modal-header">
                <h5 class="modal-title"><i class="fas fa-calendar-check mr-2" style="color:var(--color-acento);"></i>Vencimientos de cuotas</h5>
                <button type="button" class="close" data-dismiss="modal">&times;</button>
            </div>
            <div class="modal-body">
                <p style="color:var(--text-secondary);font-size:.85rem;">Alumnos activos. El vencimiento se calcula solo, desde la fecha de ingreso de cada alumno (mismo día de cada mes) y su último pago.</p>
                <div id="vencChips" class="d-flex flex-wrap mb-3" style="gap:8px;"></div>
                <div class="table-responsive">
                    <table class="table table-dark table-sm table-hover mb-0">
                        <thead><tr><th>Alumno</th><th>Ingreso</th><th>Última cuota</th><th>Próximo vencimiento</th><th>Situación</th></tr></thead>
                        <tbody id="vencBody"><tr><td colspan="5" class="text-center">Cargando...</td></tr></tbody>
                    </table>
                </div>
            </div>
            <div class="modal-footer">
                <button class="btn btn-secondary" data-dismiss="modal">Cerrar</button>
            </div>
        </div>
    </div>
</div>

<div class="modal fade" id="modalTimbrado" tabindex="-1">
    <div class="modal-dialog modal-lg">
        <div class="modal-content">
            <div class="modal-header">
                <h5 class="modal-title"><i class="fas fa-stamp mr-2" style="color:var(--color-acento);"></i>Timbrado del Sistema</h5>
                <button type="button" class="close" data-dismiss="modal">&times;</button>
            </div>
            <div class="modal-body">
                <div class="form-group">
                    <label>Timbrado Actual</label>
                    <input type="text" class="form-control" id="timbradoActualDisplay" readonly>
                </div>
                <div class="form-group">
                    <label>Vigente hasta</label>
                    <input type="text" class="form-control" id="fechaFinActualDisplay" readonly>
                    <small id="avisoVencimiento" class="text-muted"></small>
                </div>
                <hr>
                <p class="mb-2" style="color:var(--text-secondary);">Historial de timbrados:</p>
                <div class="table-responsive" style="max-height:200px; overflow-y:auto;">
                    <table class="table table-sm mb-0">
                        <thead><tr><th>Número</th><th>Pto. Exp.</th><th>Vigencia</th><th>Estado</th><th></th></tr></thead>
                        <tbody id="bodyTimbrados"></tbody>
                    </table>
                </div>
                <div id="panelEditarTimbrado" class="mt-3 p-3" style="display:none; border:1px solid var(--border-color); border-radius:8px;">
                    <p class="mb-2"><strong>Modificar timbrado</strong></p>
                    <input type="hidden" id="editIdTimbrado">
                    <div class="form-row">
                        <div class="col-md-6 form-group">
                            <label>Número de Timbrado *</label>
                            <input type="text" class="form-control" id="editNumeroTimbrado">
                        </div>
                        <div class="col-md-6 form-group">
                            <label>Punto de Expedición</label>
                            <input type="text" class="form-control" id="editPuntoExpedicion">
                        </div>
                    </div>
                    <div class="form-row">
                        <div class="col-md-6 form-group">
                            <label>Inicio Vigencia *</label>
                            <input type="date" class="form-control" id="editFechaInicio">
                        </div>
                        <div class="col-md-6 form-group">
                            <label>Fin Vigencia *</label>
                            <input type="date" class="form-control" id="editFechaFin">
                        </div>
                    </div>
                    <button class="btn btn-sm btn-secondary" onclick="$('#panelEditarTimbrado').hide()">Cancelar</button>
                    <button class="btn btn-sm btn-acento" onclick="guardarEdicionTimbrado(false)"><i class="fas fa-save mr-1"></i>Guardar cambios</button>
                </div>
                <hr>
                <p class="mb-2" style="color:var(--text-secondary);">Cargar nuevo timbrado (al vencer el actual):</p>
                <div class="form-group">
                    <label>Número de Timbrado Nuevo *</label>
                    <input type="text" class="form-control" id="timbradoNuevoInput" placeholder="Ej: 12457897">
                </div>
                <div class="form-group">
                    <label>Punto de Expedición</label>
                    <input type="text" class="form-control" id="puntoExpedicionInput" value="001-001">
                </div>
                <div class="form-row">
                    <div class="col form-group">
                        <label>Fecha Inicio Vigencia *</label>
                        <input type="date" class="form-control" id="fechaInicioNuevoInput">
                    </div>
                    <div class="col form-group">
                        <label>Fecha Fin Vigencia *</label>
                        <input type="date" class="form-control" id="fechaFinNuevoInput">
                    </div>
                </div>
            </div>
            <div class="modal-footer">
                <button class="btn btn-secondary" data-dismiss="modal">Cancelar</button>
                <button class="btn btn-acento" onclick="confirmarNuevoTimbrado()"><i class="fas fa-save mr-1"></i>Confirmar</button>
            </div>
        </div>
    </div>
</div>

<!-- MODAL VISOR DE FACTURA (PDF embebido) -->
<div class="modal fade" id="modalVerFactura" tabindex="-1">
    <div class="modal-dialog modal-xl" style="max-width:900px;">
        <div class="modal-content" style="height:90vh;">
            <div class="modal-header">
                <h5 class="modal-title"><i class="fas fa-file-invoice mr-2" style="color:var(--color-acento);"></i>Factura</h5>
                <button type="button" class="close" data-dismiss="modal">&times;</button>
            </div>
            <div class="modal-body p-0" style="overflow:hidden;">
                <iframe id="iframeFactura" src="" style="width:100%; height:100%; border:none; background:#fff;"></iframe>
            </div>
            <div class="modal-footer">
                <a id="btnDescargarFactura" href="#" download class="btn btn-acento"><i class="fas fa-download mr-1"></i>Descargar</a>
                <button class="btn btn-factura" onclick="imprimirFacturaEmbebida()"><i class="fas fa-print mr-1"></i>Imprimir</button>
                <button class="btn btn-secondary" data-dismiss="modal">Cerrar</button>
            </div>
        </div>
    </div>
</div>

<!-- MODAL VER DETALLE (SOLO LECTURA) -->
<div class="modal fade" id="modalVerPago" tabindex="-1">
    <div class="modal-dialog">
        <div class="modal-content">
            <div class="modal-header">
                <h5 class="modal-title"><i class="fas fa-eye mr-2" style="color:var(--color-info);"></i>Detalle del Pago</h5>
                <button type="button" class="close" data-dismiss="modal">&times;</button>
            </div>
            <div class="modal-body" id="detallePagoBody">
                <div class="text-center py-3"><i class="fas fa-spinner fa-spin" style="color:var(--color-acento);"></i></div>
            </div>
            <div class="modal-footer">
                <button class="btn btn-secondary" data-dismiss="modal">Cerrar</button>
                <button class="btn btn-factura" id="btnVerFacturaDesdeDetalle"><i class="fas fa-file-invoice mr-1"></i>Ver Factura</button>
            </div>
        </div>
    </div>
</div>

<!-- MODAL NUEVO/EDITAR PAGO -->
<div class="modal fade" id="modalPago" tabindex="-1">
    <div class="modal-dialog modal-lg">
        <div class="modal-content">
            <div class="modal-header">
                <h5 class="modal-title" id="modalPagoTitulo"><i class="fas fa-dollar-sign mr-2" style="color:var(--color-acento);"></i>Nuevo Pago</h5>
                <button type="button" class="close" data-dismiss="modal">&times;</button>
            </div>
            <div class="modal-body">
                <input type="hidden" id="pagoId">
                <div class="row">
                    <div class="col-md-6 form-group">
                        <label>Alumno *</label>
                        <select class="form-control" id="pagoIdAlumno" onchange="alumnoCambiado()">
                            <option value="">Seleccionar alumno...</option>
                        </select>
                    </div>
                    <div class="col-md-6 form-group">
                        <label>Monto (₲) *</label>
                        <input type="number" step="1000" class="form-control" id="pagoMonto" placeholder="150000">
                    </div>
                    <div class="col-md-6 form-group">
                        <label>Concepto *</label>
                        <select class="form-control" id="pagoConcepto" onchange="aplicarConceptoPago()">
                            <option value="">Seleccionar concepto...</option>
                        </select>
                    </div>
                    <div class="col-md-6 form-group">
                        <label>Descripción *</label>
                        <input type="text" class="form-control" id="pagoDescripcion" placeholder="Se completa al elegir un concepto">
                    </div>
                    <div class="col-md-6 form-group">
                        <label>Fecha de Pago</label>
                        <input type="date" class="form-control" id="pagoFechaPago">
                    </div>
                    <div class="col-md-6 form-group">
                        <label>Fecha de Vencimiento *</label>
                        <input type="date" class="form-control" id="pagoFechaVencimiento">
                    </div>
                    <div class="col-md-6 form-group">
                        <label>Método de Pago</label>
                        <select class="form-control" id="pagoMetodo">
                            <option value="EFECTIVO">Efectivo</option>
                            <option value="TARJETA">Tarjeta</option>
                            <option value="TRANSFERENCIA">Transferencia</option>
                        </select>
                    </div>
                    <div class="col-md-6 form-group">
                        <label>Estado</label>
                        <select class="form-control" id="pagoEstado">
                            <option value="PENDIENTE">Pendiente</option>
                            <option value="PAGADO">Pagado</option>
                            <option value="VENCIDO">Vencido</option>
                        </select>
                    </div>
                    <div class="col-md-6 form-group">
                        <label>Tasa de IVA</label>
                        <select class="form-control" id="pagoTasaIva">
                            <option value="10" selected>10% (por defecto)</option>
                            <option value="5">5%</option>
                            <option value="0">Exento</option>
                        </select>
                    </div>
                    <div class="col-md-12 form-group">
                        <label>Observaciones</label>
                        <textarea class="form-control" id="pagoObservaciones" rows="2"></textarea>
                    </div>
                </div>
            </div>
            <div class="modal-footer">
                <button class="btn btn-secondary" data-dismiss="modal">Cancelar</button>
                <button type="button" id="btnGuardarPago" class="btn btn-acento" onclick="guardarPago()"><i class="fas fa-save mr-1"></i>Guardar</button>
            </div>
        </div>
    </div>
</div>

<script>
var ctx = '<%= request.getContextPath() %>';

$(document).ready(function() {
    cargarPagos();
    cargarResumen();

    $('#modalVerFactura').on('hidden.bs.modal', function () {
        $('#iframeFactura').attr('src', '');
    });
});

// Ver comentario equivalente en dashboard.jsp: al restaurar la página desde
// el bfcache del navegador (botón Atrás/Adelante), forzamos recargar los
// datos para que no quede el spinner de carga congelado en pantalla.
window.addEventListener('pageshow', function (event) {
    if (event.persisted) {
        cargarPagos();
        cargarResumen();
    }
});

function cargarResumen() {
    $.ajax({
        url: ctx + '/PagoServlet?action=resumen',
        dataType: 'json',
        success: function(data) {
            $('#ingresosMes').text(formatearGuaranies(data.ingresosMes || 0));
            $('#pendientesTotal').text(data.pendientes || 0);
        },
        error: function() { console.log('Error cargando resumen de pagos'); }
    });
}

function formatearGuaranies(valor) {
    var num = parseFloat(valor) || 0;
    return '₲ ' + num.toLocaleString('es-PY', {maximumFractionDigits: 0});
}

// Guarda en memoria la última lista de pagos recibida, para poder
// reconstruir el selector de "Facturación Rápida" sin pedirla de nuevo.
var pagosParaSelector = [];

function poblarSelectorFacturacion(data) {
    pagosParaSelector = data;
    // Solo se listan los pagos que todavía necesitan facturarse
    // (PENDIENTE o VENCIDO); un pago ya PAGADO puede re-facturarse
    // desde el botón de la tabla si hiciera falta.
    var pendientes = data.filter(function(p) {
        return p.estado === 'PENDIENTE' || p.estado === 'VENCIDO';
    });

    if (pendientes.length === 0) {
        $('#selectPagoFacturar').html('<option value="">No hay pagos pendientes de facturar</option>');
        return;
    }

    var opts = '<option value="">Seleccionar pago...</option>';
    for (var i = 0; i < pendientes.length; i++) {
        var p = pendientes[i];
        var etiqueta = p.nombreAlumno + ' — ' + p.descripcion + ' — ' +
            formatearGuaranies(p.monto) + ' (' + p.estado + ')';
        opts += '<option value="' + p.idPago + '">' + etiqueta + '</option>';
    }
    $('#selectPagoFacturar').html(opts);
}

function generarFacturaSeleccionada() {
    var id = $('#selectPagoFacturar').val();
    if (!id) {
        Swal.fire('Atención', 'Seleccioná un pago primero', 'warning');
        return;
    }
    verFactura(id);
}

function cargarPagos() {
    $.ajax({
        url: ctx + '/PagoServlet?action=listar',
        dataType: 'json',
        success: function(data) {
            $('#totalPagos').text(data.length + ' pagos');
            poblarSelectorFacturacion(data);
            if (data.length === 0) {
                $('#bodyPagos').html('<tr><td colspan="8" class="text-center py-4 text-muted">No hay pagos registrados</td></tr>');
                return;
            }
            var rows = '';
            for (var i = 0; i < data.length; i++) {
                var p = data[i];
                rows += '<tr>';
                rows += '<td class="text-center">' + p.idPago + '</td>';
                rows += '<td><strong>' + p.nombreAlumno + '</strong></td>';
                rows += '<td>' + p.descripcion + '</td>';
                rows += '<td class="text-center">' + formatearGuaranies(p.monto) + '</td>';
                rows += '<td class="text-center">' + (p.fechaPago || '-') + '</td>';
                var venc = infoVencimiento(p);
                rows += '<td class="text-center">' + venc.html + '</td>';
                rows += '<td class="text-center"><span class="badge-estado badge-' + venc.estado + '">' + venc.estado + '</span></td>';
                rows += '<td class="text-center">';
                rows += '<button class="btn btn-info btn-sm mr-1" onclick="verPago(' + p.idPago + ')" title="Ver detalle"><i class="fas fa-eye"></i></button>';
                rows += '<button class="btn btn-factura btn-sm mr-1" onclick="verFactura(' + p.idPago + ')" title="Ver Factura"><i class="fas fa-file-invoice"></i></button>';
                rows += '<button class="btn btn-acento btn-sm mr-1" onclick="editarPago(' + p.idPago + ')" title="Editar"><i class="fas fa-edit"></i></button>';
                rows += '<button class="btn btn-danger-custom btn-sm" onclick="eliminarPago(' + p.idPago + ')" title="Eliminar"><i class="fas fa-trash"></i></button>';
                rows += '</td></tr>';
            }
            $('#bodyPagos').html(rows);
        },
        error: function() { $('#bodyPagos').html('<tr><td colspan="8" class="text-center py-4 text-danger">Error al cargar pagos</td></tr>'); }
    });
}

var NOMBRES_MES = ['Enero','Febrero','Marzo','Abril','Mayo','Junio',
    'Julio','Agosto','Septiembre','Octubre','Noviembre','Diciembre'];

// Conceptos de pago cargados desde la base de datos (tabla conceptos_pago),
// indexados por código, para poder aplicar su plantilla de texto al elegir
// uno en el desplegable del modal Nuevo/Editar Pago.
var conceptosPagoPorCodigo = {};

function cargarConceptosPago() {
    $.ajax({
        url: ctx + '/PagoServlet?action=conceptos',
        dataType: 'json',
        success: function(data) {
            conceptosPagoPorCodigo = {};
            var opts = '<option value="">Seleccionar concepto...</option>';
            for (var i = 0; i < data.length; i++) {
                var c = data[i];
                conceptosPagoPorCodigo[c.codigo] = c.plantillaTexto || '';
                opts += '<option value="' + c.codigo + '">' + c.nombre + '</option>';
            }
            $('#pagoConcepto').html(opts);
        },
        error: function() { console.log('Error cargando conceptos de pago'); }
    });
}

function aplicarConceptoPago() {
    var concepto = $('#pagoConcepto').val();

    // Para "Cuota Mensual" se usa el MES SIGUIENTE al actual (la cuota que se
    // está cobrando ahora corresponde al mes que viene, no al mes en curso).
    var hoy = new Date();
    var fechaMesSiguiente = new Date(hoy.getFullYear(), hoy.getMonth() + 1, 1);
    var mesNombre = NOMBRES_MES[fechaMesSiguiente.getMonth()];
    var anio = fechaMesSiguiente.getFullYear();

    var plantilla = conceptosPagoPorCodigo[concepto];
    if (plantilla === undefined) plantilla = '';

    // acepta {AÑO} (se muestra asi en Parametros generales) y {ANIO} (plantillas antiguas)
    var texto = plantilla
        .replace(/\{MES\}/gi, mesNombre)
        .replace(/\{A(Ñ|N)O\}/gi, anio)
        .replace(/\{ANIO\}/gi, anio);

    $('#pagoDescripcion').val(texto);

    // Para Cuota Mensual, además se sugiere automáticamente el vencimiento:
    // el día 10 del mes siguiente. El campo queda editable por si hace falta
    // ajustarlo para un caso puntual.
    if (concepto === 'CUOTA_MENSUAL') {
        $('#pagoFechaVencimiento').val(vencimientoDesdeIngreso());
    }

    $('#pagoDescripcion').focus();
}

// Fecha de ingreso de cada alumno (id -> yyyy-MM-dd), para calcular su vencimiento
var ingresoPorAlumno = {};

function registrarIngresos(alumnos) {
    ingresoPorAlumno = {};
    for (var i = 0; i < alumnos.length; i++) {
        ingresoPorAlumno[alumnos[i].idAlumno] = alumnos[i].fechaIngreso || '';
    }
}

// El vencimiento de la cuota es el mes siguiente, el mismo dia del mes en que el
// alumno ingreso (si el mes no tiene ese dia, el ultimo dia del mes). Sin fecha de
// ingreso se usa el dia 10.
function vencimientoDesdeIngreso() {
    var ing = ingresoPorAlumno[$('#pagoIdAlumno').val()];
    var dia = 10;
    if (ing) { dia = parseInt(ing.split('-')[2], 10) || 10; }
    var hoy = new Date();
    var anio = hoy.getFullYear(), mes = hoy.getMonth() + 1;      // mes siguiente
    var ultimo = new Date(anio, mes + 1, 0).getDate();
    return formatearFechaInput(new Date(anio, mes, Math.min(dia, ultimo)));
}

// Si ya eligio "Cuota Mensual" y cambia de alumno, se recalcula el vencimiento
function alumnoCambiado() {
    if ($('#pagoConcepto').val() === 'CUOTA_MENSUAL') {
        $('#pagoFechaVencimiento').val(vencimientoDesdeIngreso());
    }
}

// Texto del vencimiento para la lista y estado "real": un pendiente con la fecha
// pasada se muestra como VENCIDO aunque en la base siga como PENDIENTE.
function infoVencimiento(p) {
    var estado = p.estado;
    if (!p.fechaVencimiento) return {html: '-', estado: estado};
    var partes = p.fechaVencimiento.split('-');
    var f = partes[2] + '/' + partes[1] + '/' + partes[0];
    if (p.estado === 'PAGADO') return {html: f, estado: estado};
    var hoy = new Date(); hoy.setHours(0, 0, 0, 0);
    var venc = new Date(parseInt(partes[0], 10), parseInt(partes[1], 10) - 1, parseInt(partes[2], 10));
    var dias = Math.round((venc - hoy) / 86400000);
    var txt, color;
    if (dias < 0) { txt = Math.abs(dias) + (Math.abs(dias) === 1 ? ' día de atraso' : ' días de atraso'); color = '#E74C3C'; if (p.estado === 'PENDIENTE') estado = 'VENCIDO'; }
    else if (dias === 0) { txt = 'vence hoy'; color = '#F39C12'; }
    else if (dias <= 7) { txt = 'faltan ' + dias + (dias === 1 ? ' día' : ' días'); color = '#F39C12'; }
    else { txt = 'faltan ' + dias + ' días'; color = 'var(--text-secondary)'; }
    return {html: f + '<br><small style="color:' + color + ';">' + txt + '</small>', estado: estado};
}

// Convierte un objeto Date al formato yyyy-MM-dd que espera un <input type="date">
function formatearFechaInput(fecha) {
    var mm = String(fecha.getMonth() + 1).padStart(2, '0');
    var dd = String(fecha.getDate()).padStart(2, '0');
    return fecha.getFullYear() + '-' + mm + '-' + dd;
}

function abrirNuevoPago() {
    $('#pagoId').val('');
    $('#pagoIdAlumno').val('');
    $('#pagoMonto').val('');
    $('#pagoConcepto').val('');
    $('#pagoDescripcion').val('');
    $('#pagoFechaPago').val(new Date().toISOString().split('T')[0]);
    $('#pagoFechaVencimiento').val('');
    $('#pagoMetodo').val('EFECTIVO');
    $('#pagoEstado').val('PENDIENTE');
    $('#pagoObservaciones').val('');
    $('#modalPagoTitulo').html('<i class="fas fa-dollar-sign mr-2" style="color:var(--color-acento);"></i>Nuevo Pago');
    cargarConceptosPago();

    $.ajax({
        url: ctx + '/PagoServlet?action=cargar-datos',
        dataType: 'json',
        success: function(data) {
            var opts = '<option value="">Seleccionar alumno...</option>';
            for (var i = 0; i < data.alumnos.length; i++) {
                opts += '<option value="' + data.alumnos[i].idAlumno + '">' + data.alumnos[i].nombre + ' ' + data.alumnos[i].apellido + '</option>';
            }
            $('#pagoIdAlumno').html(opts);
            registrarIngresos(data.alumnos);
            $('#modalPago').modal('show');
        }
    });
}

function editarPago(id) {
    cargarConceptosPago();
    $.ajax({
        url: ctx + '/PagoServlet?action=cargar-datos',
        dataType: 'json',
        success: function(datosAlumnos) {
            var opts = '<option value="">Seleccionar alumno...</option>';
            for (var i = 0; i < datosAlumnos.alumnos.length; i++) {
                opts += '<option value="' + datosAlumnos.alumnos[i].idAlumno + '">' + datosAlumnos.alumnos[i].nombre + ' ' + datosAlumnos.alumnos[i].apellido + '</option>';
            }
            $('#pagoIdAlumno').html(opts);
            registrarIngresos(datosAlumnos.alumnos);

            $.ajax({
                url: ctx + '/PagoServlet?action=buscar&id=' + id,
                dataType: 'json',
                success: function(p) {
                    $('#pagoId').val(p.idPago);
                    $('#pagoIdAlumno').val(p.idAlumno);
                    $('#pagoMonto').val(p.monto);
                    $('#pagoConcepto').val('');
                    $('#pagoDescripcion').val(p.descripcion);
                    $('#pagoFechaPago').val(p.fechaPago || '');
                    $('#pagoFechaVencimiento').val(p.fechaVencimiento || '');
                    $('#pagoMetodo').val(p.metodoPago);
                    $('#pagoEstado').val(p.estado);
                    $('#pagoTasaIva').val(p.tasaIva || 10);
                    $('#pagoObservaciones').val(p.observaciones);
                    $('#modalPagoTitulo').html('<i class="fas fa-edit mr-2" style="color:var(--color-acento);"></i>Editar Pago');
                    $('#modalPago').modal('show');
                }
            });
        }
    });
}

var guardandoPago = false;   // evita doble envio (doble clic) que creaba pagos duplicados

function guardarPago() {
    if (guardandoPago) return;
    var idAlumno = $('#pagoIdAlumno').val();
    var monto = $('#pagoMonto').val();
    var descripcion = $('#pagoDescripcion').val();
    var fechaVencimiento = $('#pagoFechaVencimiento').val();

    if (!idAlumno)         { Swal.fire('Atención', 'Seleccioná un alumno', 'warning'); return; }
    if (!monto)            { Swal.fire('Atención', 'Ingresá el monto', 'warning'); return; }
    if (!descripcion)      { Swal.fire('Atención', 'Ingresá una descripción', 'warning'); return; }
    if (!fechaVencimiento) { Swal.fire('Atención', 'Ingresá la fecha de vencimiento', 'warning'); return; }

    var params = new URLSearchParams();
    params.append('action', 'guardar');
    params.append('id', $('#pagoId').val() || '');
    params.append('idAlumno', idAlumno);
    params.append('monto', monto);
    params.append('descripcion', descripcion);
    params.append('fechaPago', $('#pagoFechaPago').val() || '');
    params.append('fechaVencimiento', $('#pagoFechaVencimiento').val() || '');
    params.append('metodoPago', $('#pagoMetodo').val());
    params.append('estado', $('#pagoEstado').val());
    params.append('tasaIva', $('#pagoTasaIva').val());
    params.append('observaciones', $('#pagoObservaciones').val() || '');

    guardandoPago = true;
    $('#btnGuardarPago').prop('disabled', true);
    $.ajax({
        url: ctx + '/PagoServlet',
        method: 'POST',
        data: params.toString(),
        contentType: 'application/x-www-form-urlencoded',
        dataType: 'json',
        success: function(resp) {
            if (resp.success) {
                $('#modalPago').modal('hide');
                Swal.fire('Éxito', 'Pago guardado correctamente', 'success');
                cargarPagos();
                cargarResumen();
            } else {
                Swal.fire('Error', resp.mensaje || 'No se pudo guardar', 'error');
            }
        },
        error: function() { Swal.fire('Error', 'Error al guardar el pago', 'error'); },
        complete: function() { guardandoPago = false; $('#btnGuardarPago').prop('disabled', false); }
    });
}

function verPago(id) {
    $('#detallePagoBody').html('<div class="text-center py-3"><i class="fas fa-spinner fa-spin" style="color:var(--color-acento);"></i></div>');
    $('#modalVerPago').modal('show');

    $.ajax({
        url: ctx + '/PagoServlet?action=buscar&id=' + id,
        dataType: 'json',
        success: function(p) {
            var html = '<table class="table table-borderless mb-0" style="color:var(--text-primary);">';
            html += '<tr><td style="color:var(--text-secondary);">Alumno:</td><td><strong>' + p.nombreAlumno + '</strong></td></tr>';
            html += '<tr><td style="color:var(--text-secondary);">Documento:</td><td>' + (p.documentoAlumno || '-') + '</td></tr>';
            html += '<tr><td style="color:var(--text-secondary);">Descripción:</td><td>' + p.descripcion + '</td></tr>';
            html += '<tr><td style="color:var(--text-secondary);">Monto:</td><td><strong>' + formatearGuaranies(p.monto) + '</strong></td></tr>';
            html += '<tr><td style="color:var(--text-secondary);">Fecha de Pago:</td><td>' + (p.fechaPago || '-') + '</td></tr>';
            html += '<tr><td style="color:var(--text-secondary);">Fecha de Vencimiento:</td><td>' + (p.fechaVencimiento || '-') + '</td></tr>';
            html += '<tr><td style="color:var(--text-secondary);">Método de Pago:</td><td>' + p.metodoPago + '</td></tr>';
            html += '<tr><td style="color:var(--text-secondary);">Tasa de IVA:</td><td>' + (p.tasaIva == 0 ? 'Exento' : p.tasaIva + '%') + '</td></tr>';
            html += '<tr><td style="color:var(--text-secondary);">Estado:</td><td><span class="badge-estado badge-' + p.estado + '">' + p.estado + '</span></td></tr>';
            if (p.numeroFactura) {
                html += '<tr><td style="color:var(--text-secondary);">N° Factura:</td><td>' + p.numeroFactura + '</td></tr>';
            }
            if (p.observaciones) {
                html += '<tr><td style="color:var(--text-secondary);">Observaciones:</td><td>' + p.observaciones + '</td></tr>';
            }
            html += '</table>';
            $('#detallePagoBody').html(html);
            $('#btnVerFacturaDesdeDetalle').off('click').on('click', function() { verFactura(id); });
        },
        error: function() { $('#detallePagoBody').html('<p class="text-danger text-center">Error al cargar el detalle.</p>'); }
    });
}

function verFactura(id) {
    // El timbrado ahora se toma automaticamente del timbrado activo del
    // sistema (tabla timbrados) - ya no se pide por cada factura.
    var url = ctx + '/PagoServlet?action=factura&id=' + id;
    $('#iframeFactura').attr('src', url);
    $('#btnDescargarFactura').attr('href', url);
    $('#modalVerFactura').modal('show');
}

function abrirModalTimbrado() {
    $.ajax({
        url: ctx + '/TimbradoServlet?action=activo',
        dataType: 'json',
        success: function(t) {
            if (t.existe) {
                $('#timbradoActualDisplay').val(t.numeroTimbrado + ' (Pto. Exp. ' + t.puntoExpedicion + ')');
                $('#fechaFinActualDisplay').val(t.fechaFinVigencia);
                if (t.vencido) {
                    $('#avisoVencimiento').html('<span class="text-danger"><i class="fas fa-exclamation-triangle"></i> Este timbrado ya venció. Cargá uno nuevo.</span>');
                } else if (t.diasParaVencer <= 30) {
                    $('#avisoVencimiento').html('<span style="color:#F39C12;"><i class="fas fa-clock"></i> Vence en ' + t.diasParaVencer + ' días.</span>');
                } else {
                    $('#avisoVencimiento').text('');
                }
            } else {
                $('#timbradoActualDisplay').val('Sin timbrado configurado');
                $('#fechaFinActualDisplay').val('-');
                $('#avisoVencimiento').html('<span class="text-danger">No hay ningún timbrado cargado. Cargá uno para poder facturar.</span>');
            }
            $('#timbradoNuevoInput').val('');
            $('#puntoExpedicionInput').val('001-001');
            $('#fechaInicioNuevoInput').val('');
            $('#fechaFinNuevoInput').val('');
            $('#panelEditarTimbrado').hide();
            cargarHistorialTimbrados();
            $('#modalTimbrado').modal('show');
        },
        error: function() { Swal.fire('Error', 'No se pudo cargar la información del timbrado', 'error'); }
    });
}

var timbradosCache = [];

function cargarHistorialTimbrados() {
    $.getJSON(ctx + '/TimbradoServlet?action=listar', function(lista) {
        timbradosCache = lista;
        var h = '';
        lista.forEach(function(t) {
            var estado = t.activo
                ? (t.vencido ? '<span class="badge badge-danger">Activo vencido</span>' : '<span class="badge badge-success">Activo</span>')
                : '<span class="badge badge-secondary">Inactivo</span>';
            h += '<tr><td>' + t.numeroTimbrado + '</td><td>' + t.puntoExpedicion + '</td><td>'
              + t.fechaInicioVigencia + ' a ' + t.fechaFinVigencia + '</td><td>' + estado + '</td>'
              + '<td class="text-right"><button class="btn btn-sm btn-outline-info" title="Editar" onclick="editarTimbrado(' + t.idTimbrado + ')"><i class="fas fa-edit"></i></button></td></tr>';
        });
        $('#bodyTimbrados').html(h || '<tr><td colspan="5" class="text-center">Sin timbrados cargados</td></tr>');
    });
}

function editarTimbrado(id) {
    var t = timbradosCache.filter(function(x) { return x.idTimbrado === id; })[0];
    if (!t) return;
    $('#editIdTimbrado').val(t.idTimbrado);
    $('#editNumeroTimbrado').val(t.numeroTimbrado);
    $('#editPuntoExpedicion').val(t.puntoExpedicion);
    $('#editFechaInicio').val(t.fechaInicioVigencia);
    $('#editFechaFin').val(t.fechaFinVigencia);
    $('#panelEditarTimbrado').show();
}

function guardarEdicionTimbrado(confirmado) {
    var params = new URLSearchParams();
    params.append('action', 'editar');
    params.append('idTimbrado', $('#editIdTimbrado').val());
    params.append('numeroTimbrado', $('#editNumeroTimbrado').val().trim());
    params.append('puntoExpedicion', $('#editPuntoExpedicion').val().trim());
    params.append('fechaInicioVigencia', $('#editFechaInicio').val());
    params.append('fechaFinVigencia', $('#editFechaFin').val());
    if (confirmado) params.append('confirmarVencido', 'true');

    $.ajax({
        url: ctx + '/TimbradoServlet',
        method: 'POST',
        data: params.toString(),
        contentType: 'application/x-www-form-urlencoded',
        dataType: 'json',
        success: function(resp) {
            if (resp.requiereConfirmacion) {
                Swal.fire({
                    title: 'El timbrado activo quedaría vencido',
                    text: resp.mensaje + ' ¿Guardar de todos modos?',
                    icon: 'warning',
                    showCancelButton: true,
                    confirmButtonColor: '#E74C3C',
                    confirmButtonText: 'Sí, guardar',
                    cancelButtonText: 'Cancelar'
                }).then(function(r) { if (r.isConfirmed) guardarEdicionTimbrado(true); });
                return;
            }
            if (resp.success) {
                $('#panelEditarTimbrado').hide();
                abrirModalTimbrado();
                Swal.fire('Éxito', resp.mensaje, 'success');
            } else {
                Swal.fire('Error', resp.mensaje || 'No se pudo modificar el timbrado', 'error');
            }
        },
        error: function(xhr) {
            var msg = 'Error al modificar el timbrado';
            try { msg = JSON.parse(xhr.responseText).error || msg; } catch (e) {}
            Swal.fire('Atención', msg, 'warning');
        }
    });
}

function confirmarNuevoTimbrado() {
    var numeroTimbrado = $('#timbradoNuevoInput').val().trim();
    var puntoExpedicion = $('#puntoExpedicionInput').val().trim();
    var fechaInicio = $('#fechaInicioNuevoInput').val();
    var fechaFin = $('#fechaFinNuevoInput').val();

    if (!numeroTimbrado) { Swal.fire('Atención', 'Ingresá el número de timbrado nuevo', 'warning'); return; }
    if (!fechaInicio || !fechaFin) { Swal.fire('Atención', 'Completá las fechas de vigencia', 'warning'); return; }

    Swal.fire({
        title: '¿Confirmar nuevo timbrado?',
        text: 'El timbrado actual quedará desactivado y todas las facturas nuevas usarán el timbrado ' + numeroTimbrado + '.',
        icon: 'warning',
        showCancelButton: true,
        confirmButtonColor: '#00E676',
        confirmButtonText: 'Sí, confirmar',
        cancelButtonText: 'Cancelar'
    }).then(function(result) {
        if (!result.isConfirmed) return;

        var params = new URLSearchParams();
        params.append('action', 'cargar-nuevo');
        params.append('numeroTimbrado', numeroTimbrado);
        params.append('puntoExpedicion', puntoExpedicion);
        params.append('fechaInicioVigencia', fechaInicio);
        params.append('fechaFinVigencia', fechaFin);

        $.ajax({
            url: ctx + '/TimbradoServlet',
            method: 'POST',
            data: params.toString(),
            contentType: 'application/x-www-form-urlencoded',
            dataType: 'json',
            success: function(resp) {
                if (resp.success) {
                    $('#modalTimbrado').modal('hide');
                    Swal.fire('Éxito', resp.mensaje, 'success');
                } else {
                    Swal.fire('Error', resp.mensaje || 'No se pudo cargar el timbrado', 'error');
                }
            },
            error: function() { Swal.fire('Error', 'Error al cargar el nuevo timbrado', 'error'); }
        });
    });
}

function imprimirFacturaEmbebida() {
    var iframe = document.getElementById('iframeFactura');
    try {
        iframe.contentWindow.focus();
        iframe.contentWindow.print();
    } catch (e) {
        // Algunos navegadores bloquean el acceso al contentWindow del iframe con PDFs;
        // en ese caso, abrimos la factura en una pestaña nueva para imprimir desde ahí.
        window.open(iframe.src, '_blank');
    }
}

function eliminarPago(id) {
    Swal.fire({
        title: '¿Eliminar pago?', text: 'Esta acción no se puede deshacer.', icon: 'warning',
        showCancelButton: true, confirmButtonColor: '#FF6B6B', cancelButtonColor: '#6c757d',
        confirmButtonText: 'Sí, eliminar', cancelButtonText: 'Cancelar'
    }).then(function(result) {
        if (result.isConfirmed) {
            $.ajax({
                url: ctx + '/PagoServlet?action=eliminar&id=' + id,
                dataType: 'json',
                success: function(resp) {
                    if (resp.success) { Swal.fire('Eliminado', 'Pago eliminado', 'success'); cargarPagos(); cargarResumen(); }
                    else { Swal.fire('Error', 'No se pudo eliminar', 'error'); }
                },
                error: function() { Swal.fire('Error', 'Error al eliminar', 'error'); }
            });
        }
    });
}

// Vencimientos de todos los alumnos
var vencDatos = null, vencFiltro = 'TODOS';
var VENC_ETIQ = {VENCIDO:'Vencido', POR_VENCER:'Por vencer', PENDIENTE:'Pendiente', AL_DIA:'Al día', SIN_CUOTAS:'Sin cuotas'};

function abrirVencimientos() {
    vencFiltro = 'TODOS';
    $('#vencBody').html('<tr><td colspan="5" class="text-center">Cargando...</td></tr>');
    $('#modalVencimientos').modal('show');
    $.ajax({
        url: ctx + '/PagoServlet?action=vencimientos', method: 'GET', dataType: 'json',
        success: function(d) { vencDatos = d; pintarVencimientos(); },
        error: function() {
            $('#vencBody').html('<tr><td colspan="5" class="text-center text-danger">No se pudieron cargar los vencimientos</td></tr>');
        }
    });
}

function vencFecha(iso) {
    if (!iso) return '-';
    var p = iso.split('-');
    return p[2] + '/' + p[1] + '/' + p[0];
}

function vencTextoDias(dias, situacion) {
    if (situacion === 'SIN_CUOTAS') return '';
    if (dias < 0) return Math.abs(dias) + (Math.abs(dias) === 1 ? ' día de atraso' : ' días de atraso');
    if (dias === 0) return 'vence hoy';
    return 'faltan ' + dias + (dias === 1 ? ' día' : ' días');
}

function filtrarVenc(f) { vencFiltro = f; pintarVencimientos(); }

function pintarVencimientos() {
    if (!vencDatos) return;
    var r = vencDatos.resumen;
    var chips = '<div class="venc-chip ' + (vencFiltro === 'TODOS' ? 'activo' : '') + '" onclick="filtrarVenc(\'TODOS\')"><div class="n">' + r.total + '</div><div class="t">Todos</div></div>';
    ['VENCIDO', 'POR_VENCER', 'PENDIENTE', 'SIN_CUOTAS', 'AL_DIA'].forEach(function(k) {
        chips += '<div class="venc-chip ' + (vencFiltro === k ? 'activo' : '') + '" onclick="filtrarVenc(\'' + k + '\')"><div class="n">' + r[k] + '</div><div class="t">' + VENC_ETIQ[k] + '</div></div>';
    });
    $('#vencChips').html(chips);

    var filas = '';
    vencDatos.alumnos.forEach(function(a) {
        if (vencFiltro !== 'TODOS' && a.situacion !== vencFiltro) return;
        var ultima = a.idUltimoPago
            ? $('<div>').text(a.ultimaDescripcion).html() + ' <small style="color:var(--text-secondary);">(' + a.ultimoEstado + ', venc. ' + vencFecha(a.ultimoVencimiento) + ')</small>'
            : '<small style="color:var(--text-secondary);">Sin pagos registrados</small>';
        filas += '<tr><td>' + $('<div>').text(a.alumno).html() + '<br><small style="color:var(--text-secondary);">CI ' + $('<div>').text(a.documento).html() + '</small></td>'
              + '<td>' + vencFecha(a.fechaIngreso) + '</td>'
              + '<td>' + ultima + '</td>'
              + '<td><strong>' + vencFecha(a.proximoVencimiento) + '</strong><br><small style="color:var(--text-secondary);">' + vencTextoDias(a.dias, a.situacion) + '</small></td>'
              + '<td><span class="badge-estado badge-' + a.situacion + '">' + VENC_ETIQ[a.situacion] + '</span></td></tr>';
    });
    $('#vencBody').html(filas || '<tr><td colspan="5" class="text-center">No hay alumnos en esta situación</td></tr>');
}
</script>
</body>
</html>
