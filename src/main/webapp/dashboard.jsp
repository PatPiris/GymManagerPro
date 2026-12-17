<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%
    HttpSession sesion = request.getSession(false);
    if (sesion == null || sesion.getAttribute("username") == null) {
        response.sendRedirect(request.getContextPath() + "/index.jsp");
        return;
    }
    response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);

    String rolUsuario = (String) sesion.getAttribute("rol");
    if (rolUsuario == null) {
        rolUsuario = "ADMIN";
    }
    boolean esAdmin = "ADMIN".equals(rolUsuario);
    boolean esRecepcion = "RECEPCION".equals(rolUsuario);
    boolean esEntrenador = "ENTRENADOR".equals(rolUsuario);
%>
<!DOCTYPE html>
<html lang="es">
    <head>
        <script src="<%= request.getContextPath() %>/dist/js/gym-ui.js"></script>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>GymManagerPro | Dashboard</title>
        <link rel="icon" type="image/png" href="<%= request.getContextPath()%>/imagenes/favicon.png">
        <link href="<%= request.getContextPath() %>/libs/fonts/source-sans-pro/source-sans-pro.css" rel="stylesheet">
        <link rel="stylesheet" href="<%= request.getContextPath() %>/libs/fontawesome/css/all.min.css">
        <link rel="stylesheet" href="<%= request.getContextPath() %>/libs/bootstrap-4.6.0/css/bootstrap.min.css">
        <link rel="stylesheet" href="<%= request.getContextPath() %>/libs/adminlte/css/adminlte.min.css">
        <link rel="stylesheet" href="<%= request.getContextPath()%>/dist/css/custom.css">
    </head>
    <body class="hold-transition sidebar-mini layout-fixed">
        <div class="wrapper">

            <nav class="main-header navbar navbar-expand navbar-white navbar-light">
                <ul class="navbar-nav">
                    <li class="nav-item"><a class="nav-link" data-widget="pushmenu" href="#"><i class="fas fa-bars"></i></a></li>
                </ul>
                <ul class="navbar-nav ml-auto">
                    <li class="nav-item dropdown">
                        <a class="nav-link dropdown-toggle" href="#" data-toggle="dropdown">
                            <i class="fas fa-user-circle"></i> <span id="nombreUsuario"><%= session.getAttribute("username")%></span>
                        </a>
                        <div class="dropdown-menu dropdown-menu-right">
                            <a class="dropdown-item" href="#" onclick="Swal.fire('Perfil', 'En desarrollo', 'info')"><i class="fas fa-user"></i> Mi Perfil</a>
                            <div class="dropdown-divider"></div>
                            <a class="dropdown-item text-danger" href="${pageContext.request.contextPath}/LogoutServlet">
                                <i class="fas fa-sign-out-alt"></i> Cerrar Sesión
                            </a>
                        </div>
                    </li>
                </ul>
            </nav>

            <aside class="main-sidebar sidebar-dark-primary elevation-4">
                <a href="#" class="brand-link">
                    <img src="<%= request.getContextPath()%>/imagenes/logo_transparente.png" alt="GymManagerPro" class="brand-image" style="height: 38px; width: 38px; max-height: 38px; opacity: 1; margin-top: -2px;">
                    <span class="brand-text" style="color: #00C853; font-weight: bold;">GymManagerPro</span>
                </a>
                <div class="sidebar">
                    <div class="user-panel mt-3 pb-3 mb-3 d-flex">
                        <div class="info">
                            <a href="#"><%= session.getAttribute("username")%></a>
                            <br><small class="text-muted">Rol: <%= rolUsuario%></small>
                        </div>
                    </div>
                    <nav class="mt-2">
                        <ul class="nav nav-pills nav-sidebar flex-column">
                            <li class="nav-header">PRINCIPAL</li>
                            <li class="nav-item"><a href="#" class="nav-link active" onclick="cargarSeccion('dashboard')"><i class="nav-icon fas fa-tachometer-alt"></i><p>Dashboard</p></a></li>

                            <li class="nav-header">GESTIÓN</li>
                            <li class="nav-item"><a href="#" class="nav-link" onclick="cargarSeccion('alumnos')"><i class="nav-icon fas fa-users"></i><p>Alumnos</p></a></li>

                            <% if (esAdmin) { %>
                            <li class="nav-item"><a href="#" class="nav-link" onclick="cargarSeccion('usuarios')"><i class="nav-icon fas fa-user-shield"></i><p>Personal</p></a></li>
                            <% } %>

                            <% if (esAdmin || esRecepcion) { %>
                            <li class="nav-item"><a href="#" class="nav-link" onclick="cargarSeccion('pagos')"><i class="nav-icon fas fa-dollar-sign"></i><p>Pagos</p></a></li>
                            <% if (esAdmin) { %>
                            <li class="nav-item"><a href="#" class="nav-link" onclick="cargarSeccion('conceptos-pago')"><i class="nav-icon fas fa-tags"></i><p>Conceptos de pago</p></a></li>
                            <% } %>
                            <li class="nav-item"><a href="#" class="nav-link" onclick="cargarSeccion('reportes')"><i class="nav-icon fas fa-file-invoice"></i><p>Reportes e Informes</p></a></li>
                            <% } %>

                            <% if (esAdmin || esEntrenador) { %>
                            <li class="nav-header">ENTRENAMIENTO</li>
                            <li class="nav-item"><a href="#" class="nav-link" onclick="cargarSeccion('planes-entrenamiento')"><i class="nav-icon fas fa-dumbbell"></i><p>Planes Entrenamiento</p></a></li>
                            <li class="nav-item"><a href="#" class="nav-link" onclick="cargarSeccion('ejercicios')"><i class="nav-icon fas fa-running"></i><p>Ejercicios</p></a></li>

                            <li class="nav-header">NUTRICIÓN</li>
                            <li class="nav-item"><a href="#" class="nav-link" onclick="cargarSeccion('planes-nutricionales')"><i class="nav-icon fas fa-utensils"></i><p>Planes Nutricionales</p></a></li>
                            <li class="nav-item"><a href="#" class="nav-link" onclick="cargarSeccion('alimentos')"><i class="nav-icon fas fa-apple-alt"></i><p>Alimentos</p></a></li>

                            <li class="nav-header">EVALUACIÓN</li>
                            <li class="nav-item"><a href="#" class="nav-link" onclick="cargarSeccion('evaluaciones-fisicas')"><i class="nav-icon fas fa-heartbeat"></i><p>Evaluaciones Físicas</p></a></li>

                            <li class="nav-header">IA</li>
                            <li class="nav-item"><a href="#" class="nav-link" onclick="cargarSeccion('ia-planes')"><i class="nav-icon fas fa-brain"></i><p>Generar Planes con IA</p></a></li>
                            <% } %>

                            <% if (esAdmin) { %>
                            <li class="nav-header">SISTEMA</li>
                            <li class="nav-item"><a href="#" class="nav-link" onclick="cargarSeccion('auditoria')"><i class="nav-icon fas fa-history"></i><p>Auditoría</p></a></li>
                            <li class="nav-item"><a href="#" class="nav-link" onclick="cargarSeccion('parametros')"><i class="nav-icon fas fa-cogs"></i><p>Parámetros generales</p></a></li>
                            <% } %>
                        </ul>
                    </nav>
                </div>
            </aside>

            <div class="content-wrapper" id="main-content">
                <div class="loader"><i class="fas fa-spinner fa-spin"></i><br>Cargando...</div>
            </div>

            <footer class="main-footer">
                <div class="container-fluid">
                    <div class="row">
                        <div class="col-md-4 text-center text-md-left"><strong>&copy; 2024 - <span id="current-year"></span> GymManagerPro</strong><br><small>Todos los derechos reservados</small></div>
                        <div class="col-md-4 text-center"><i class="fas fa-dumbbell"></i> <strong>Versión 1.0</strong><br><small>Sistema de Gestión de Gimnasio</small></div>
                        <div class="col-md-4 text-center text-md-right"><i class="fas fa-clock"></i> <span id="server-time"></span><br><small>Servidor: Apache Tomcat</small></div>
                    </div>
                </div>
            </footer>
        </div>

        <div class="modal fade" id="modalCRUD" tabindex="-1" role="dialog">
            <div class="modal-dialog modal-xl" role="document">
                <div class="modal-content">
                    <div class="modal-header bg-primary text-white">
                        <h5 class="modal-title" id="modalCRUDTitle">Nuevo Registro</h5>
                        <button type="button" class="close text-white" data-dismiss="modal">&times;</button>
                    </div>
                    <div class="modal-body" id="modalCRUDBody"><div class="text-center p-4"><i class="fas fa-spinner fa-spin"></i> Cargando...</div></div>
                    <div class="modal-footer">
                        <button type="button" class="btn btn-secondary" data-dismiss="modal">Cancelar</button>
                        <button type="button" class="btn btn-primary" id="btnGuardarCRUD">Guardar</button>
                    </div>
                </div>
            </div>
        </div>

        <style>
            /* Seguimiento diario: filas oscuras (el tema trae list-group-item en blanco) y switch verde */
            #modalSeguimiento .list-group-item { background: transparent; border-color: rgba(255,255,255,.08); }
            #modalSeguimiento .custom-switch .custom-control-input:checked ~ .custom-control-label::before { background-color: #00E676; border-color: #00E676; }
            #modalSeguimiento .custom-control-label { cursor: pointer; }
            #modalSeguimiento .custom-control-input:disabled ~ .custom-control-label { cursor: default; }
        </style>
        <div class="modal fade" id="modalSeguimiento" tabindex="-1" role="dialog">
            <div class="modal-dialog modal-xl" role="document">
                <div class="modal-content">
                    <div class="modal-header bg-primary text-white">
                        <h5 class="modal-title" id="modalSeguimientoTitle"><i class="fas fa-clipboard-check mr-2"></i>Seguimiento diario</h5>
                        <button type="button" class="close text-white" data-dismiss="modal">&times;</button>
                    </div>
                    <div class="modal-body" id="modalSeguimientoBody"><div class="text-center p-4"><i class="fas fa-spinner fa-spin"></i> Cargando...</div></div>
                    <div class="modal-footer">
                        <button type="button" class="btn btn-secondary" data-dismiss="modal">Cerrar</button>
                    </div>
                </div>
            </div>
        </div>
                </div>
            </div>
        </div>

        <script src="<%= request.getContextPath() %>/libs/jquery/jquery-3.6.0.min.js"></script>
        <script src="<%= request.getContextPath() %>/libs/bootstrap-4.6.0/js/bootstrap.bundle.min.js"></script>
        <script src="<%= request.getContextPath() %>/libs/adminlte/js/adminlte.min.js"></script>
        <script src="<%= request.getContextPath() %>/libs/chartjs/chart.umd.js"></script>
        <script src="<%= request.getContextPath() %>/libs/sweetalert2/sweetalert2.all.min.js"></script>

        <script>
        var currentEndpoint = '';
        var currentId = null;
        var usuarioLogueado = '<%= session.getAttribute("username") != null ? session.getAttribute("username") : "Desconocido"%>';
        var rolUsuario = '<%= rolUsuario%>';

        document.getElementById('current-year').innerText = new Date().getFullYear();
        function actualizarHora() {
            document.getElementById('server-time').innerHTML = new Date().toLocaleTimeString('es-PY');
        }
        actualizarHora();
        setInterval(actualizarHora, 1000);

        function formatCurrency(value) {
            if (value === null || value === undefined)
                return '₲ 0';
            return new Intl.NumberFormat('es-PY', {style: 'currency', currency: 'PYG', minimumFractionDigits: 0}).format(value);
        }

        // CARGAR SECCIÓN
        function cargarSeccion(seccion) {
            $('.nav-sidebar .nav-link').removeClass('active');
            if (event && event.target)
                $(event.target).closest('.nav-link').addClass('active');
            $('#main-content').html('<div class="loader"><i class="fas fa-spinner fa-spin"></i><br>Cargando...</div>');

            if (seccion === 'dashboard')
                cargarDashboard();
            else if (seccion === 'alumnos')
                cargarAlumnos();
            else if (seccion === 'usuarios')
                cargarUsuarios();
            else if (seccion === 'conceptos-pago')
                cargarConceptosPago();
            else if (seccion === 'pagos')
                window.location.href = 'pagos.jsp';
            else if (seccion === 'ia-planes')
                window.location.href = 'ia-planes.jsp';
            else if (seccion === 'planes-entrenamiento')
                window.location.href = 'planes-entrenamiento.jsp';
            else if (seccion === 'ejercicios')
                window.location.href = 'ejercicios.jsp';
            else if (seccion === 'parametros')
                window.location.href = 'parametros.jsp';
            else if (seccion === 'alimentos')
                window.location.href = 'alimentos.jsp';
            else if (seccion === 'planes-nutricionales')
                window.location.href = 'planes-nutricionales.jsp';
            else if (seccion === 'evaluaciones-fisicas')
                window.location.href = 'evaluaciones-fisicas.jsp';
            else if (seccion === 'reportes')
                cargarReportesInformes();
            else if (seccion === 'auditoria')
                window.location.href = 'auditoria.jsp';
            else
                $('#main-content').html('<div class="alert alert-info m-3">Módulo en desarrollo</div>');
        }

        // DASHBOARD
        function cargarDashboard() {
            $.ajax({
                url: 'AlumnoServlet?action=contar',
                dataType: 'json',
                success: function (alumnosData) {
                    var totalAlumnos = alumnosData.total || 0;
                    continuarConUsuarios(totalAlumnos);
                },
                error: function () {
                    $('#main-content').html('<div class="alert alert-danger">Error al cargar alumnos</div>');
                }
            });
        }

        // Estadísticas del asistente IA.
        // Los totales vienen ya calculados por la vista v_estadisticas_ia (una sola fila),
        // así que no hace falta traer la lista de planes para contarlos acá.
        // Se cargan después de dibujar el dashboard: si fallan, la fila se oculta
        // y el resto del tablero sigue funcionando igual.
        function cargarEstadisticasIA() {
            $.ajax({
                url: 'EstadisticaServlet?action=ia',
                dataType: 'json',
                success: function (d) {
                    if (!d || d.success === false) {
                        $('#filaEstadisticasIA').hide();
                        return;
                    }
                    $('#iaPlanesEnt').text(d.planesEntrenamientoGenerados || 0);
                    $('#iaPlanesNut').text(d.planesNutricionalesGenerados || 0);
                    $('#iaPlanesHoy').text(d.planesHoy || 0);
                },
                error: function () {
                    $('#filaEstadisticasIA').hide();
                }
            });
        }

        function continuarConUsuarios(totalAlumnos) {
            // UsuarioServlet solo es accesible para ADMIN — para otros roles, saltamos la llamada
            if (rolUsuario === 'ADMIN') {
                $.ajax({
                    url: 'UsuarioServlet?action=contar',
                    dataType: 'json',
                    success: function (usuariosData) {
                        continuarConPagos(totalAlumnos, usuariosData.total || 0);
                    },
                    error: function () {
                        continuarConPagos(totalAlumnos, 0);
                    }
                });
            } else {
                continuarConPagos(totalAlumnos, 0);
            }
        }

        function continuarConPagos(totalAlumnos, totalUsuarios) {
            // PagoServlet solo es accesible para ADMIN/RECEPCION — para ENTRENADOR, saltamos la llamada
            if (rolUsuario === 'ADMIN' || rolUsuario === 'RECEPCION') {
                $.ajax({
                    url: 'PagoServlet?action=resumen',
                    dataType: 'json',
                    success: function (pagosData) {
                        continuarConAlumnos(totalAlumnos, totalUsuarios, pagosData.ingresosMes || 0, pagosData.pendientes || 0);
                    },
                    error: function () {
                        continuarConAlumnos(totalAlumnos, totalUsuarios, 0, 0);
                    }
                });
            } else {
                continuarConAlumnos(totalAlumnos, totalUsuarios, 0, 0);
            }
        }

        function continuarConAlumnos(totalAlumnos, totalUsuarios, ingresosMes, pendientes) {
            $.ajax({
                url: 'AlumnoServlet?action=listar',
                dataType: 'json',
                success: function (alumnosLista) {
                    var objetivos = {'GANAR_MUSCULO': 0, 'BAJAR_PESO': 0, 'MANTENIMIENTO': 0, 'Sin definir': 0};
                    for (var i = 0; i < alumnosLista.length; i++) {
                        var obj = alumnosLista[i].objetivo;
                        if (obj === 'GANAR_MUSCULO')
                            objetivos['GANAR_MUSCULO']++;
                        else if (obj === 'BAJAR_PESO')
                            objetivos['BAJAR_PESO']++;
                        else if (obj === 'MANTENIMIENTO')
                            objetivos['MANTENIMIENTO']++;
                        else
                            objetivos['Sin definir']++;
                    }

                    var ingresosFormateado = new Intl.NumberFormat('es-PY', {style: 'currency', currency: 'PYG', minimumFractionDigits: 0}).format(ingresosMes);

                    var html = '<div class="content-header"><div class="container-fluid"><h1>Dashboard</h1></div></div>';
                    html += '<div class="content"><div class="container-fluid">';
                    html += '<div class="row">';
                    html += '<div class="col-lg-3 col-6" onclick="cargarSeccion(\'alumnos\')"><div class="small-box bg-info"><div class="inner"><h3>' + totalAlumnos + '</h3><p>Alumnos Activos</p></div><div class="icon"><i class="fas fa-users"></i></div><a href="#" class="small-box-footer">Ver alumnos <i class="fas fa-arrow-circle-right"></i></a></div></div>';
                    if (rolUsuario === 'ADMIN') {
                        html += '<div class="col-lg-3 col-6" onclick="cargarSeccion(\'usuarios\')"><div class="small-box bg-success"><div class="inner"><h3>' + totalUsuarios + '</h3><p>Personal</p></div><div class="icon"><i class="fas fa-user-shield"></i></div><a href="#" class="small-box-footer">Ver personal <i class="fas fa-arrow-circle-right"></i></a></div></div>';
                    }
                    if (rolUsuario === 'ADMIN' || rolUsuario === 'RECEPCION') {
                        html += '<div class="col-lg-3 col-6" onclick="cargarSeccion(\'pagos\')"><div class="small-box bg-warning"><div class="inner"><h3>' + ingresosFormateado + '</h3><p>Ingresos del Mes</p></div><div class="icon"><i class="fas fa-chart-line"></i></div><a href="#" class="small-box-footer">Ver pagos <i class="fas fa-arrow-circle-right"></i></a></div></div>';
                        html += '<div class="col-lg-3 col-6" onclick="cargarSeccion(\'pagos\')"><div class="small-box bg-danger"><div class="inner"><h3>' + pendientes + '</h3><p>Pagos Pendientes</p></div><div class="icon"><i class="fas fa-exclamation-triangle"></i></div><a href="#" class="small-box-footer">Ver deudas <i class="fas fa-arrow-circle-right"></i></a></div></div>';
                    }
                    html += '</div>';

                    // Tarjetas del asistente IA: los valores los completa cargarEstadisticasIA()
                    html += '<div class="row" id="filaEstadisticasIA">';
                    html += '<div class="col-lg-4 col-6"><div class="small-box bg-primary"><div class="inner"><h3 id="iaPlanesEnt">—</h3><p>Planes de entrenamiento con IA</p></div><div class="icon"><i class="fas fa-dumbbell"></i></div></div></div>';
                    html += '<div class="col-lg-4 col-6"><div class="small-box bg-teal"><div class="inner"><h3 id="iaPlanesNut">—</h3><p>Planes nutricionales con IA</p></div><div class="icon"><i class="fas fa-utensils"></i></div></div></div>';
                    html += '<div class="col-lg-4 col-6"><div class="small-box bg-secondary"><div class="inner"><h3 id="iaPlanesHoy">—</h3><p>Planes generados hoy</p></div><div class="icon"><i class="fas fa-robot"></i></div></div></div>';
                    html += '</div>';

                    html += '<div class="row">';
                    html += '<div class="col-lg-5"><div class="card"><div class="card-header bg-primary text-white"><h5><i class="fas fa-chart-pie"></i> Alumnos por Objetivo</h5></div>';
                    html += '<div class="card-body" style="padding: 10px;"><div style="max-width: 320px; margin: 0 auto;"><canvas id="graficoObjetivos" style="min-height: 180px; height: 180px; width: 100%;"></canvas></div></div></div></div>';
                    if (rolUsuario === 'ADMIN' || rolUsuario === 'RECEPCION') {
                        html += '<div class="col-lg-7"><div class="card"><div class="card-header bg-success text-white"><h5><i class="fas fa-chart-bar"></i> Resumen Financiero</h5></div>';
                        html += '<div class="card-body"><div class="row text-center">';
                        html += '<div class="col-6"><div class="alert alert-success"><h6>Ingresos del Mes</h6><h3>' + ingresosFormateado + '</h3><small>Pagos con estado "Pagado"</small></div></div>';
                        html += '<div class="col-6"><div class="alert alert-warning"><h6>Pagos Pendientes</h6><h3>' + pendientes + '</h3><small>Incluye pendientes y vencidos</small></div></div>';
                        html += '</div></div></div></div>';
                    }
                    html += '</div>';

                    html += '</div></div>';

                    $('#main-content').html(html);

                    cargarEstadisticasIA();

                    var ctxObj = document.getElementById('graficoObjetivos').getContext('2d');
                    new Chart(ctxObj, {
                        type: 'doughnut',
                        data: {
                            labels: ['Ganar Músculo', 'Bajar de Peso', 'Mantenimiento', 'Sin definir'],
                            datasets: [{
                                    data: [objetivos['GANAR_MUSCULO'], objetivos['BAJAR_PESO'], objetivos['MANTENIMIENTO'], objetivos['Sin definir']],
                                    backgroundColor: ['#007bff', '#dc3545', '#ffc107', '#6c757d'],
                                    borderWidth: 0
                                }]
                        },
                        options: {
                            responsive: true,
                            maintainAspectRatio: true,
                            plugins: {legend: {position: 'bottom', labels: {boxWidth: 12, padding: 8, font: {size: 11}}}}
                        }
                    });
                },
                error: function () {
                    $('#main-content').html('<div class="alert alert-danger">Error al cargar alumnos</div>');
                }
            });
        }

        // ALUMNOS
        function hoyISO() {
            var h = new Date();
            return h.getFullYear() + '-' + String(h.getMonth() + 1).padStart(2, '0') + '-' + String(h.getDate()).padStart(2, '0');
        }
        function fechaDMA(iso) {
            if (!iso) return '-';
            var p = iso.split('-');
            return p.length === 3 ? p[2] + '/' + p[1] + '/' + p[0] : iso;
        }
        function cargarAlumnos() {
            $.ajax({
                url: 'AlumnoServlet?action=listar',
                dataType: 'json',
                success: function (data) {
                    var rows = '';
                    for (var i = 0; i < data.length; i++) {
                        var a = data[i];
                        var id = a.idAlumno || a.id;
                        var objLabel = '-';
                        if (a.objetivo === 'GANAR_MUSCULO')
                            objLabel = '<span class="badge badge-warning">Ganar Músculo</span>';
                        else if (a.objetivo === 'BAJAR_PESO')
                            objLabel = '<span class="badge badge-info">Bajar Peso</span>';
                        else if (a.objetivo === 'MANTENIMIENTO')
                            objLabel = '<span class="badge badge-success">Mantenimiento</span>';
                        var nivLabel = '-';
                        if (a.nivel === 'PRINCIPIANTE')
                            nivLabel = '<span class="badge badge-secondary">Principiante</span>';
                        else if (a.nivel === 'INTERMEDIO')
                            nivLabel = '<span class="badge badge-primary">Intermedio</span>';
                        else if (a.nivel === 'AVANZADO')
                            nivLabel = '<span class="badge badge-danger">Avanzado</span>';
                        var estadoLabel = a.activo ? '<span class="badge badge-success">Activo</span>' : '<span class="badge badge-secondary">Inactivo</span>';
                        rows += '<tr>';
                        rows += '<td class="text-center">' + id + '</td>';
                        rows += '<td><strong>' + (a.nombre || '') + ' ' + (a.apellido || '') + '</strong><br><small class="text-muted">' + (a.email || '-') + '</small></td>';
                        rows += '<td class="text-center">' + (a.documento || '-') + '</td>';
                        rows += '<td class="text-center">' + (a.telefono || '-') + '</td>';
                        rows += '<td class="text-center">' + objLabel + '</td>';
                        rows += '<td class="text-center">' + nivLabel + '</td>';
                        rows += '<td class="text-center">' + fechaDMA(a.fechaIngreso) + '</td>';
                        rows += '<td class="text-center">' + estadoLabel + '</td>';
                        rows += '<td class="table-actions text-center">';
                        rows += '<button class="btn btn-sm btn-info mr-1" title="Editar" onclick="abrirEditar(\'alumnos\',\'Alumno\',' + id + ')"><i class="fas fa-edit"></i></button>';
                        rows += '<button class="btn btn-sm mr-1" style="background:#00E676;color:#000;" title="Ver QR de acceso" onclick="verQR(' + id + ',\'' + (a.nombre || '') + ' ' + (a.apellido || '') + '\')"><i class="fas fa-qrcode"></i></button>';
                        rows += '<button class="btn btn-sm btn-warning mr-1" title="Seguimiento diario (ejercicios y dieta)" onclick="abrirSeguimiento(' + id + ',\'' + (a.nombre || '') + ' ' + (a.apellido || '') + '\')"><i class="fas fa-clipboard-check"></i></button>';
                        rows += '<button class="btn btn-sm btn-danger" title="Eliminar" onclick="eliminarRegistro(\'alumnos\',' + id + ',\'' + (a.nombre || '') + ' ' + (a.apellido || '') + '\')"><i class="fas fa-trash"></i></button>';
                        rows += '</td></tr>';
                    }

                    var html = '<div class="content-header"><div class="container-fluid"><h1><i class="fas fa-users mr-2"></i>Alumnos</h1></div></div>';
                    html += '<div class="content"><div class="container-fluid">';
                    html += '<div class="card"><div class="card-header d-flex align-items-center">';
                    html += '<h3 class="card-title mr-auto">Lista de Alumnos <span class="badge badge-secondary ml-1">' + data.length + '</span></h3>';
                    html += '<button class="btn btn-primary btn-sm" onclick="abrirNuevo(\'alumnos\',\'Alumno\')"><i class="fas fa-user-plus"></i> Nuevo Alumno</button></div>';
                    html += '<div class="card-body p-0"><div class="table-responsive"><table class="table table-bordered table-striped table-hover mb-0">';
                    html += '<thead class="thead-light"><tr><th class="text-center">ID</th><th>Nombre / Email</th><th class="text-center">Documento</th><th class="text-center">Teléfono</th><th class="text-center">Objetivo</th><th class="text-center">Nivel</th><th class="text-center">Fecha de Ingreso</th><th class="text-center">Estado</th><th class="text-center">Acciones</th></tr></thead>';
                    html += '<tbody>' + (rows || '<tr><td colspan="9" class="text-center text-muted py-4">No hay alumnos registrados</td></tr>') + '</tbody></table></div></div></div>';
                    html += '</div></div>';
                    $('#main-content').html(html);
                },
                error: function () {
                    $('#main-content').html('<div class="alert alert-danger m-3"><i class="fas fa-exclamation-triangle mr-2"></i>Error al cargar alumnos</div>');
                }
            });
        }

        // SEGUIMIENTO DIARIO (AUTOMATICO)
        // La lista sale sola del plan de entrenamiento y del plan nutricional activos
        // del alumno; aca solo se da el check de cumplido.
        var segAlumno = null;
        var segFecha = null;
        var COMIDAS_LABEL = {DESAYUNO: 'Desayuno', MEDIA_MANANA: 'Media mañana', ALMUERZO: 'Almuerzo', MERIENDA: 'Merienda', CENA: 'Cena'};

        function escHtml(t) {
            return $('<div>').text(t == null ? '' : t).html();
        }

        function sumarDiasISO(iso, n) {
            var p = iso.split('-');
            var f = new Date(parseInt(p[0], 10), parseInt(p[1], 10) - 1, parseInt(p[2], 10) + n);
            return f.getFullYear() + '-' + String(f.getMonth() + 1).padStart(2, '0') + '-' + String(f.getDate()).padStart(2, '0');
        }

        function abrirSeguimiento(idAlumno, nombreCompleto) {
            segAlumno = idAlumno;
            segFecha = hoyISO();
            $('#modalSeguimientoTitle').html('<i class="fas fa-clipboard-check mr-2"></i>Seguimiento diario — ' + escHtml(nombreCompleto));
            $('#modalSeguimientoBody').html('<div class="text-center p-4"><i class="fas fa-spinner fa-spin"></i> Cargando...</div>');
            $('#modalSeguimiento').modal('show');
            cargarSeguimiento();
        }

        function cambiarDiaSeguimiento(n) { segFecha = sumarDiasISO(segFecha, n); cargarSeguimiento(); }
        function irHoySeguimiento() { segFecha = hoyISO(); cargarSeguimiento(); }
        function irFechaSeguimiento(v) { if (v) { segFecha = v; cargarSeguimiento(); } }

        function barraSemana(titulo, r, color) {
            var pct = r.total > 0 ? Math.round(r.cumplidos * 100 / r.total) : 0;
            return '<div class="col-md-6 mb-2"><div class="d-flex justify-content-between"><strong>' + titulo + '</strong><span>' + r.cumplidos + ' de ' + r.total + ' (' + pct + '%)</span></div>' +
                   '<div class="progress" style="height:12px;"><div class="progress-bar ' + color + '" style="width:' + pct + '%"></div></div></div>';
        }

        function listaSeguimiento(tipo, b, puedeMarcar, vacioMsg, iconoTitulo, titulo) {
            var html = '<div class="card h-100"><div class="card-header"><strong><i class="' + iconoTitulo + ' mr-2"></i>' + titulo + '</strong>';
            if (b.plan && b.plan.nombre) {
                html += '<br><small class="text-muted">Plan: ' + escHtml(b.plan.nombre) + (b.plan.desde && b.plan.hasta ? ' · vigente del ' + fechaDMA(b.plan.desde) + ' al ' + fechaDMA(b.plan.hasta) : '') + '</small>';
            }
            html += '</div><div class="card-body p-0">';
            if (!b.plan) {
                html += '<div class="p-3 text-muted"><i class="fas fa-info-circle mr-1"></i>El alumno no tiene un plan activo. Generá o activá uno en la sección de planes.</div>';
            } else if (b.plan.estado === 'SIN_INICIAR') {
                html += '<div class="p-3 text-muted"><i class="fas fa-hourglass-start mr-1"></i>Todavía no había un plan asignado en esta fecha. El primer plan empieza el ' + fechaDMA(b.plan.desde) + '.</div>';
            } else if (b.plan.estado === 'VENCIDO') {
                html += '<div class="p-3 text-warning"><i class="fas fa-calendar-times mr-1"></i>El plan venció el ' + fechaDMA(b.plan.hasta) + '. Generá uno nuevo para seguir el progreso.</div>';
            } else if (b.total === 0) {
                html += '<div class="p-3 text-muted"><i class="fas fa-bed mr-1"></i>' + vacioMsg + '</div>';
            } else {
                html += '<ul class="list-group list-group-flush">';
                for (var i = 0; i < b.items.length; i++) {
                    var it = b.items[i];
                    var id = 'chk-' + tipo + '-' + it.idDetalle;
                    var nombre = tipo === 'NUTRICION' ? (COMIDAS_LABEL[it.titulo] || it.titulo) : it.titulo;
                    var quien = it.marcadoPor ? '<br><small class="text-muted">' + (it.cumplido ? 'Marcado' : 'Desmarcado') + ' por ' + escHtml(it.marcadoPor) + (it.marcadoRol ? ' (' + escHtml(it.marcadoRol.toLowerCase()) + ')' : '') + '</small>' : '';
                    html += '<li class="list-group-item"><div class="custom-control custom-switch">' +
                            '<input type="checkbox" class="custom-control-input" id="' + id + '"' + (it.cumplido ? ' checked' : '') + (puedeMarcar ? '' : ' disabled') +
                            ' onchange="marcarSeguimiento(\'' + tipo + '\',' + it.idDetalle + ',this)">' +
                            '<label class="custom-control-label" for="' + id + '" style="width:100%;"><strong' + (it.cumplido ? ' style="color:#00E676;"' : '') + '>' + escHtml(nombre) + '</strong><br><span class="text-muted">' + escHtml(it.detalle) + '</span>' + quien + '</label>' +
                            '</div></li>';
                }
                html += '</ul>';
            }
            html += '</div>';
            if (b.plan && b.plan.estado === 'VIGENTE' && b.total > 0) {
                html += '<div class="card-footer"><strong>Hoy: ' + b.cumplidos + ' de ' + b.total + ' cumplidos</strong></div>';
            }
            html += '</div>';
            return html;
        }

        function cargarSeguimiento() {
            $.ajax({
                url: 'SeguimientoDiarioServlet?action=listar&id_alumno=' + segAlumno + '&fecha=' + segFecha,
                dataType: 'json',
                success: function (r) {
                    var esHoy = r.fecha === r.hoy;
                    var html = '<div class="d-flex align-items-center justify-content-center flex-wrap mb-3">';
                    html += '<button class="btn btn-outline-secondary btn-sm mr-2" onclick="cambiarDiaSeguimiento(-1)"><i class="fas fa-chevron-left"></i></button>';
                    html += '<input type="date" class="form-control form-control-sm mr-2" style="width:auto;" value="' + r.fecha + '" onchange="irFechaSeguimiento(this.value)">';
                    html += '<button class="btn btn-outline-secondary btn-sm mr-2" onclick="cambiarDiaSeguimiento(1)"><i class="fas fa-chevron-right"></i></button>';
                    html += '<button class="btn btn-primary btn-sm mr-3" onclick="irHoySeguimiento()">Hoy</button>';
                    html += '<h5 class="mb-0">' + r.diaNombre + ' ' + fechaDMA(r.fecha) + (esHoy ? ' <span class="badge badge-success">Hoy</span>' : '') + '</h5></div>';

                    if (r.esFuturo) {
                        html += '<div class="alert alert-info py-2"><i class="fas fa-calendar-alt mr-1"></i>Es una fecha futura: se muestra lo que toca ese día, pero todavía no se puede marcar.</div>';
                    } else if (!r.puedeMarcar) {
                        html += '<div class="alert alert-secondary py-2"><i class="fas fa-eye mr-1"></i>Solo lectura: no tenés permiso para marcar en esta fecha.</div>';
                    }

                    html += '<div class="row mb-3">' + barraSemana('Entrenamiento de la semana', r.semana.entrenamiento, 'bg-success') +
                            barraSemana('Alimentación de la semana', r.semana.nutricion, 'bg-info') + '</div>';

                    html += '<div class="row"><div class="col-lg-6 mb-3">' +
                            listaSeguimiento('ENTRENAMIENTO', r.entrenamiento, r.puedeMarcar, 'Día de descanso: no hay ejercicios programados.', 'fas fa-dumbbell', 'Ejercicios del día') +
                            '</div><div class="col-lg-6 mb-3">' +
                            listaSeguimiento('NUTRICION', r.nutricion, r.puedeMarcar, 'No hay comidas cargadas para este día.', 'fas fa-utensils', 'Dieta del día') +
                            '</div></div>';
                    $('#modalSeguimientoBody').html(html);
                },
                error: function (xhr) {
                    var msg = (xhr.responseJSON && xhr.responseJSON.error) ? xhr.responseJSON.error : 'Error al cargar el seguimiento';
                    $('#modalSeguimientoBody').html('<div class="alert alert-danger m-2"><i class="fas fa-exclamation-triangle mr-2"></i>' + escHtml(msg) + '</div>');
                }
            });
        }

        function marcarSeguimiento(tipo, idDetalle, chk) {
            var marcado = chk.checked;
            $.ajax({
                url: 'SeguimientoDiarioServlet',
                type: 'POST',
                dataType: 'json',
                data: {action: 'marcar', id_alumno: segAlumno, tipo: tipo, id_detalle: idDetalle, fecha: segFecha, cumplido: marcado},
                success: function (r) {
                    if (r.success) { cargarSeguimiento(); }
                    else { chk.checked = !marcado; Swal.fire('Error', r.mensaje || 'No se pudo guardar', 'error'); }
                },
                error: function (xhr) {
                    chk.checked = !marcado;
                    var msg = (xhr.responseJSON && xhr.responseJSON.error) ? xhr.responseJSON.error : 'Error de comunicación con el servidor';
                    Swal.fire('Error', msg, 'error');
                }
            });
        }

        // VER QR DEL ALUMNO
        function verQR(id, nombreCompleto) {
            $('#modalCRUDTitle').text('Código QR — ' + nombreCompleto);

            var html = '<div class="text-center p-3">';
            html += '<p class="text-muted mb-3">El alumno debe escanear este código con la cámara desde la opción <strong>«Soy alumno, ingresar con QR»</strong> de la pantalla de inicio para entrar a su portal.</p>';
            html += '<img src="QRServlet?id_alumno=' + id + '&t=' + new Date().getTime() + '" ';
            html += 'alt="QR de acceso" style="width:280px;height:280px;border:1px solid #dee2e6;border-radius:8px;padding:8px;background:#fff;">';
            html += '<div class="mt-3">';
            html += '<button class="btn btn-sm btn-outline-secondary" onclick="regenerarQR(' + id + ',\'' + nombreCompleto + '\')"><i class="fas fa-sync-alt"></i> Regenerar QR</button>';
            html += '</div></div>';

            $('#modalCRUDBody').html(html);

            // Este modal es solo de lectura: se oculta el botón "Guardar"
            // (reutilizamos el mismo modal que usa el CRUD general).
            $('#btnGuardarCRUD').hide();
            $('#modalCRUD').one('hidden.bs.modal', function () {
                $('#btnGuardarCRUD').show(); // se restaura al cerrar, para no romper el resto de los modales
            });

            $('#modalCRUD').modal('show');
        }

        function regenerarQR(id, nombreCompleto) {
            Swal.fire({
                title: '¿Regenerar QR?',
                text: 'El código QR anterior de ' + nombreCompleto + ' dejará de funcionar.',
                icon: 'warning',
                showCancelButton: true,
                confirmButtonColor: '#d33',
                confirmButtonText: 'Sí, regenerar',
                cancelButtonText: 'Cancelar'
            }).then((result) => {
                if (result.isConfirmed) {
                    $.ajax({
                        url: 'AlumnoServlet?action=regenerar-qr&id=' + id,
                        dataType: 'json',
                        success: function (response) {
                            if (response.success) {
                                Swal.fire('Listo', 'QR regenerado correctamente', 'success');
                                verQR(id, nombreCompleto); // recarga la imagen actualizada en el mismo modal
                            } else {
                                Swal.fire('Error', response.mensaje || 'No se pudo regenerar el QR', 'error');
                            }
                        },
                        error: function () {
                            Swal.fire('Error', 'Error al regenerar el QR', 'error');
                        }
                    });
                }
            });
        }

        // CONCEPTOS DE PAGO
        function cargarConceptosPago() {
            $.ajax({
                url: 'ConceptoPagoServlet?action=listar',
                dataType: 'json',
                success: function (data) {
                    var rows = '';
                    for (var i = 0; i < data.length; i++) {
                        var c = data[i];
                        rows += '<tr>' +
                            '<td class="text-center">' + c.orden + '</td>' +
                            '<td><code>' + escHtml(c.codigo) + '</code></td>' +
                            '<td><strong>' + escHtml(c.nombre) + '</strong></td>' +
                            '<td>' + escHtml(c.plantillaTexto) + '</td>' +
                            '<td class="text-center"><span class="badge ' + (c.activo ? 'badge-success' : 'badge-danger') + '">' + (c.activo ? 'Activo' : 'Inactivo') + '</span></td>' +
                            '<td class="text-center">' +
                            '<button class="btn btn-sm btn-info" title="Editar" onclick="abrirEditarConcepto(' + c.idConcepto + ')"><i class="fas fa-edit"></i></button> ' +
                            '<button class="btn btn-sm btn-danger" title="Eliminar" onclick="eliminarConcepto(' + c.idConcepto + ')"><i class="fas fa-trash"></i></button>' +
                            '</td></tr>';
                    }
                    var html = '<div class="content-header"><div class="container-fluid"><h1>Conceptos de Pago</h1></div></div>';
                    html += '<div class="content"><div class="container-fluid"><div class="card">';
                    html += '<div class="card-header"><h3 class="card-title">Lista de conceptos</h3>';
                    html += '<button class="btn btn-primary btn-sm float-right" onclick="abrirNuevoConcepto()"><i class="fas fa-plus"></i> Nuevo concepto</button></div>';
                    html += '<div class="card-body"><div class="table-responsive"><table class="table table-bordered table-striped">';
                    html += '<thead><tr><th class="text-center">Orden</th><th>Código</th><th>Nombre</th><th>Texto de la plantilla</th><th class="text-center">Estado</th><th class="text-center">Acciones</th></tr></thead>';
                    html += '<tbody>' + (rows || '<tr><td colspan="6" class="text-center">No hay conceptos cargados</td></tr>') + '</tbody></table></div></div>';
                    html += '</div></div></div>';
                    $('#main-content').html(html);
                },
                error: function () {
                    $('#main-content').html('<div class="alert alert-danger m-3">Error al cargar los conceptos de pago</div>');
                }
            });
        }

        function attr(t) {
            return escHtml(t).replace(/"/g, '&quot;');
        }

        function formularioConcepto(c) {
            var nuevo = !c;
            c = c || {nombre: '', codigo: '', plantillaTexto: '', orden: 0, activo: true};
            var h = '<div class="row">';
            h += '<div class="col-md-8"><div class="form-group"><label>Nombre *</label><input type="text" class="form-control" id="nombre" maxlength="60" value="' + attr(c.nombre) + '"></div></div>';
            h += '<div class="col-md-4"><div class="form-group"><label>Orden</label><input type="number" class="form-control" id="orden" step="1" value="' + c.orden + '"></div></div>';
            h += '<div class="col-md-6"><div class="form-group"><label>Código</label><input type="text" class="form-control" id="codigo" maxlength="30" value="' + attr(c.codigo) + '"' + (nuevo ? ' placeholder="Se genera desde el nombre"' : ' readonly') + '>';
            h += '<small class="text-muted">' + (nuevo ? 'Opcional. Ejemplo: CUOTA_MENSUAL.' : 'No se puede cambiar.') + '</small></div></div>';
            h += '<div class="col-md-6"><div class="form-group"><label>Estado</label><select class="form-control" id="activo">';
            h += '<option value="true"' + (c.activo ? ' selected' : '') + '>Activo</option><option value="false"' + (c.activo ? '' : ' selected') + '>Inactivo</option></select></div></div>';
            h += '<div class="col-md-12"><div class="form-group"><label>Texto de la plantilla</label><input type="text" class="form-control" id="plantillaTexto" maxlength="150" value="' + attr(c.plantillaTexto) + '">';
            h += '<small class="text-muted">Ejemplo: Cuota mensual - {MES} {ANIO}. {MES} y {ANIO} se reemplazan al registrar el pago.</small></div></div>';
            h += '</div>';
            $('#modalCRUDBody').html(h);
            $('#modalCRUD').modal('show');
        }

        function abrirNuevoConcepto() {
            currentEndpoint = 'conceptos-pago';
            currentId = null;
            $('#modalCRUDTitle').text('Nuevo Concepto de Pago');
            formularioConcepto(null);
        }

        function abrirEditarConcepto(id) {
            currentEndpoint = 'conceptos-pago';
            currentId = id;
            $('#modalCRUDTitle').text('Editar Concepto de Pago');
            $.ajax({
                url: 'ConceptoPagoServlet?action=buscar&id=' + id,
                dataType: 'json',
                success: function (c) { formularioConcepto(c); },
                error: function () { Swal.fire('Error', 'No se pudo cargar el concepto', 'error'); }
            });
        }

        function eliminarConcepto(id) {
            Swal.fire({
                title: '¿Eliminar concepto?', text: 'Si tiene pagos registrados no se podrá eliminar; en ese caso desactivalo.',
                icon: 'warning', showCancelButton: true, confirmButtonColor: '#d33',
                confirmButtonText: 'Sí, eliminar', cancelButtonText: 'Cancelar'
            }).then(function (result) {
                if (!result.isConfirmed)
                    return;
                $.ajax({
                    url: 'ConceptoPagoServlet?action=eliminar&id=' + id, method: 'POST', dataType: 'json',
                    success: function (r) {
                        if (r.success) {
                            Swal.fire('Eliminado', '', 'success');
                            cargarConceptosPago();
                        } else {
                            Swal.fire('Error', r.mensaje || 'No se pudo eliminar', 'error');
                        }
                    },
                    error: function (xhr) {
                        var m = (xhr.responseJSON && (xhr.responseJSON.error || xhr.responseJSON.mensaje)) || 'No se pudo eliminar';
                        Swal.fire('No se pudo eliminar', m, 'warning');
                    }
                });
            });
        }

        // GUARDAR
        $('#btnGuardarCRUD').off('click').on('click', function () {
            var data = {};
            var url = '';
            if (currentEndpoint === 'alumnos') {
                data = {
                    id: currentId, nombre: $('#nombre').val(), apellido: $('#apellido').val(), documento: $('#documento').val(),
                    fechaNacimiento: $('#fechaNacimiento').val(), email: $('#email').val(), telefono: $('#telefono').val(),
                    direccion: $('#direccion').val(), contactoEmergenciaNombre: $('#contactoEmergenciaNombre').val(),
                    contactoEmergenciaTelefono: $('#contactoEmergenciaTelefono').val(), peso: $('#peso').val(), altura: $('#altura').val(),
                    diasDisponibles: $('#diasDisponibles').val(), objetivo: $('#objetivo').val(), nivel: $('#nivel').val(),
                    restriccionesMedicas: $('#restriccionesMedicas').val(), restriccionesAlimentarias: $('#restriccionesAlimentarias').val(),
                    observaciones: $('#observaciones').val(), fechaIngreso: $('#fechaIngreso').val()
                };
                if (!data.fechaIngreso) {
                    Swal.fire('Atención', 'Ingresá la fecha de ingreso del alumno', 'warning');
                    return;
                }
                url = 'AlumnoServlet?action=guardar';
            } else if (currentEndpoint === 'usuarios') {
                data = {
                    id: currentId, username: $('#username').val(), password: $('#password').val(),
                    nombre: $('#nombre').val(), apellido: $('#apellido').val(),
                    email: $('#email').val(), rol: $('#rol').val(), activo: $('#activo').val() === 'true'
                };
                url = 'UsuarioServlet?action=guardar';
            } else if (currentEndpoint === 'conceptos-pago') {
                data = {
                    id: currentId, nombre: $('#nombre').val(), codigo: $('#codigo').val(),
                    plantillaTexto: $('#plantillaTexto').val(), orden: $('#orden').val(),
                    activo: $('#activo').val()
                };
                if (!$.trim(data.nombre)) {
                    Swal.fire('Atención', 'Ingresá el nombre del concepto', 'warning');
                    return;
                }
                url = 'ConceptoPagoServlet?action=guardar';
            } else if (currentEndpoint === 'pagos') {
                data = {id: currentId, idAlumno: $('#idAlumno').val(), idConcepto: $('#idConcepto').val(), monto: $('#monto').val(), fechaPago: $('#fechaPago').val(), fechaVencimiento: $('#fechaVencimiento').val(), metodoPago: $('#metodoPago').val(), estado: $('#estado').val(), observaciones: $('#observaciones').val()};
                url = 'PagoServlet?action=guardar';
            }

            if (!url) {
                Swal.fire('Error', 'Acción no seleccionada', 'error');
                return;
            }

            $.ajax({
                url: url, method: 'POST', data: data, dataType: 'json',
                success: function (response) {
                    if (response.success) {
                        $('#modalCRUD').modal('hide');
                        Swal.fire('Éxito', 'Registro guardado correctamente', 'success');
                        cargarSeccion(currentEndpoint);
                    } else {
                        Swal.fire('Error', response.mensaje || 'Error al guardar', 'error');
                    }
                },
                error: function (xhr) {
                    // Muestra el motivo real que envía el servidor (ej.: "La contraseña es obligatoria...")
                    var m = (xhr.responseJSON && (xhr.responseJSON.error || xhr.responseJSON.mensaje)) || 'Error al guardar';
                    Swal.fire('No se pudo guardar', m, 'error');
                }
            });
        });

        // PERSONAL (USUARIOS)
        function cargarUsuarios() {
            $.ajax({
                url: 'UsuarioServlet?action=listar',
                dataType: 'json',
                success: function (data) {
                    var rows = '';
                    for (var i = 0; i < data.length; i++) {
                        rows += '<tr>';
                        rows += '<td class="text-center">' + (data[i].idUsuario || data[i].id) + '</td>';
                        rows += '<td><strong>' + (data[i].username || '') + '</strong><br><small class="text-muted">' + (data[i].rol || 'USER') + '</small></td>';
                        rows += '<td>' + (data[i].nombre || '') + ' ' + (data[i].apellido || '') + '</td>';
                        rows += '<td>' + (data[i].email || '-') + '</td>';
                        rows += '<td class="text-center"><span class="badge ' + (data[i].activo ? 'badge-success' : 'badge-danger') + '">' + (data[i].activo ? 'Activo' : 'Inactivo') + '</span></td>';
                        rows += '<td class="table-actions text-center">';
                        rows += '<button class="btn btn-sm btn-info" onclick="abrirEditar(\'usuarios\',\'Personal\',' + (data[i].idUsuario || data[i].id) + ')"><i class="fas fa-edit"></i></button> ';
                        rows += '<button class="btn btn-sm btn-danger" onclick="eliminarRegistro(\'usuarios\',' + (data[i].idUsuario || data[i].id) + ',\'' + (data[i].username || '') + '\')"><i class="fas fa-trash"></i></button>';
                        rows += '</td></tr>';
                    }
                    var html = '<div class="content-header"><div class="container-fluid"><h1>Personal</h1></div></div>';
                    html += '<div class="content"><div class="container-fluid">';
                    html += '<div class="card"><div class="card-header"><h3>Lista de Personal</h3><button class="btn btn-primary btn-sm float-right" onclick="abrirNuevo(\'usuarios\',\'Personal\')"><i class="fas fa-plus"></i> Nuevo Personal</button></div>';
                    html += '<div class="card-body"><div class="table-responsive"><table class="table table-bordered table-striped"><thead><tr><th>ID</th><th>Usuario / Rol</th><th>Nombre</th><th>Email</th><th>Estado</th><th>Acciones</th></tr></thead><tbody>';
                    html += (rows || '<tr><td colspan="6">No hay personal registrado</td></tr>') + '</tbody></table></div></div></div>';
                    html += '</div></div>';
                    $('#main-content').html(html);
                },
                error: function () {
                    $('#main-content').html('<div class="alert alert-danger">Error al cargar personal</div>');
                }
            });
        }

        // REPORTES E INFORMES
        var informeOpc = null;      // alumnos, objetivos, niveles, evaluadores (se cargan una vez)
        var informeCampos = [];     // campos del proceso elegido (vienen del servidor)

        var INFORMES_DEF = {
            pagos:                {label: 'Pagos / Facturación',     icono: 'fa-dollar-sign'},
            alumnos:              {label: 'Alumnos',                  icono: 'fa-users'},
            planes_entrenamiento: {label: 'Planes de Entrenamiento',  icono: 'fa-dumbbell'},
            planes_nutricionales: {label: 'Planes Nutricionales',     icono: 'fa-utensils'},
            evaluaciones:         {label: 'Evaluaciones Físicas',     icono: 'fa-heartbeat'},
            seguimiento:          {label: 'Cumplimiento diario (ejercicios y dieta)', icono: 'fa-clipboard-check'},
            accesos:              {label: 'Accesos de alumnos (horarios de mayor movimiento)', icono: 'fa-door-open'}
        };

        function cargarReportesInformes() {
            var html = '<div class="content-header"><div class="container-fluid"><h1><i class="fas fa-file-invoice mr-2"></i>Reportes e Informes</h1></div></div>';
            html += '<div class="content"><div class="container-fluid">';

            // 1. Proceso y filtros
            html += '<div class="card"><div class="card-header"><h3 class="card-title"><span class="badge badge-success mr-1">1</span> Elegí el proceso y los filtros</h3></div><div class="card-body">';
            html += '<div class="row">';
            html += '<div class="col-md-5"><div class="form-group"><label>Proceso</label><select class="form-control" id="informeTipo" onchange="cambiarTipoInforme()"></select></div></div>';
            html += '<div class="col-md-7"><div class="form-group"><label>Alumno</label><select class="form-control" id="informeAlumno"><option value="">Todos los alumnos</option></select></div></div>';
            html += '</div><div class="row">';
            html += '<div class="col-12"><small class="text-muted" id="informeFechaAyuda"></small></div>';
            html += '<div class="col-md-3 mt-2"><div class="form-group"><label>Desde <small class="text-muted">(opcional)</small></label><input type="date" class="form-control" id="informeDesde"></div></div>';
            html += '<div class="col-md-3 mt-2"><div class="form-group"><label>Hasta <small class="text-muted">(opcional)</small></label><input type="date" class="form-control" id="informeHasta"></div></div>';
            html += '<div class="col-md-6 mt-2" id="informeFiltrosEspecificos"></div>';
            html += '</div></div></div>';

            // Informes estandar (plantillas .jrxml fijas de Jasper)
            html += '<div class="card"><div class="card-header"><h3 class="card-title"><i class="fas fa-file-pdf mr-1"></i> Informes estándar (diseño fijo)</h3></div><div class="card-body">';
            html += '<p class="mb-2">Usan el diseño predefinido del sistema con los filtros de arriba. Si dejás las fechas vacías incluyen todo.</p>';
            html += '<button class="btn btn-primary mr-2" onclick="generarInforme(\'resumido\', false)"><i class="fas fa-layer-group"></i> Informe resumido</button>';
            html += '<button class="btn btn-secondary mr-2" onclick="generarInforme(\'detallado\', false)"><i class="fas fa-list"></i> Informe detallado</button>';
            html += '<button class="btn btn-outline-light" onclick="limpiarFiltrosInforme()"><i class="fas fa-eraser"></i> Limpiar filtros</button>';
            html += '</div></div>';

            // 2. Campos
            html += '<div class="card" id="cardInfCampos"><div class="card-header"><h3 class="card-title"><span class="badge badge-warning mr-1">Personalizado</span> ¿Qué campos querés ver en el informe?</h3>';
            html += '<div class="card-tools"><button class="btn btn-xs btn-outline-light mr-1" onclick="marcarCamposInforme(\'todos\')">Todos</button><button class="btn btn-xs btn-outline-light mr-1" onclick="marcarCamposInforme(\'ninguno\')">Ninguno</button><button class="btn btn-xs btn-outline-light" onclick="marcarCamposInforme(\'defecto\')">Los habituales</button></div></div>';
            html += '<div class="card-body"><div class="row" id="informeCampos"><div class="col-12 text-muted">Cargando campos...</div></div>';
            html += '<small class="text-muted d-block mt-2"><i class="fas fa-info-circle"></i> Tildá lo que querés que aparezca. En el informe <strong>detallado</strong> son las columnas (hasta 14). En el <strong>resumido</strong>, los campos numéricos tildados se promedian/suman.</small>';
            html += '</div></div>';

            // 3. Orden y resumen
            html += '<div class="card" id="cardInfOrden"><div class="card-header"><h3 class="card-title"><span class="badge badge-warning mr-1">Personalizado</span> Orden y resumen</h3></div><div class="card-body"><div class="row">';
            html += '<div class="col-md-3"><div class="form-group"><label>Ordenar por <small class="text-muted">(detallado)</small></label><select class="form-control" id="informeOrden"><option value="">Orden habitual</option></select></div></div>';
            html += '<div class="col-md-2"><div class="form-group"><label>Sentido</label><select class="form-control" id="informeDir"><option value="asc">Ascendente</option><option value="desc">Descendente</option></select></div></div>';
            html += '<div class="col-md-4"><div class="form-group"><label>Agrupar por <small class="text-muted">(resumido)</small></label><select class="form-control" id="informeAgrupar"></select></div></div>';
            html += '<div class="col-md-3"><div class="form-group"><label>Cálculo en el resumen</label><select class="form-control" id="informeCalculo"><option value="">Automático</option><option value="PROMEDIO">Solo promedio</option><option value="TOTAL">Solo total</option><option value="AMBOS">Promedio y total</option></select></div></div>';
            html += '</div>';
            html += '<button class="btn btn-secondary mr-2" onclick="generarInforme(\'detallado\', true)"><i class="fas fa-list"></i> Informe personalizado detallado</button>';
            html += '<button class="btn btn-primary mr-2" onclick="generarInforme(\'resumido\', true)"><i class="fas fa-layer-group"></i> Informe personalizado resumido (agrupado)</button>';
            html += '<small class="text-muted d-block mt-3"><i class="fas fa-info-circle"></i> Los informes se abren como PDF en una pestaña nueva, con el logo, el período, los filtros aplicados y quién los generó. Si no hay registros, el PDF lo indica.</small>';
            html += '</div></div>';

            var reportesAbm = [
                {tipo: 'alumnos', label: 'Alumnos (PDF)', clase: 'btn-primary', estilo: ''},
                {tipo: 'usuarios', label: 'Personal (PDF)', clase: 'btn-secondary', estilo: ''},
                {tipo: 'planesEntrenamiento', label: 'Planes Entrenamiento (PDF)', clase: '', estilo: 'background:#00E676; color:#000;'},
                {tipo: 'planesNutricionales', label: 'Planes Nutricionales (PDF)', clase: 'btn-info', estilo: ''},
                {tipo: 'evaluacionesFisicas', label: 'Evaluaciones Físicas (PDF)', clase: 'btn-danger', estilo: ''}
            ];
            var botonesReportesAbmHtml = '';
            for (var r = 0; r < reportesAbm.length; r++) {
                var rep = reportesAbm[r];
                var urlAbm = 'ReporteServlet?tipo=' + rep.tipo + '&formato=pdf&usuario=' + encodeURIComponent(usuarioLogueado);
                botonesReportesAbmHtml += '<div class="col-md-3 col-6 mb-2">';
                botonesReportesAbmHtml += '<a href="' + urlAbm + '" class="btn ' + rep.clase + ' btn-block" style="' + rep.estilo + '" target="_blank">';
                botonesReportesAbmHtml += '<i class="fas fa-file-pdf"></i> ' + rep.label;
                botonesReportesAbmHtml += '</a></div>';
            }

            html += '<div class="card mt-4">';
            html += '<div class="card-header bg-secondary text-white"><h5><i class="fas fa-file-alt"></i> Reportes del Sistema</h5></div>';
            html += '<div class="card-body"><div class="row">' + botonesReportesAbmHtml + '</div></div>';
            html += '</div>';

            html += '</div></div>';

            $('#main-content').html(html);

            $.getJSON('InformeServlet', {accion: 'opciones'}, function (op) {
                informeOpc = (op && op.exito) ? op : {alumnos: [], objetivos: [], niveles: [], evaluadores: [], puedeVerPagos: true};
                var sel = '';
                for (var k in INFORMES_DEF) {
                    if ((k === 'pagos' || k === 'accesos') && informeOpc.puedeVerPagos === false) continue;
                    sel += '<option value="' + k + '">' + INFORMES_DEF[k].label + '</option>';
                }
                $('#informeTipo').html(sel);
                var alu = '<option value="">Todos los alumnos</option>';
                for (var i = 0; i < informeOpc.alumnos.length; i++) {
                    alu += '<option value="' + informeOpc.alumnos[i].id + '">' + escHtml(informeOpc.alumnos[i].nombre) + '</option>';
                }
                $('#informeAlumno').html(alu);
                cambiarTipoInforme();
            }).fail(function () {
                Swal.fire('Error', 'No se pudieron cargar las opciones de los informes.', 'error');
            });
        }

        function opcionesSelectInforme(id, etiqueta, valores, textoTodos) {
            var h = '<div class="form-group"><label>' + etiqueta + '</label><select class="form-control" id="' + id + '"><option value="">' + textoTodos + '</option>';
            for (var i = 0; i < valores.length; i++) {
                var v = valores[i];
                var txt = (typeof v === 'string') ? v.replace(/_/g, ' ') : v.texto;
                var val = (typeof v === 'string') ? v : v.valor;
                h += '<option value="' + escHtml(val) + '">' + escHtml(txt) + '</option>';
            }
            return h + '</select></div>';
        }

        function cambiarTipoInforme() {
            if (!informeOpc) return;
            var tipo = $('#informeTipo').val();
            if (!INFORMES_DEF[tipo]) return;
            $('#informeDesde, #informeHasta').prop('disabled', false);

            // Filtros propios de cada proceso
            var h = '<div class="row">';
            var estPlanes = [{valor: 'ACTIVO', texto: 'Activo'}, {valor: 'INACTIVO', texto: 'Inactivo'}, {valor: 'VIGENTE', texto: 'Vigente (dentro de sus 4 semanas)'}, {valor: 'VENCIDO', texto: 'Vencido'}];
            if (tipo === 'pagos') {
                h += '<div class="col-md-6">' + opcionesSelectInforme('informeEstado', 'Estado del pago',
                        [{valor: 'PAGADO', texto: 'Pagado'}, {valor: 'PENDIENTE', texto: 'Pendiente'}, {valor: 'VENCIDO', texto: 'Vencido'}, {valor: 'A_VENCER', texto: 'A vencer (próximos días)'}], 'Todos') + '</div>';
                h += '<div class="col-md-6" id="informeDiasWrap" style="display:none;"><div class="form-group"><label>Vencen en los próximos</label><select class="form-control" id="informeDias"><option value="7">7 días</option><option value="15">15 días</option><option value="30">30 días</option><option value="60">60 días</option></select></div></div>';
            } else if (tipo === 'alumnos') {
                h += '<div class="col-md-4">' + opcionesSelectInforme('informeEstado', 'Estado', [{valor: 'ACTIVO', texto: 'Activo'}, {valor: 'INACTIVO', texto: 'Inactivo'}], 'Todos') + '</div>';
                h += '<div class="col-md-4">' + opcionesSelectInforme('informeObjetivo', 'Objetivo', informeOpc.objetivos, 'Todos') + '</div>';
                h += '<div class="col-md-4">' + opcionesSelectInforme('informeNivel', 'Nivel', informeOpc.niveles, 'Todos') + '</div>';
            } else if (tipo === 'planes_entrenamiento') {
                h += '<div class="col-md-4">' + opcionesSelectInforme('informeEstado', 'Estado del plan', estPlanes, 'Todos') + '</div>';
                h += '<div class="col-md-4">' + opcionesSelectInforme('informeObjetivo', 'Objetivo', informeOpc.objetivos, 'Todos') + '</div>';
                h += '<div class="col-md-4">' + opcionesSelectInforme('informeNivel', 'Nivel', informeOpc.niveles, 'Todos') + '</div>';
            } else if (tipo === 'planes_nutricionales') {
                h += '<div class="col-md-6">' + opcionesSelectInforme('informeEstado', 'Estado del plan', estPlanes, 'Todos') + '</div>';
                h += '<div class="col-md-6">' + opcionesSelectInforme('informeObjetivo', 'Objetivo', informeOpc.objetivos, 'Todos') + '</div>';
            } else if (tipo === 'evaluaciones') {
                h += '<div class="col-md-6">' + opcionesSelectInforme('informeEvaluador', 'Evaluador', informeOpc.evaluadores, 'Todos') + '</div>';
            } else if (tipo === 'accesos') {
                h += '<div class="col-md-6">' + opcionesSelectInforme('informeAgrupAcc', 'Informe resumido: analizar por', [{valor: 'dia', texto: 'Día de la semana (¿qué día hay más gente?)'}], 'Franja horaria (¿a qué hora hay más gente?)') + '</div>';
            } else if (tipo === 'seguimiento') {
                h += '<div class="col-md-6">' + opcionesSelectInforme('informeTipoSeg', 'Qué cumplimiento', [{valor: 'ENTRENAMIENTO', texto: 'Solo entrenamiento (ejercicios)'}, {valor: 'NUTRICION', texto: 'Solo alimentación (dieta)'}], 'Entrenamiento y alimentación') + '</div>';
            }
            h += '</div>';
            $('#informeFiltrosEspecificos').html(h);
            // Accesos: diseño fijo (sin campos personalizables)
            $('#cardInfCampos, #cardInfOrden').toggle(tipo !== 'accesos');
            if (tipo === 'accesos') {
                $('#informeFechaAyuda').text('Las fechas filtran por la fecha del ingreso del alumno (login con QR). Si las dejás vacías se incluyen todos los ingresos. El resumido marca el horario pico; el detallado lista cada ingreso.');
                return;
            }
            $('#informeEstado').on('change', function () {
                var aVencer = tipo === 'pagos' && $(this).val() === 'A_VENCER';
                $('#informeDiasWrap').toggle(aVencer);
                $('#informeDesde, #informeHasta').prop('disabled', aVencer);
            });

            // Campos disponibles (los pide al servidor: son los reales de la tabla)
            $('#informeCampos').html('<div class="col-12 text-muted">Cargando campos...</div>');
            $.getJSON('InformeServlet', {accion: 'campos', tipo: tipo}, function (res) {
                if (!res || !res.exito) {
                    $('#informeCampos').html('<div class="col-12 text-danger">' + escHtml((res && res.mensaje) || 'No se pudieron cargar los campos') + '</div>');
                    return;
                }
                informeCampos = res.campos;
                $('#informeFechaAyuda').text('Las fechas filtran por: ' + res.ayudaFecha + '. Si las dejás vacías se incluyen todas.');
                var ch = '', orden = '<option value="">Orden habitual</option>', agr = '';
                for (var i = 0; i < informeCampos.length; i++) {
                    var c = informeCampos[i];
                    ch += '<div class="col-md-4 col-sm-6"><div class="custom-control custom-checkbox mb-1">' +
                          '<input type="checkbox" class="custom-control-input chk-campo-informe" id="campoInf_' + i + '" value="' + escHtml(c.key) + '"' + (c.defecto ? ' checked' : '') + '>' +
                          '<label class="custom-control-label" for="campoInf_' + i + '">' + escHtml(c.label) + '</label></div></div>';
                    if (tipo !== 'seguimiento') orden += '<option value="' + escHtml(c.key) + '">' + escHtml(c.label) + '</option>';
                    if (c.agrupable) agr += '<option value="' + escHtml(c.key) + '">' + escHtml(c.label) + '</option>';
                }
                $('#informeCampos').html(ch);
                $('#informeOrden').html(orden).prop('disabled', tipo === 'seguimiento');
                $('#informeAgrupar').html(agr || '<option value="">(no aplica)</option>');
            }).fail(function () {
                $('#informeCampos').html('<div class="col-12 text-danger">No se pudieron cargar los campos.</div>');
            });
        }

        function marcarCamposInforme(modo) {
            $('.chk-campo-informe').each(function (i) {
                if (modo === 'todos') $(this).prop('checked', true);
                else if (modo === 'ninguno') $(this).prop('checked', false);
                else $(this).prop('checked', !!informeCampos[i].defecto);
            });
        }

        function limpiarFiltrosInforme() {
            $('#informeDesde').val('').prop('disabled', false);
            $('#informeHasta').val('').prop('disabled', false);
            $('#informeAlumno').val('');
            $('#informeOrden').val('');
            $('#informeDir').val('asc');
            $('#informeCalculo').val('');
            cambiarTipoInforme();
        }

        function generarInforme(modo, personalizado) {
            var tipo = $('#informeTipo').val();
            var desde = $('#informeDesde').val();
            var hasta = $('#informeHasta').val();
            var estado = $('#informeEstado').val() || '';
            var aVencer = (tipo === 'pagos' && estado === 'A_VENCER');
            if (!aVencer && desde && hasta && desde > hasta) {
                Swal.fire('Rango inválido', 'La fecha "Desde" no puede ser posterior a "Hasta".', 'warning');
                return;
            }
            var campos = [];
            $('.chk-campo-informe:checked').each(function () { campos.push($(this).val()); });
            if (personalizado && modo === 'detallado' && campos.length === 0) {
                Swal.fire('Elegí campos', 'Tildá al menos un campo para mostrar en el informe.', 'warning');
                return;
            }
            if (personalizado && modo === 'detallado' && campos.length > 14) {
                Swal.fire('Demasiados campos', 'Para que el informe sea legible elegí hasta 14 campos (elegiste ' + campos.length + ').', 'warning');
                return;
            }
            var p = {tipo: tipo, modo: modo};
            if (!aVencer) {
                if (desde) p.desde = desde;
                if (hasta) p.hasta = hasta;
            }
            if (tipo === 'accesos') personalizado = false;
            if (personalizado) p.informe = 'personalizado';
            if (personalizado && campos.length) p.campos = campos.join(',');
            if ($('#informeAlumno').val()) p.alumno = $('#informeAlumno').val();
            if (estado) p.estado = estado;
            if (aVencer) p.dias = $('#informeDias').val();
            if ($('#informeObjetivo').val()) p.objetivo = $('#informeObjetivo').val();
            if ($('#informeNivel').val()) p.nivel = $('#informeNivel').val();
            if ($('#informeEvaluador').val()) p.evaluador = $('#informeEvaluador').val();
            if ($('#informeTipoSeg').val()) p.tipoSeg = $('#informeTipoSeg').val();
            if (personalizado && modo === 'detallado' && $('#informeOrden').val()) { p.orden = $('#informeOrden').val(); p.dir = $('#informeDir').val(); }
            if (personalizado && modo === 'resumido') {
                if ($('#informeAgrupar').val()) p.agrupar = $('#informeAgrupar').val();
                if ($('#informeCalculo').val()) p.calculo = $('#informeCalculo').val();
            }
            if (tipo === 'accesos' && modo === 'resumido' && $('#informeAgrupAcc').val() === 'dia') p.agrupar = 'dia';
            window.open('InformeServlet?' + $.param(p), '_blank');
        }

        // SECCIÓN DE PAGOS
        function cargarPagos(data) {
            var rows = '';
            for (var i = 0; i < data.length; i++) {
                rows += '<tr>' +
                        '<td class="text-center">' + data[i].idPago + '</td>' +
                        '<td><strong>' + (data[i].nombreAlumno || '-') + '</strong><br><small class="text-muted">ID: ' + data[i].idAlumno + '</small></td>' +
                        '<td>' + (data[i].nombreConcepto || '-') + '</td>' +
                        '<td class="text-end">' + formatCurrency(data[i].monto) + '</td>' +
                        '<td class="text-center">' + (data[i].fechaPago || '-') + '</td>' +
                        '<td class="text-center"><span class="badge ' + (data[i].estado === 'PAGADO' ? 'badge-success' : (data[i].estado === 'VENCIDO' ? 'badge-danger' : 'badge-warning')) + '">' + (data[i].estado || 'PENDIENTE') + '</span></td>' +
                        '<td class="table-actions text-center">' +
                        '<button class="btn btn-sm btn-info" onclick="abrirEditarPago(' + data[i].idPago + ')"><i class="fas fa-edit"></i></button> ' +
                        '<button class="btn btn-sm btn-danger" onclick="eliminarPago(' + data[i].idPago + ')"><i class="fas fa-trash"></i></button>' +
                        '</td></tr>';
            }
            var html = '<div class="content-header"><div class="container-fluid"><h1>Pagos</h1></div></div>';
            html += '<div class="content"><div class="container-fluid">';
            html += '<div class="card"><div class="card-header"><h3>Lista de Pagos</h3><button class="btn btn-primary btn-sm float-right" onclick="abrirNuevoPago()"><i class="fas fa-plus"></i> Nuevo Pago</button></div>';
            html += '<div class="card-body"><div class="table-responsive"><table class="table table-bordered table-striped"><thead><tr><th>ID</th><th>Alumno</th><th>Concepto</th><th>Monto</th><th>Fecha</th><th>Estado</th><th>Acciones</th></tr></thead><tbody>' + (rows || '<tr><td colspan="7" class="text-center">No hay pagos</td></tr>') + '</tbody></table></div></div></div>';
            html += '</div></div>';
            $('#main-content').html(html);
        }

        function abrirNuevoPago() {
            currentEndpoint = 'pagos';
            currentId = null;
            $('#modalCRUDTitle').text('Nuevo Pago');
            $.ajax({
                url: 'PagoServlet?action=cargar-datos',
                dataType: 'json',
                success: function (data) {
                    var selectAlumnos = '<select class="form-control" id="idAlumno">';
                    for (var i = 0; i < data.alumnos.length; i++) {
                        selectAlumnos += '<option value="' + data.alumnos[i].idAlumno + '">' + (data.alumnos[i].nombre || '') + ' ' + (data.alumnos[i].apellido || '') + '</option>';
                    }
                    selectAlumnos += '</select>';
                    var selectConceptos = '<select class="form-control" id="idConcepto">';
                    for (var i = 0; i < data.conceptos.length; i++) {
                        selectConceptos += '<option value="' + data.conceptos[i].idConcepto + '" data-precio="' + data.conceptos[i].precio + '">' + (data.conceptos[i].nombre || '') + ' - ' + formatCurrency(data.conceptos[i].precio) + '</option>';
                    }
                    selectConceptos += '</select>';
                    var today = new Date().toISOString().split('T')[0];
                    var html = '<div class="row">';
                    html += '<div class="col-md-6"><div class="form-group"><label>Alumno *</label>' + selectAlumnos + '</div></div>';
                    html += '<div class="col-md-6"><div class="form-group"><label>Concepto *</label>' + selectConceptos + '</div></div>';
                    html += '<div class="col-md-6"><div class="form-group"><label>Monto (₲)</label><input type="number" class="form-control field-readonly" id="monto" step="1000" readonly></div></div>';
                    html += '<div class="col-md-6"><div class="form-group"><label>Fecha Pago</label><input type="date" class="form-control" id="fechaPago" value="' + today + '"></div></div>';
                    html += '<div class="col-md-6"><div class="form-group"><label>Fecha Vencimiento</label><input type="date" class="form-control" id="fechaVencimiento"></div></div>';
                    html += '<div class="col-md-6"><div class="form-group"><label>Método de Pago</label><select class="form-control" id="metodoPago"><option value="EFECTIVO">Efectivo</option><option value="TARJETA">Tarjeta</option><option value="TRANSFERENCIA">Transferencia</option></select></div></div>';
                    html += '<div class="col-md-6"><div class="form-group"><label>Estado</label><select class="form-control" id="estado"><option value="PAGADO">Pagado</option><option value="PENDIENTE">Pendiente</option><option value="VENCIDO">Vencido</option></select></div></div>';
                    html += '<div class="col-md-12"><div class="form-group"><label>Observaciones</label><textarea class="form-control" id="observaciones" rows="2"></textarea></div></div>';
                    html += '</div>';
                    $('#modalCRUDBody').html(html);
                    $('#idConcepto').off('change').on('change', function () {
                        var selected = $(this).find('option:selected');
                        var precio = selected.data('precio');
                        if (precio)
                            $('#monto').val(precio);
                    });
                    $('#idConcepto').trigger('change');
                    $('#modalCRUD').modal('show');
                }
            });
        }

        function abrirEditarPago(id) {
            currentEndpoint = 'pagos';
            currentId = id;
            $('#modalCRUDTitle').text('Editar Pago');
            $.ajax({
                url: 'PagoServlet?action=buscar&id=' + id,
                dataType: 'json',
                success: function (data) {
                    var html = '<div class="row">';
                    html += '<input type="hidden" id="idAlumno" value="' + data.idAlumno + '">';
                    html += '<input type="hidden" id="idConcepto" value="' + data.idConcepto + '">';
                    html += '<div class="col-md-6"><div class="form-group"><label>Alumno</label><input type="text" class="form-control field-disabled" value="' + (data.nombreAlumno || '') + '" disabled></div></div>';
                    html += '<div class="col-md-6"><div class="form-group"><label>Concepto</label><input type="text" class="form-control field-disabled" value="' + (data.nombreConcepto || '') + '" disabled></div></div>';
                    html += '<div class="col-md-6"><div class="form-group"><label>Monto (₲)</label><input type="number" class="form-control" id="monto" value="' + (data.monto || '') + '" step="1000"></div></div>';
                    html += '<div class="col-md-6"><div class="form-group"><label>Fecha Pago</label><input type="date" class="form-control" id="fechaPago" value="' + (data.fechaPago || '') + '"></div></div>';
                    html += '<div class="col-md-6"><div class="form-group"><label>Fecha Vencimiento</label><input type="date" class="form-control" id="fechaVencimiento" value="' + (data.fechaVencimiento || '') + '"></div></div>';
                    html += '<div class="col-md-6"><div class="form-group"><label>Método de Pago</label><select class="form-control" id="metodoPago"><option value="EFECTIVO" ' + (data.metodoPago === 'EFECTIVO' ? 'selected' : '') + '>Efectivo</option><option value="TARJETA" ' + (data.metodoPago === 'TARJETA' ? 'selected' : '') + '>Tarjeta</option><option value="TRANSFERENCIA" ' + (data.metodoPago === 'TRANSFERENCIA' ? 'selected' : '') + '>Transferencia</option></select></div></div>';
                    html += '<div class="col-md-6"><div class="form-group"><label>Estado</label><select class="form-control" id="estado"><option value="PAGADO" ' + (data.estado === 'PAGADO' ? 'selected' : '') + '>Pagado</option><option value="PENDIENTE" ' + (data.estado === 'PENDIENTE' ? 'selected' : '') + '>Pendiente</option><option value="VENCIDO" ' + (data.estado === 'VENCIDO' ? 'selected' : '') + '>Vencido</option></select></div></div>';
                    html += '<div class="col-md-12"><div class="form-group"><label>Observaciones</label><textarea class="form-control" id="observaciones" rows="2">' + (data.observaciones || '') + '</textarea></div></div>';
                    html += '</div>';
                    $('#modalCRUDBody').html(html);
                    $('#modalCRUD').modal('show');
                }
            });
        }

        function eliminarPago(id) {
            Swal.fire({
                title: '¿Eliminar?', text: '¿Estás seguro de eliminar este pago?', icon: 'warning',
                showCancelButton: true, confirmButtonColor: '#d33', confirmButtonText: 'Sí, eliminar', cancelButtonText: 'Cancelar'
            }).then((result) => {
                if (result.isConfirmed) {
                    $.ajax({
                        url: 'PagoServlet?action=eliminar&id=' + id,
                        dataType: 'json',
                        success: function (response) {
                            if (response.success) {
                                Swal.fire('Eliminado', '', 'success');
                                cargarSeccion('pagos');
                            } else {
                                Swal.fire('Error', 'No se pudo eliminar', 'error');
                            }
                        },
                        error: function () {
                            Swal.fire('Error', 'Error al eliminar', 'error');
                        }
                    });
                }
            });
        }

        // CRUD MODAL GENERAL
        function abrirNuevo(endpoint, titulo) {
            currentEndpoint = endpoint;
            currentId = null;
            $('#modalCRUDTitle').text('Nuevo ' + titulo);
            if (endpoint === 'alumnos') {
                var html = '<div class="row">';
                html += '<div class="col-md-6"><div class="form-group"><label>Nombre *</label><input type="text" class="form-control" id="nombre" placeholder="Nombre"></div></div>';
                html += '<div class="col-md-6"><div class="form-group"><label>Apellido</label><input type="text" class="form-control" id="apellido" placeholder="Apellido"></div></div>';
                html += '<div class="col-md-6"><div class="form-group"><label>Documento</label><input type="text" class="form-control" id="documento" placeholder="Nro. de documento"></div></div>';
                html += '<div class="col-md-6"><div class="form-group"><label>Fecha de Nacimiento</label><input type="date" class="form-control" id="fechaNacimiento"></div></div>';
                html += '<div class="col-md-6"><div class="form-group"><label>Email</label><input type="email" class="form-control" id="email" placeholder="correo@ejemplo.com"></div></div>';
                html += '<div class="col-md-6"><div class="form-group"><label>Teléfono</label><input type="text" class="form-control" id="telefono" placeholder="0981 000 000"></div></div>';
                html += '<div class="col-md-12"><div class="form-group"><label>Dirección</label><input type="text" class="form-control" id="direccion" placeholder="Dirección completa"></div></div>';
                html += '<div class="col-md-6"><div class="form-group"><label>Contacto de Emergencia</label><input type="text" class="form-control" id="contactoEmergenciaNombre" placeholder="Nombre del contacto"></div></div>';
                html += '<div class="col-md-6"><div class="form-group"><label>Teléfono Emergencia</label><input type="text" class="form-control" id="contactoEmergenciaTelefono" placeholder="0981 000 000"></div></div>';
                html += '<div class="col-md-4"><div class="form-group"><label>Peso (kg)</label><input type="number" step="0.1" class="form-control" id="peso" placeholder="70.5"></div></div>';
                html += '<div class="col-md-4"><div class="form-group"><label>Altura (m)</label><input type="number" step="0.01" class="form-control" id="altura" placeholder="1.75"></div></div>';
                html += '<div class="col-md-4"><div class="form-group"><label>Días Disponibles</label><input type="number" min="1" max="7" class="form-control" id="diasDisponibles" placeholder="3"></div></div>';
                html += '<div class="col-md-6"><div class="form-group"><label>Objetivo</label><select class="form-control" id="objetivo"><option value="">-- Seleccionar --</option><option value="GANAR_MUSCULO">Ganar Músculo</option><option value="BAJAR_PESO">Bajar de Peso</option><option value="MANTENIMIENTO">Mantenimiento</option></select></div></div>';
                html += '<div class="col-md-6"><div class="form-group"><label>Nivel</label><select class="form-control" id="nivel"><option value="">-- Seleccionar --</option><option value="PRINCIPIANTE">Principiante</option><option value="INTERMEDIO">Intermedio</option><option value="AVANZADO">Avanzado</option></select></div></div>';
                html += '<div class="col-md-6"><div class="form-group"><label>Restricciones Médicas</label><textarea class="form-control" id="restriccionesMedicas" rows="2"></textarea></div></div>';
                html += '<div class="col-md-6"><div class="form-group"><label>Restricciones Alimentarias</label><textarea class="form-control" id="restriccionesAlimentarias" rows="2"></textarea></div></div>';
                html += '<div class="col-md-6"><div class="form-group"><label>Fecha de Ingreso *</label><input type="date" class="form-control" id="fechaIngreso" value="' + hoyISO() + '"></div></div>';
                html += '<div class="col-md-6"><div class="form-group"><label>Observaciones</label><textarea class="form-control" id="observaciones" rows="2"></textarea></div></div>';
                html += '</div>';
                $('#modalCRUDBody').html(html);
            } else if (endpoint === 'usuarios') {
                var html = '<div class="row">';
                html += '<div class="col-md-6"><div class="form-group"><label>Usuario *</label><input type="text" class="form-control" id="username"></div></div>';
                html += '<div class="col-md-6"><div class="form-group"><label>Contraseña *</label><input type="password" class="form-control" id="password"></div></div>';
                html += '<div class="col-md-6"><div class="form-group"><label>Nombre</label><input type="text" class="form-control" id="nombre"></div></div>';
                html += '<div class="col-md-6"><div class="form-group"><label>Apellido</label><input type="text" class="form-control" id="apellido"></div></div>';
                html += '<div class="col-md-6"><div class="form-group"><label>Email</label><input type="email" class="form-control" id="email"></div></div>';
                html += '<div class="col-md-6"><div class="form-group"><label>Rol</label><select class="form-control" id="rol"><option value="ADMIN">ADMIN</option><option value="ENTRENADOR">ENTRENADOR</option><option value="RECEPCION">RECEPCION</option></select></div></div></div>';
                $('#modalCRUDBody').html(html);
            }
            $('#modalCRUD').modal('show');
        }

        function abrirEditar(endpoint, titulo, id) {
            currentEndpoint = endpoint;
            currentId = id;
            $('#modalCRUDTitle').text('Editar ' + titulo);
            $.ajax({
                url: endpoint === 'alumnos' ? 'AlumnoServlet?action=buscar&id=' + id : 'UsuarioServlet?action=buscar&id=' + id,
                dataType: 'json',
                success: function (data) {
                    if (endpoint === 'alumnos') {
                        var selGanar = data.objetivo === 'GANAR_MUSCULO' ? 'selected' : '';
                        var selBajar = data.objetivo === 'BAJAR_PESO' ? 'selected' : '';
                        var selMant = data.objetivo === 'MANTENIMIENTO' ? 'selected' : '';
                        var selPrinc = data.nivel === 'PRINCIPIANTE' ? 'selected' : '';
                        var selInter = data.nivel === 'INTERMEDIO' ? 'selected' : '';
                        var selAvanz = data.nivel === 'AVANZADO' ? 'selected' : '';
                        var html = '<div class="row">';
                        html += '<div class="col-md-6"><div class="form-group"><label>Nombre *</label><input type="text" class="form-control" id="nombre" value="' + (data.nombre || '') + '"></div></div>';
                        html += '<div class="col-md-6"><div class="form-group"><label>Apellido</label><input type="text" class="form-control" id="apellido" value="' + (data.apellido || '') + '"></div></div>';
                        html += '<div class="col-md-6"><div class="form-group"><label>Documento</label><input type="text" class="form-control" id="documento" value="' + (data.documento || '') + '"></div></div>';
                        html += '<div class="col-md-6"><div class="form-group"><label>Fecha de Nacimiento</label><input type="date" class="form-control" id="fechaNacimiento" value="' + (data.fechaNacimiento || '') + '"></div></div>';
                        html += '<div class="col-md-6"><div class="form-group"><label>Email</label><input type="email" class="form-control" id="email" value="' + (data.email || '') + '"></div></div>';
                        html += '<div class="col-md-6"><div class="form-group"><label>Teléfono</label><input type="text" class="form-control" id="telefono" value="' + (data.telefono || '') + '"></div></div>';
                        html += '<div class="col-md-12"><div class="form-group"><label>Dirección</label><input type="text" class="form-control" id="direccion" value="' + (data.direccion || '') + '"></div></div>';
                        html += '<div class="col-md-6"><div class="form-group"><label>Contacto de Emergencia</label><input type="text" class="form-control" id="contactoEmergenciaNombre" value="' + (data.contactoEmergenciaNombre || '') + '"></div></div>';
                        html += '<div class="col-md-6"><div class="form-group"><label>Teléfono Emergencia</label><input type="text" class="form-control" id="contactoEmergenciaTelefono" value="' + (data.contactoEmergenciaTelefono || '') + '"></div></div>';
                        html += '<div class="col-md-4"><div class="form-group"><label>Peso (kg)</label><input type="number" step="0.1" class="form-control" id="peso" value="' + (data.peso || '') + '"></div></div>';
                        html += '<div class="col-md-4"><div class="form-group"><label>Altura (m)</label><input type="number" step="0.01" class="form-control" id="altura" value="' + (data.altura || '') + '"></div></div>';
                        html += '<div class="col-md-4"><div class="form-group"><label>Días Disponibles</label><input type="number" min="1" max="7" class="form-control" id="diasDisponibles" value="' + (data.diasDisponibles || '') + '"></div></div>';
                        html += '<div class="col-md-6"><div class="form-group"><label>Objetivo</label><select class="form-control" id="objetivo"><option value="">-- Seleccionar --</option><option value="GANAR_MUSCULO" ' + selGanar + '>Ganar Músculo</option><option value="BAJAR_PESO" ' + selBajar + '>Bajar de Peso</option><option value="MANTENIMIENTO" ' + selMant + '>Mantenimiento</option></select></div></div>';
                        html += '<div class="col-md-6"><div class="form-group"><label>Nivel</label><select class="form-control" id="nivel"><option value="">-- Seleccionar --</option><option value="PRINCIPIANTE" ' + selPrinc + '>Principiante</option><option value="INTERMEDIO" ' + selInter + '>Intermedio</option><option value="AVANZADO" ' + selAvanz + '>Avanzado</option></select></div></div>';
                        html += '<div class="col-md-6"><div class="form-group"><label>Restricciones Médicas</label><textarea class="form-control" id="restriccionesMedicas" rows="2">' + (data.restriccionesMedicas || '') + '</textarea></div></div>';
                        html += '<div class="col-md-6"><div class="form-group"><label>Restricciones Alimentarias</label><textarea class="form-control" id="restriccionesAlimentarias" rows="2">' + (data.restriccionesAlimentarias || '') + '</textarea></div></div>';
                        html += '<div class="col-md-6"><div class="form-group"><label>Fecha de Ingreso *</label><input type="date" class="form-control" id="fechaIngreso" value="' + (data.fechaIngreso || hoyISO()) + '"></div></div>';
                        html += '<div class="col-md-6"><div class="form-group"><label>Observaciones</label><textarea class="form-control" id="observaciones" rows="2">' + (data.observaciones || '') + '</textarea></div></div>';
                        html += '</div>';
                        $('#modalCRUDBody').html(html);
                    } else if (endpoint === 'usuarios') {
                        var selectedAdmin = (data.rol === 'ADMIN') ? 'selected' : '';
                        var selectedEntr = (data.rol === 'ENTRENADOR') ? 'selected' : '';
                        var selectedRecep = (data.rol === 'RECEPCION') ? 'selected' : '';
                        var selectedAct = (data.activo === true) ? 'selected' : '';
                        var selectedInact = (data.activo === false) ? 'selected' : '';
                        var html = '<div class="row">';
                        html += '<div class="col-md-6"><div class="form-group"><label>Usuario *</label><input type="text" class="form-control" id="username" value="' + (data.username || '') + '"></div></div>';
                        html += '<div class="col-md-6"><div class="form-group"><label>Contraseña (vacío = no cambiar)</label><input type="password" class="form-control" id="password"></div></div>';
                        html += '<div class="col-md-6"><div class="form-group"><label>Nombre</label><input type="text" class="form-control" id="nombre" value="' + (data.nombre || '') + '"></div></div>';
                        html += '<div class="col-md-6"><div class="form-group"><label>Apellido</label><input type="text" class="form-control" id="apellido" value="' + (data.apellido || '') + '"></div></div>';
                        html += '<div class="col-md-6"><div class="form-group"><label>Email</label><input type="email" class="form-control" id="email" value="' + (data.email || '') + '"></div></div>';
                        html += '<div class="col-md-6"><div class="form-group"><label>Rol</label><select class="form-control" id="rol"><option value="ADMIN" ' + selectedAdmin + '>ADMIN</option><option value="ENTRENADOR" ' + selectedEntr + '>ENTRENADOR</option><option value="RECEPCION" ' + selectedRecep + '>RECEPCION</option></select></div></div>';
                        html += '<div class="col-md-6"><div class="form-group"><label>Estado</label><select class="form-control" id="activo"><option value="true" ' + selectedAct + '>Activo</option><option value="false" ' + selectedInact + '>Inactivo</option></select></div></div></div>';
                        $('#modalCRUDBody').html(html);
                    }
                    $('#modalCRUD').modal('show');
                }
            });
        }

        function eliminarRegistro(endpoint, id, nombre) {
            Swal.fire({
                title: '¿Eliminar?', text: '¿Estás seguro de eliminar a ' + nombre + '?', icon: 'warning',
                showCancelButton: true, confirmButtonColor: '#d33', confirmButtonText: 'Sí, eliminar', cancelButtonText: 'Cancelar'
            }).then((result) => {
                if (result.isConfirmed) {
                    $.ajax({
                        url: (endpoint === 'alumnos' ? 'AlumnoServlet?action=eliminar&id=' : 'UsuarioServlet?action=eliminar&id=') + id,
                        dataType: 'json',
                        success: function (response) {
                            if (response.success) {
                                Swal.fire('Eliminado', '', 'success');
                                cargarSeccion(endpoint === 'alumnos' ? 'alumnos' : 'usuarios');
                            } else {
                                Swal.fire('Error', 'No se pudo eliminar', 'error');
                            }
                        },
                        error: function () {
                            Swal.fire('Error', 'Error al eliminar', 'error');
                        }
                    });
                }
            });
        }

        $(document).ready(function () {
            cargarDashboard();
        });

        // Al volver con el botón "Atrás/Adelante" del navegador, algunos
        // navegadores restauran la página desde el bfcache (memoria) en vez
        // de recargarla — en ese caso, $(document).ready() no se vuelve a
        // disparar y el spinner de carga queda congelado en pantalla.
        // Este listener detecta esa restauración y fuerza recargar el
        // dashboard para que el contenido real reemplace al spinner.
        window.addEventListener('pageshow', function (event) {
            if (event.persisted) {
                cargarDashboard();
            }
        });
        </script>
    </body>
</html>
