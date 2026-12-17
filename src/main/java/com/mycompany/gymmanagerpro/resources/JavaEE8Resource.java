package com.mycompany.gymmanagerpro.resources;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Recurso REST para pruebas de conectividad y monitoreo
 * 
 * @author GymManagerPro Team
 */
@Path("javaee8")
public class JavaEE8Resource {
    
    private static final Logger LOGGER = Logger.getLogger(JavaEE8Resource.class.getName());
    
    /**
     * Endpoint básico de prueba
     * URL: /api/javaee8
     */
    @GET
    @Produces(MediaType.TEXT_PLAIN)
    public Response ping() {
        LOGGER.info("Ping endpoint llamado");
        return Response
                .ok("ping")
                .build();
    }
    
    /**
     * Endpoint de health check
     * URL: /api/javaee8/health
     */
    @GET
    @Path("/health")
    @Produces(MediaType.APPLICATION_JSON)
    public Response healthCheck() {
        LOGGER.info("Health check endpoint llamado");
        
        Map<String, Object> healthStatus = new HashMap<>();
        healthStatus.put("status", "UP");
        healthStatus.put("timestamp", Instant.now().toString());
        healthStatus.put("service", "GymManagerPro");
        healthStatus.put("version", "1.0");
        
        return Response
                .ok(healthStatus)
                .build();
    }
    
    /**
     * Endpoint con información del servicio
     * URL: /api/javaee8/info
     */
    @GET
    @Path("/info")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getServiceInfo() {
        LOGGER.info("Info endpoint llamado");
        
        Map<String, Object> serviceInfo = new HashMap<>();
        serviceInfo.put("name", "GymManagerPro");
        serviceInfo.put("version", "1.0.0");
        serviceInfo.put("description", "Sistema de gestion para gimnasios");
        serviceInfo.put("javaVersion", System.getProperty("java.version"));
        serviceInfo.put("osName", System.getProperty("os.name"));
        serviceInfo.put("availableProcessors", Runtime.getRuntime().availableProcessors());
        serviceInfo.put("freeMemory", Runtime.getRuntime().freeMemory());
        serviceInfo.put("totalMemory", Runtime.getRuntime().totalMemory());
        
        return Response
                .ok(serviceInfo)
                .build();
    }
}