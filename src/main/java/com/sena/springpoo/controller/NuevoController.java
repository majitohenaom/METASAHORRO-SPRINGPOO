package com.sena.springpoo.controller;


import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.sql.SQLException;
import java.util.*;

/**
 * Controlador REST y Web para la gestión de Productos y vistas asociadas al "Nuevo" panel.
 * <p>
 *     Este controlador cumple dos funciones dentro de Springpoo:
 *  * mostrar vistas Thymeleaf como {@code prueba.html} y {@code formulario.html},
 *  * y exponer endpoints REST para consultar, crear, actualizar y eliminar productos.
 *  * </p>
 *  * <p>
 *  * No ejecuta SQL directamente; delega la persistencia a {@link ProductoRepository},
 *  * que trabaja con JdbcTemplate sobre la tabla {@code productos}.
 * ╔══════════════════════════════════════════════════════════════╗
 *  NuevoController
 * ╠══════════════════════════════════════════════════════════════╣
 *  GET    /nuevo/productos      @RequestParam
 *  GET    /nuevo/productos/{id} @PathVariable
 *  POST   /nuevo/productos      @RequestBody
 *  PUT    /nuevo/productos/{id} @ModelAttribute
 *  DELETE /nuevo/productos/{id} @PathVariable
 * ╠══════════════════════════════════════════════════════════════╣
 *  Errores HTTP manejados:
 *  200 OK           → operación exitosa
 *  201 Created      → producto creado
 *  400 Bad Request  → datos inválidos
 *  404 Not Found    → ID no existe
 *  500 Server Error → base de datos apagada u otro error
 * ╚══════════════════════════════════════════════════════════════╝
 * </p>
 */
@Controller // Registra esta clase como controlador Spring MVC; puede retornar vistas o respuestas JSON si el método usa @ResponseBody.
@CrossOrigin(origins = "*") // Permite peticiones desde cualquier origen; útil para pruebas con frontend, aunque en producción se recomienda restringirlo.
public class NuevoController { // Declara la clase pública NuevoController; Spring la detecta como bean durante el arranque.

    // ── Logger ────────────────────────────────────────────────────
    private static final Logger log = LogManager.getLogger(NuevoController.class); // Crea un logger estático para registrar acciones de este controlador.



    /**

     // ──────────────────────────────────────────────────────────────
    //  DTO interno para recibir datos de productos desde JSON o formularios
     * <p>
     * DTO significa Data Transfer Object. Esta clase no representa directamente
     * una tabla, sino los datos que llegan desde una petición HTTP.
     * </p>
    // ──────────────────────────────────────────────────────────────
     */

    static class ProductoRequest { // Clase interna estática usada para transportar nombre, precio y categoría desde el cliente.
        private String nombre; // Variable String; almacena el nombre del producto recibido en la petición.
        private Double precio; // Variable Double; almacena el precio del producto y permite decimales
        private String categoria; // Variable String; almacena la categoría del producto.

        public ProductoRequest() {} // Constructor vacío; Spring lo necesita para crear el objeto antes de llenar sus campos
        public String getNombre()            { return nombre; } // Retorna el valor actual de nombre; puede retornar null si no llegó en la petición.
        public void   setNombre(String n)    { this.nombre = n; } // Recibe un String y lo asigna a nombre; no retorna nada porque es void.
        public Double getPrecio()            { return precio; } // Retorna el precio actual; puede retornar null si no llegó en la petición.
        public void   setPrecio(Double p)    { this.precio = p; } // Recibe un Double y lo asigna a precio; no retorna nada.
        public String getCategoria()         { return categoria; } // Retorna la categoría actual; puede retornar null si no llegó.
        public void   setCategoria(String c) { this.categoria = c; } // Recibe un String y lo asigna a categoria; no retorna nada.
    }

    /**
    // ──────────────────────────────────────────────────────────────
    //  Utilidad: idioma desde header Accept-Language: Detecta el idioma solicitado por el cliente.
     * @param lang valor de la cabecera Accept-Language.
     * @return "en" si el idioma empieza por en; en cualquier otro caso retorna "es".
    // ──────────────────────────────────────────────────────────────
     */

    private String idioma(String lang) { // Métdo privado auxiliar; recibe el idioma del navegador.
        return (lang != null && lang.toLowerCase().startsWith("en")) ? "en" : "es"; // Retorna "en" para inglés o "es" para español.
    }

    /**
     * Selecciona un mensaje según el idioma.
     *
     * @param es texto en español.
     * @param en texto en inglés.
     * @param lang idioma normalizado.
     * @return el texto en inglés si lang es "en"; de lo contrario retorna el texto en español.
     */

    private String msg(String es, String en, String lang) { // Métdo privado auxiliar para mensajes bilingües.
        return "en".equals(lang) ? en : es; // Retorna el mensaje en inglés o español según corresponda.
    }




    /**
     * Construye un cuerpo JSON estándar para errores.
     *
     * // ──────────────────────────────────────────────────────────────
     *     //  Utilidad: construir respuesta de error estándar
     *     // ──────────────────────────────────────────────────────────────
     *
     * @param status estado HTTP del error.
     * @param mensaje mensaje principal.
     * @param detalle explicación adicional.
     * @return Map con timestamp, status, error, mensaje y detalle.
     */


    private Map<String, Object> errorBody(HttpStatus status, String mensaje, String detalle) { // Método privado que retorna un Map para JSON de error.
        Map<String, Object> err = new LinkedHashMap<>(); // Crea un mapa ordenado en memoria para conservar el orden de claves.
        err.put("timestamp", new Date().toString()); // Agrega fecha y hora del error.
        err.put("status", status.value()); // Agrega el código numérico HTTP, por ejemplo 404 o 500.
        err.put("error", status.getReasonPhrase()); // Agrega la frase oficial del estado, como Not Found.
        err.put("mensaje", mensaje); // Agrega el mensaje visible para el usuario.
        err.put("detalle", detalle); // Agrega detalle técnico o recomendación.
        return err; // Retorna el mapa; luego ResponseEntity lo convierte en JSON.
    }

    // ──────────────────────────────────────────────────────────────
    //  Utilidad: detectar si el error es de conexión a MySQL
    // ──────────────────────────────────────────────────────────────

    /**
     * Detecta si una excepción corresponde a base de datos o conexión MySQL.
     *
     * @param e excepción capturada.
     * @return true si parece error JDBC, SQL o conexión; false si es otro tipo de error.
     */

    private boolean esErrorDeBaseDeDatos(Exception e) { // Métdo privado usado para personalizar errores 500 de MySQL.
        Throwable causa = e; // Variable Throwable; empieza con la excepción original.
        while (causa != null) { // Recorre todas las causas internas de la excepción.
            String msg = causa.getMessage(); // Obtiene el mensaje de la causa actual.
            if (msg != null && ( // Valida que el mensaje exista antes de buscar texto.
                    msg.contains("Communications link failure") || // Detecta pérdida de comunicación con MySQL.
                            msg.contains("Connection refused") || // Detecta conexión rechazada.
                            msg.contains("Unable to acquire JDBC") || // Detecta que no se pudo obtener conexión JDBC.
                            msg.contains("could not prepare statement") || // Detecta fallo preparando sentencia SQL.
                            msg.contains("Unable to open JDBC") || // Detecta que no se pudo abrir conexión JDBC.
                            msg.contains("No connection available") || // Detecta falta de conexiones disponibles.
                            msg.contains("Connection is closed") || // Detecta conexión cerrada.
                            causa instanceof SQLException || // Detecta excepción SQL.
                            causa instanceof java.net.ConnectException // Detecta excepción de conexión de red.
            )) return true; // Retorna true si encontró señal de error de base de datos.
            causa = causa.getCause(); // Avanza a la causa interna siguiente.
        }
        return e instanceof DataAccessException; // Retorna true si Spring clasificó el error como acceso a datos.
    }

    // ──────────────────────────────────────────────────────────────
    //  Utilidad: armar respuesta 500
    // ──────────────────────────────────────────────────────────────

    /**
     * Construye una respuesta HTTP 500.
     *
     * @param e excepción capturada.
     * @param idioma idioma normalizado, "es" o "en".
     * @return ResponseEntity con estado 500 y cuerpo JSON.
     */

    private ResponseEntity<Map<String, Object>> error500(Exception e, String idioma) { // Métdo privado que retorna una respuesta JSON de error 500.
        if (esErrorDeBaseDeDatos(e)) { // Verifica si la excepción se relaciona con MySQL o JDBC.
            log.error("❌ Base de datos no disponible — {}", e.getMessage()); // Registra error de base de datos.
            return ResponseEntity // Inicia construcción de ResponseEntity.
                    .status(HttpStatus.INTERNAL_SERVER_ERROR) // Define HTTP 500 Internal Server Error.
                    .body(errorBody( // Define el cuerpo JSON usando errorBody.
                            HttpStatus.INTERNAL_SERVER_ERROR, // Estado incluido dentro del JSON.
                            msg("⚠ Base de datos no disponible",
                                    "⚠ Database not available", idioma), // Mensaje según idioma.
                            msg("MySQL está apagado o no se puede conectar. " +
                                            "Inicia MySQL en XAMPP e intenta de nuevo.",
                                    "MySQL is off or unreachable. " +
                                            "Start MySQL in XAMPP and try again.", idioma) // Detalle según idioma.
                    )); // Retorna ResponseEntity 500 con JSON.
        }
        log.error("❌ Error interno del servidor — {}", e.getMessage(), e); // Registra error interno con traza completa.
        return ResponseEntity // Inicia construcción de respuesta.
                .status(HttpStatus.INTERNAL_SERVER_ERROR) // Define HTTP 500.
                .body(errorBody( // Crea cuerpo JSON.
                        HttpStatus.INTERNAL_SERVER_ERROR, // Estado incluido en el cuerpo.
                        msg("Error interno del servidor",
                                "Internal server error", idioma),
                        e.getMessage() != null ? e.getMessage() : "Unknown error" // Retorna detalle de excepción o texto por defecto.
                )); // Retorna ResponseEntity con error 500.
    }

    // ══════════════════════════════════════════════════════════════
    //  VISTAS THYMELEAF
    // ══════════════════════════════════════════════════════════════

    /**
     * Muestra la vista principal del panel nuevo.
     *
     * @param model modelo usado para enviar datos a Thymeleaf.
     * @return el nombre de la plantilla {@code prueba.html}.
     */
    @GetMapping("/nuevo/prueba") // Mapea peticiones GET a /nuevo/prueba.
    public String mostrarProductos(Model model) { // Método público; recibe Model y retorna String con nombre de vista.
        log.info("Vista solicitada: /nuevo/prueba (Usuarios SENA GDF)"); // Registra que se solicitó la vista.
        model.addAttribute("imagenUrl",
                "https://images.unsplash.com/photo-1522071820081-009f0129c71c?w=800&q=80"); // Envía a la vista una URL de imagen.
        model.addAttribute("imagenTitulo", "SENA GDF"); // Envía a la vista el título de imagen.
        return "prueba"; // Retorna "prueba"; Spring renderiza templates/prueba.html.
    }

    // Endpoints de Producto eliminados por refactorización a Metas de Ahorro.
}