<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%
    response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);
%>
<!DOCTYPE html>
<html>
    <head>
        <script src="<%= request.getContextPath() %>/dist/js/gym-ui.js" data-licencia="no"></script>
        <meta charset="UTF-8">
        <title>GymManagerPro | Iniciar sesión</title>
        <link rel="icon" type="image/png" href="<%= request.getContextPath() %>/imagenes/favicon.png">
        <link href="<%= request.getContextPath() %>/libs/bootstrap-icons/font/bootstrap-icons.min.css" rel="stylesheet">
        <link href="<%= request.getContextPath() %>/libs/bootstrap-5.1.3/css/bootstrap.min.css" rel="stylesheet">
        <style>
            /* Fondo general de la página de Login */
            body {
                background-color: #11141a !important; /* El fondo oscuro profundo del Dashboard */
                color: #ffffff !important;
                display: flex;
                align-items: center;
                justify-content: center;
                height: 100vh;
                margin: 0;
            }

            /* Contenedor o Tarjeta de Login */
            .login-box, .card, .login-card-body {
                background-color: #1a1d24 !important; /* El gris oscuro de tus cards */
                border: 1px solid #2d323f !important;
                border-radius: 8px !important;
                box-shadow: 0 4px 15px rgba(0, 0, 0, 0.5) !important;
            }

            /* Cabecera Azul actual -> Pasarla a la estética oscura o verde */
            .card-header, .login-header, [style*="background-color: #007bff"], [style*="background-color:#007bff"] {
                background: linear-gradient(135deg, #1e3c72, #11141a) !important; /* Un degradado sutil elegante */
                border-bottom: 2px solid #00e676 !important; /* Línea neón inferior */
                color: #ffffff !important;
            }

            /* Forzar que las etiquetas (Usuario y Contraseña) se lean perfectas */
            label, .form-group label {
                color: #e2e8f0 !important;
                font-weight: 500 !important;
            }

            /* Estilizar los campos de texto */
            .form-control {
                background-color: #252a34 !important;
                border: 1px solid #3f4756 !important;
                color: #ffffff !important;
            }

            /* Efecto al hacer clic para escribir (Focus) */
            .form-control:focus {
                background-color: #252a34 !important;
                color: #ffffff !important;
                border-color: #00e676 !important; /* Destello verde eléctrico */
                box-shadow: 0 0 0 0.2rem rgba(0, 230, 118, 0.25) !important;
            }

            /* El botón de ingresar estilo Cyber-Fitness */
            .btn-primary, button[type="submit"], .btn-block {
                background-color: #00e676 !important; /* Verde Neón */
                border-color: #00e676 !important;
                color: #11141a !important; /* Texto oscuro para legibilidad */
                font-weight: bold !important;
                transition: all 0.3s ease !important;
            }

            /* Efecto cuando pasas el mouse por encima del botón */
            .btn-primary:hover, button[type="submit"]:hover {
                background-color: #00b555 !important;
                border-color: #00b555 !important;
                box-shadow: 0 0 10px rgba(0, 230, 118, 0.5) !important;
            }

            /* Nombre del sistema resaltado, con el estilo del logo */
            .marca-login {
                display: inline-flex;
                align-items: center;
                gap: .5rem;
                margin: 0;
                font-size: 1.35rem;
            }
            .marca-nombre {
                display: inline-flex;
                align-items: center;
                gap: .45rem;
                padding: .35rem .5rem .35rem 1rem;
                border-radius: 999px;
                background: #0d1117 !important;
                border: 2px solid #00e676;
                box-shadow: 0 0 12px rgba(0, 230, 118, 0.45);
                color: #ffffff !important;
                font-weight: 800;
                letter-spacing: .3px;
            }
            .marca-pro { color: #00e676 !important; }
            .marca-ia {
                padding: .1rem .65rem;
                border-radius: 999px;
                background: #00e676 !important;
                color: #0d1117 !important;
                font-weight: 800;
                font-size: 1rem;
            }

            /* Logo sobre el formulario */
            .login-logo {
                display: block;
                margin: 0 auto 1rem auto;
                width: 110px;
                height: 110px;
                object-fit: contain;
            }

            /* Separador "o" entre el login normal y el acceso QR */
            .separador-qr {
                display: flex;
                align-items: center;
                text-align: center;
                color: #6b7280 !important;
                margin: 1.25rem 0;
                font-size: 0.85rem;
            }
            .separador-qr::before,
            .separador-qr::after {
                content: '';
                flex: 1;
                border-bottom: 1px solid #2d323f;
            }
            .separador-qr:not(:empty)::before { margin-right: .75em; }
            .separador-qr:not(:empty)::after { margin-left: .75em; }

            /* Botón "Soy alumno" — outline verde neón, distinto del botón sólido de Ingresar */
            .btn-alumno-qr {
                background-color: transparent !important;
                border: 1px solid #00e676 !important;
                color: #00e676 !important;
                font-weight: bold !important;
                transition: all 0.3s ease !important;
            }
            .btn-alumno-qr:hover {
                background-color: rgba(0, 230, 118, 0.12) !important;
                color: #00e676 !important;
                box-shadow: 0 0 10px rgba(0, 230, 118, 0.35) !important;
            }
        </style>
    </head>
    <body>
        <div class="container mt-5">
            <div class="row justify-content-center">
                <div class="col-md-4">
                    <div class="card">
                        <div class="card-header bg-primary text-white text-center">
                            <img src="<%= request.getContextPath() %>/imagenes/logo_transparente.png" alt="GymManagerPro IA" class="login-logo">
                            <h3 class="marca-login">
                                <span class="marca-nombre"><span>GymManager<span class="marca-pro">Pro</span></span><span class="marca-ia">IA</span></span>
                            </h3>
                        </div>
                        <div class="card-body">
                            <form action="LoginServlet" method="post">
                                <div class="mb-3">
                                    <label>Usuario</label>
                                    <input type="text" name="username" class="form-control" required>
                                </div>
                                <div class="mb-3">
                                    <label>Contraseña</label>
                                    <input type="password" name="password" class="form-control" required>
                                </div>
                                <button type="submit" class="btn btn-primary w-100">Ingresar</button>
                            </form>
                            <%
                                String error = request.getParameter("error");
                                if (error != null) {
                                    out.println("<div class='alert alert-danger mt-3'>Usuario o contraseña incorrectos</div>");
                                }
                            %>

                            <div class="separador-qr">o</div>

                            <a href="login-qr.jsp" class="btn btn-alumno-qr w-100">
                                <i class="bi bi-qr-code-scan"></i> Soy alumno, ingresar con QR
                            </a>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </body>
</html>
