package com.sena.springpoo.controller;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LogManager.getLogger(GlobalExceptionHandler.class);

    /** 400 — argumentos inválidos (desde servicios) */
    @ExceptionHandler(IllegalArgumentException.class)
    public Object handleIllegalArgument(IllegalArgumentException ex,
                                        jakarta.servlet.http.HttpServletRequest request) {
        log.warn("IllegalArgumentException: {} — URI={}", ex.getMessage(), request.getRequestURI());
        if (isApiRequest(request)) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("timestamp", new Date().toString());
            body.put("status", 400);
            body.put("error", "Bad Request");
            body.put("mensaje", ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
        }
        ModelAndView mav = new ModelAndView("error");
        mav.addObject("status", 400);
        mav.addObject("titulo", "Solicitud inválida");
        mav.addObject("mensaje", ex.getMessage());
        return mav;
    }

    /** 400 — errores de validación @Valid / Bean Validation */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationExceptions(MethodArgumentNotValidException ex) {
        log.warn("Validación fallida: {}", ex.getMessage());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", new Date().toString());
        body.put("status", 400);
        body.put("error", "Validation Error");
        Map<String, String> errores = new HashMap<>();
        ex.getBindingResult().getFieldErrors()
            .forEach(err -> errores.put(err.getField(), err.getDefaultMessage()));
        body.put("mensaje", "Errores de validación");
        body.put("detalles", errores);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    /** 500 — cualquier otra excepción no controlada */
    @ExceptionHandler(Exception.class)
    public Object handleGlobalException(Exception ex,
                                        jakarta.servlet.http.HttpServletRequest request) {
        log.error("Excepción global no controlada URI={}: {}", request.getRequestURI(), ex.getMessage(), ex);
        if (isApiRequest(request)) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("timestamp", new Date().toString());
            body.put("status", 500);
            body.put("error", "Internal Server Error");
            body.put("mensaje", "Ha ocurrido un error inesperado. Contacte al administrador.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
        }
        ModelAndView mav = new ModelAndView("error");
        mav.addObject("status", 500);
        mav.addObject("titulo", "Error interno del servidor");
        mav.addObject("mensaje", "Ha ocurrido un error inesperado. Por favor intente de nuevo.");
        return mav;
    }

    /** Determina si la petición es REST/API o navegador */
    private boolean isApiRequest(jakarta.servlet.http.HttpServletRequest request) {
        String uri = request.getRequestURI();
        String accept = request.getHeader("Accept");
        return uri.startsWith("/api/") ||
               uri.startsWith("/usuarios/lista") ||
               uri.startsWith("/usuarios/guardar") ||
               uri.startsWith("/usuarios/borrar") ||
               (accept != null && accept.contains("application/json"));
    }
}
