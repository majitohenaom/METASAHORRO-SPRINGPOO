package com.sena.springpoo.controller;

import com.sena.springpoo.models.Categoria;
import com.sena.springpoo.service.CategoriaService;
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

import java.util.List;
import java.util.Optional;

@Controller
public class CategoriaController {

    private static final Logger log = LogManager.getLogger(CategoriaController.class);

    @Autowired
    private CategoriaService categoriaService;

    // ─── VISTA: lista categorías ──────────────────────────────────────────────
    @GetMapping("/categorias")
    public String listarCategorias(Model model) {
        log.info("GET /categorias — listando categorías");
        model.addAttribute("categorias", categoriaService.findAll());
        model.addAttribute("nuevaCategoria", new Categoria());
        return "categorias/lista";
    }

    // ─── POST: guardar categoría ──────────────────────────────────────────────
    @PostMapping("/categorias/guardar")
    public String guardarCategoria(
            @Valid @ModelAttribute("nuevaCategoria") Categoria categoria,
            BindingResult result,
            Model model,
            RedirectAttributes flash) {
        if (result.hasErrors()) {
            log.warn("Errores de validación al guardar categoría: {}", result.getAllErrors());
            model.addAttribute("categorias", categoriaService.findAll());
            return "categorias/lista";
        }
        categoriaService.save(categoria);
        log.info("Categoría creada: nombre={}", categoria.getNombre());
        flash.addFlashAttribute("exito", "Categoría '" + categoria.getNombre() + "' creada correctamente");
        return "redirect:/categorias";
    }

    // ─── POST: eliminar categoría ─────────────────────────────────────────────
    @PostMapping("/categorias/eliminar/{id}")
    public String eliminarCategoria(@PathVariable Long id, RedirectAttributes flash) {
        log.info("POST /categorias/eliminar/{} — eliminando categoría", id);
        if (categoriaService.existsById(id)) {
            try {
                categoriaService.deleteById(id);
                flash.addFlashAttribute("exito", "Categoría eliminada");
                log.info("Categoría eliminada id={}", id);
            } catch (Exception e) {
                log.error("Error al eliminar categoría id={}: {}", id, e.getMessage());
                flash.addFlashAttribute("error", "No se puede eliminar: tiene metas asociadas");
            }
        } else {
            flash.addFlashAttribute("error", "Categoría no encontrada");
        }
        return "redirect:/categorias";
    }

    // ─── REST: listar categorías (para JS) ───────────────────────────────────
    @ResponseBody
    @GetMapping("/api/categorias")
    public ResponseEntity<List<Categoria>> getAllCategoriasRest() {
        log.info("REST GET /api/categorias");
        return ResponseEntity.ok(categoriaService.findAll());
    }

    // ─── REST: crear categoría (para JS) ─────────────────────────────────────
    @ResponseBody
    @PostMapping("/api/categorias")
    public ResponseEntity<Categoria> createCategoriaRest(@Valid @RequestBody Categoria categoria) {
        log.info("REST POST /api/categorias nombre={}", categoria.getNombre());
        Categoria saved = categoriaService.save(categoria);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    // ─── REST: eliminar categoría ─────────────────────────────────────────────
    @ResponseBody
    @DeleteMapping("/api/categorias/{id}")
    public ResponseEntity<Void> deleteCategoriaRest(@PathVariable Long id) {
        log.info("REST DELETE /api/categorias/{}", id);
        Optional<Categoria> cat = categoriaService.findById(id);
        if (cat.isPresent()) {
            categoriaService.deleteById(id);
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }
}
