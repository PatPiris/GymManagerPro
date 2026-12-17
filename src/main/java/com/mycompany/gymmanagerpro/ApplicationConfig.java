package com.mycompany.gymmanagerpro;

import javax.ws.rs.ApplicationPath;
import javax.ws.rs.core.Application;

@ApplicationPath("/api")
public class ApplicationConfig extends Application {
    // Vacío intencionalmente - JAX-RS escaneará automáticamente las anotaciones
}


