package com.sena.springpoo.controller;

import com.sena.springpoo.models.Abono;
import com.sena.springpoo.models.MetaAhorro;
import com.sena.springpoo.service.AbonoService;
import com.sena.springpoo.service.MetaService;
import jakarta.validation.Valid;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
public class AbonoController {

    private static final Logger log = LogManager.getLogger(AbonoController.class);

    @Autowired
    private AbonoService abonoService;

    @Autowired
    private MetaService metaService;

    // ─── VISTA: abonos de una meta ────────────────────────────────────────────
    @GetMapping("/metas/{metaId}/abonos")
    public String listarAbonos(@PathVariable Long metaId, Model model) {
        log.info("GET /metas/{}/abonos — cargando abonos", metaId);
        Optional<MetaAhorro> metaOpt = metaService.findById(metaId);
        if (metaOpt.isEmpty()) {
            return "redirect:/metas";
        }
        MetaAhorro meta = metaOpt.get();
        List<Abono> abonos = abonoService.findByMetaId(metaId);
        double totalAbonado = abonos.stream().mapToDouble(a -> a.getValor() != null ? a.getValor() : 0.0).sum();
        double progreso = meta.getMontoObjetivo() > 0 ? Math.min((totalAbonado / meta.getMontoObjetivo()) * 100.0, 100.0) : 0;

        model.addAttribute("meta", meta);
        model.addAttribute("abonos", abonos);
        model.addAttribute("totalAbonado", totalAbonado);
        model.addAttribute("progreso", String.format("%.1f", progreso));
        model.addAttribute("nuevoAbono", new Abono());
        return "abonos/lista";
    }

    // ─── POST: registrar abono (formulario Thymeleaf) ─────────────────────────
    @PostMapping("/metas/{metaId}/abonos/registrar")
    public String registrarAbono(
            @PathVariable Long metaId,
            @RequestParam Double valor,
            RedirectAttributes flash) {
        log.info("POST /metas/{}/abonos/registrar — valor={}", metaId, valor);
        try {
            abonoService.registrarAbono(metaId, valor);
            flash.addFlashAttribute("exito", "Abono de $" + valor + " registrado correctamente");
            log.info("Abono registrado exitosamente en meta id={}", metaId);
        } catch (IllegalArgumentException e) {
            log.warn("Error al registrar abono: {}", e.getMessage());
            flash.addFlashAttribute("error", e.getMessage());
        } catch (Exception e) {
            log.error("Error inesperado registrando abono: {}", e.getMessage(), e);
            flash.addFlashAttribute("error", "Error inesperado al registrar el abono");
        }
        return "redirect:/metas/" + metaId + "/abonos";
    }

    // ─── REST: listar abonos de una meta ──────────────────────────────────────
    @ResponseBody
    @GetMapping("/api/abonos/meta/{metaId}")
    public ResponseEntity<List<Abono>> getAbonosByMetaRest(@PathVariable Long metaId) {
        log.info("REST GET /api/abonos/meta/{}", metaId);
        return ResponseEntity.ok(abonoService.findByMetaId(metaId));
    }

    // ─── REST: registrar abono ────────────────────────────────────────────────
    @ResponseBody
    @PostMapping("/api/abonos/meta/{metaId}")
    public ResponseEntity<?> createAbonoRest(@PathVariable Long metaId, @RequestBody Abono abonoRequest) {
        log.info("REST POST /api/abonos/meta/{} — valor={}", metaId, abonoRequest.getValor());
        try {
            Abono saved = abonoService.registrarAbono(metaId, abonoRequest.getValor());
            return ResponseEntity.status(HttpStatus.CREATED).body(saved);
        } catch (IllegalArgumentException e) {
            log.warn("Error validación abono REST: {}", e.getMessage());
            return ResponseEntity.badRequest().body(java.util.Map.of("status", 400, "mensaje", e.getMessage()));
        }
    }
}
