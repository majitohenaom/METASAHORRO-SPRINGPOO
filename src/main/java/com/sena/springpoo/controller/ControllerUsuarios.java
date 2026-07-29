package com.sena.springpoo.controller;

import com.sena.springpoo.models.Usuario;
import com.sena.springpoo.service.UsuarioService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * ControllerUsuarios — gestiona login, registro, y la API REST de usuarios.
 * La funcionalidad principal del sistema es Metas de Ahorro (MetaController).
 */
@Controller
@CrossOrigin(origins = "*")
public class ControllerUsuarios {

    private static final Logger log = LogManager.getLogger(ControllerUsuarios.class);

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // ─── Redirige la raíz al dashboard de metas ───────────────────────────────
    @GetMapping("/")
    public String index() {
        return "redirect:/metas";
    }

    // ─── Login ────────────────────────────────────────────────────────────────
    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    // ─── Registro ─────────────────────────────────────────────────────────────
    @GetMapping("/registro")
    public String registroPage() {
        return "registro";
    }

    // ─── Procesar login ───────────────────────────────────────────────────────
    @PostMapping("/ingresar")
    public String login(@RequestParam String tipoDocumento,
                        @RequestParam String documento,
                        @RequestParam String contrasena,
                        Model model) {
        log.info("Intento de login: tipo={} doc={}", tipoDocumento, documento);
        Optional<Usuario> userOpt = usuarioService.findByTipoDocumentoAndDocumento(tipoDocumento, documento);

        if (userOpt.isPresent()) {
            Usuario user = userOpt.get();
            boolean passwordValida = false;
            try {
                passwordValida = passwordEncoder.matches(contrasena, user.getContrasena());
            } catch (Exception e) {
                log.warn("Error validando BCrypt, probando texto plano: {}", e.getMessage());
            }
            if (!passwordValida && contrasena.equals(user.getContrasena())) {
                passwordValida = true;
            }
            if (passwordValida) {
                log.info("Login exitoso: {}", documento);
                org.springframework.security.core.userdetails.User secUser =
                    new org.springframework.security.core.userdetails.User(
                        user.getDocumento(),
                        user.getContrasena() != null ? user.getContrasena() : "",
                        Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"))
                    );
                UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(secUser, null, secUser.getAuthorities());
                SecurityContextHolder.getContext().setAuthentication(auth);
                return "redirect:/metas";
            }
        }
        log.warn("Login fallido: {}", documento);
        model.addAttribute("error", "Credenciales incorrectas");
        return "login";
    }

    // ─── Guardar usuario desde formulario de registro ─────────────────────────
    @PostMapping("/guardar")
    public String guardarThymeleaf(@ModelAttribute Usuario usuario) {
        if (usuario.getContrasena() != null && !usuario.getContrasena().isBlank()) {
            usuario.setContrasena(passwordEncoder.encode(usuario.getContrasena()));
        }
        usuarioService.save(usuario);
        log.info("Usuario registrado: {}", usuario.getDocumento());
        return "redirect:/login";
    }

    // ─── REST: listar usuarios (usado por select en metas.html) ──────────────
    @ResponseBody
    @GetMapping("/usuarios/lista")
    public ResponseEntity<Map<String, Object>> listarUsuariosRest(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String search) {

        log.info("REST GET /usuarios/lista search={}", search);
        try {
            Map<String, Object> res = new LinkedHashMap<>();
            List<Usuario> lista;
            if (search != null && !search.isBlank()) {
                lista = usuarioService.findPaginated(search, 0, Integer.MAX_VALUE).getContent();
            } else {
                lista = usuarioService.findAll();
            }
            res.put("status", 200);
            res.put("total", lista.size());
            res.put("usuarios", lista);
            return ResponseEntity.ok(res);
        } catch (Exception e) {
            log.error("Error listando usuarios REST: {}", e.getMessage(), e);
            Map<String, Object> err = new LinkedHashMap<>();
            err.put("status", 500);
            err.put("mensaje", "Error al consultar usuarios");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(err);
        }
    }

    // ─── REST: obtener imagen para dashboard ──────────────────────────────────
    @ResponseBody
    @GetMapping("/usuarios/imagen")
    public ResponseEntity<Map<String, String>> obtenerImagen() {
        Map<String, String> res = new HashMap<>();
        res.put("imagenUrl", "https://images.unsplash.com/photo-1522071820081-009f0129c71c?w=800&q=80");
        return ResponseEntity.ok(res);
    }

    // ─── REST: guardar usuario ────────────────────────────────────────────────
    @ResponseBody
    @PostMapping("/usuarios/guardar")
    public ResponseEntity<Map<String, Object>> guardarRest(@RequestBody Usuario usuario) {
        log.info("REST POST /usuarios/guardar doc={}", usuario.getDocumento());
        if (usuario.getPrimerNombre() == null || usuario.getPrimerNombre().isBlank()) {
            Map<String, Object> err = new LinkedHashMap<>();
            err.put("status", 400);
            err.put("mensaje", "El primer nombre es obligatorio");
            return ResponseEntity.badRequest().body(err);
        }
        if (usuario.getContrasena() != null && !usuario.getContrasena().isBlank()) {
            usuario.setContrasena(passwordEncoder.encode(usuario.getContrasena()));
        }
        Usuario saved = usuarioService.save(usuario);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("status", 201);
        res.put("id", saved.getId());
        res.put("mensaje", "Usuario registrado correctamente");
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }

    // ─── REST: eliminar usuario ───────────────────────────────────────────────
    @ResponseBody
    @DeleteMapping("/usuarios/borrar/{id}")
    public ResponseEntity<Map<String, Object>> eliminarRest(@PathVariable Long id) {
        log.info("REST DELETE /usuarios/borrar/{}", id);
        if (!usuarioService.existsById(id)) {
            Map<String, Object> err = new LinkedHashMap<>();
            err.put("status", 404);
            err.put("mensaje", "Usuario no encontrado");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(err);
        }
        usuarioService.deleteById(id);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("status", 200);
        res.put("mensaje", "Usuario eliminado");
        return ResponseEntity.ok(res);
    }
}