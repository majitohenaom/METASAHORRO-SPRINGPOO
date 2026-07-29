package com.sena.springpoo.controller;

import com.sena.springpoo.models.Categoria;
import com.sena.springpoo.models.MetaAhorro;
import com.sena.springpoo.models.Usuario;
import com.sena.springpoo.service.CategoriaService;
import com.sena.springpoo.service.MetaService;
import com.sena.springpoo.service.UsuarioService;
import jakarta.validation.Valid;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.*;

@Controller
public class MetaController {

    private static final Logger log = LogManager.getLogger(MetaController.class);

    @Autowired
    private MetaService metaService;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private CategoriaService categoriaService;

    // ─── VISTA PRINCIPAL: lista de metas ─────────────────────────────────────
    @GetMapping("/metas")
    public String listarMetas(Model model) {
        log.info("GET /metas — cargando lista de metas");
        List<MetaAhorro> metas = metaService.findAll();
        model.addAttribute("metas", metas);
        model.addAttribute("totalMetas", metas.size());
        long completadas = metas.stream().filter(m -> "COMPLETADA".equals(m.getEstado())).count();
        model.addAttribute("metasCompletadas", completadas);
        model.addAttribute("metasActivas", metas.size() - completadas);
        return "metas/lista";
    }

    // ─── VISTA: formulario crear meta ────────────────────────────────────────
    @GetMapping("/metas/nueva")
    public String mostrarFormularioCrear(Model model) {
        log.info("GET /metas/nueva — formulario nueva meta");
        model.addAttribute("meta", new MetaAhorro());
        model.addAttribute("categorias", categoriaService.findAll());
        model.addAttribute("usuarios", usuarioService.findAll());
        return "metas/crear";
    }

    // ─── POST: guardar nueva meta ────────────────────────────────────────────
    @PostMapping("/metas/guardar")
    public String guardarMeta(
            @Valid @ModelAttribute("meta") MetaAhorro meta,
            BindingResult result,
            @RequestParam(value = "usuarioId", required = false) Long usuarioId,
            @RequestParam(value = "categoriaId", required = false) Long categoriaId,
            Model model,
            RedirectAttributes flash) {

        if (usuarioId == null) {
            result.rejectValue("usuario", "campo.requerido", "Debe seleccionar un usuario");
        }
        if (categoriaId == null) {
            result.rejectValue("categoria", "campo.requerido", "Debe seleccionar una categoría");
        }

        if (result.hasErrors()) {
            log.warn("Errores de validación al crear meta: {}", result.getAllErrors());
            model.addAttribute("categorias", categoriaService.findAll());
            model.addAttribute("usuarios", usuarioService.findAll());
            return "metas/crear";
        }

        Optional<Usuario> usuario = usuarioService.findById(usuarioId);
        Optional<Categoria> categoria = categoriaService.findById(categoriaId);

        if (usuario.isEmpty() || categoria.isEmpty()) {
            log.warn("Usuario o categoría no encontrados para nueva meta");
            model.addAttribute("errorMsg", "Usuario o categoría no encontrados");
            model.addAttribute("categorias", categoriaService.findAll());
            model.addAttribute("usuarios", usuarioService.findAll());
            return "metas/crear";
        }

        meta.setUsuario(usuario.get());
        meta.setCategoria(categoria.get());
        if (meta.getFechaInicio() == null) meta.setFechaInicio(LocalDate.now());
        if (meta.getMontoAhorrado() == null) meta.setMontoAhorrado(0.0);
        if (meta.getEstado() == null || meta.getEstado().isBlank()) meta.setEstado("ACTIVA");

        metaService.save(meta);
        log.info("Meta creada correctamente: nombre={}", meta.getNombre());
        flash.addFlashAttribute("exito", "Meta '" + meta.getNombre() + "' creada correctamente");
        return "redirect:/metas";
    }

    // ─── VISTA: formulario editar meta ───────────────────────────────────────
    @GetMapping("/metas/editar/{id}")
    public String mostrarFormularioEditar(@PathVariable Long id, Model model) {
        log.info("GET /metas/editar/{} — cargando formulario de edición", id);
        Optional<MetaAhorro> opt = metaService.findById(id);
        if (opt.isEmpty()) {
            log.warn("Meta no encontrada id={}", id);
            return "redirect:/metas";
        }
        model.addAttribute("meta", opt.get());
        model.addAttribute("categorias", categoriaService.findAll());
        model.addAttribute("usuarios", usuarioService.findAll());
        return "metas/editar";
    }

    // ─── POST: actualizar meta ────────────────────────────────────────────────
    @PostMapping("/metas/actualizar/{id}")
    public String actualizarMeta(
            @PathVariable Long id,
            @Valid @ModelAttribute("meta") MetaAhorro metaForm,
            BindingResult result,
            @RequestParam(value = "usuarioId", required = false) Long usuarioId,
            @RequestParam(value = "categoriaId", required = false) Long categoriaId,
            Model model,
            RedirectAttributes flash) {

        if (result.hasErrors()) {
            log.warn("Errores de validación al editar meta id={}", id);
            model.addAttribute("categorias", categoriaService.findAll());
            model.addAttribute("usuarios", usuarioService.findAll());
            return "metas/editar";
        }

        Optional<MetaAhorro> opt = metaService.findById(id);
        if (opt.isEmpty()) {
            flash.addFlashAttribute("error", "Meta no encontrada");
            return "redirect:/metas";
        }

        MetaAhorro existente = opt.get();
        existente.setNombre(metaForm.getNombre());
        existente.setDescripcion(metaForm.getDescripcion());
        existente.setMontoObjetivo(metaForm.getMontoObjetivo());
        existente.setFechaFin(metaForm.getFechaFin());
        if (metaForm.getEstado() != null) existente.setEstado(metaForm.getEstado());

        if (usuarioId != null) usuarioService.findById(usuarioId).ifPresent(existente::setUsuario);
        if (categoriaId != null) categoriaService.findById(categoriaId).ifPresent(existente::setCategoria);

        metaService.save(existente);
        log.info("Meta actualizada id={}, nombre={}", id, existente.getNombre());
        flash.addFlashAttribute("exito", "Meta actualizada correctamente");
        return "redirect:/metas";
    }

    // ─── POST: eliminar meta ──────────────────────────────────────────────────
    @PostMapping("/metas/eliminar/{id}")
    public String eliminarMeta(@PathVariable Long id, RedirectAttributes flash) {
        log.info("POST /metas/eliminar/{} — eliminando meta", id);
        if (metaService.existsById(id)) {
            metaService.deleteById(id);
            flash.addFlashAttribute("exito", "Meta eliminada correctamente");
            log.info("Meta eliminada id={}", id);
        } else {
            log.warn("Intento de eliminar meta inexistente id={}", id);
            flash.addFlashAttribute("error", "La meta no existe");
        }
        return "redirect:/metas";
    }

    // ─── REST: listar metas (para JS) ────────────────────────────────────────
    @ResponseBody
    @GetMapping("/api/metas")
    public ResponseEntity<List<MetaAhorro>> getAllMetasRest() {
        log.info("REST GET /api/metas");
        return ResponseEntity.ok(metaService.findAll());
    }

    // ─── REST: crear meta ─────────────────────────────────────────────────────
    @ResponseBody
    @PostMapping("/api/metas")
    public ResponseEntity<?> createMetaRest(@RequestBody Map<String, Object> body) {
        log.info("REST POST /api/metas");
        try {
            String nombre = (String) body.get("nombre");
            if (nombre == null || nombre.isBlank()) {
                return badRequest("El nombre de la meta es obligatorio");
            }
            Object objVal = body.get("objetivo");
            Double objetivo = null;
            if (objVal instanceof Number) objetivo = ((Number) objVal).doubleValue();
            if (objetivo == null || objetivo <= 0) {
                return badRequest("El monto objetivo debe ser mayor a cero");
            }
            Long usuarioId = extractLong(body, "usuario", "id");
            if (usuarioId == null) return badRequest("Debe seleccionar un usuario");
            Long categoriaId = extractLong(body, "categoria", "id");
            if (categoriaId == null) return badRequest("Debe seleccionar una categoría");

            Optional<Usuario> usr = usuarioService.findById(usuarioId);
            if (usr.isEmpty()) return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorMap(404, "Usuario no encontrado"));
            Optional<Categoria> cat = categoriaService.findById(categoriaId);
            if (cat.isEmpty()) return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorMap(404, "Categoría no encontrada"));

            LocalDate fechaFin = null;
            Object fechaObj = body.get("fechaLimite");
            if (fechaObj != null && !fechaObj.toString().isBlank()) {
                fechaFin = LocalDate.parse(fechaObj.toString());
            }

            MetaAhorro meta = new MetaAhorro();
            meta.setNombre(nombre);
            meta.setMontoObjetivo(objetivo);
            meta.setMontoAhorrado(0.0);
            meta.setFechaInicio(LocalDate.now());
            meta.setFechaFin(fechaFin);
            meta.setEstado("ACTIVA");
            meta.setUsuario(usr.get());
            meta.setCategoria(cat.get());

            MetaAhorro saved = metaService.save(meta);
            return ResponseEntity.status(HttpStatus.CREATED).body(saved);
        } catch (Exception e) {
            log.error("Error REST creando meta: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorMap(500, "Error al crear la meta: " + e.getMessage()));
        }
    }

    // ─── REST: eliminar meta ──────────────────────────────────────────────────
    @ResponseBody
    @DeleteMapping("/api/metas/{id}")
    public ResponseEntity<?> deleteMetaRest(@PathVariable Long id) {
        log.info("REST DELETE /api/metas/{}", id);
        if (metaService.existsById(id)) {
            metaService.deleteById(id);
            return ResponseEntity.ok(Map.of("mensaje", "Meta eliminada"));
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorMap(404, "Meta no encontrada"));
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────
    private ResponseEntity<Map<String, Object>> badRequest(String msg) {
        return ResponseEntity.badRequest().body(errorMap(400, msg));
    }

    private Map<String, Object> errorMap(int status, String msg) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("status", status);
        m.put("mensaje", msg);
        return m;
    }

    private Long extractLong(Map<String, Object> body, String key, String subKey) {
        Object obj = body.get(key);
        if (obj instanceof Map<?,?> map) {
            Object v = map.get(subKey);
            if (v instanceof Number n) return n.longValue();
        }
        return null;
    }
}
