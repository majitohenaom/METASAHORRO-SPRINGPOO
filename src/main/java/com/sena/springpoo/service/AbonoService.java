package com.sena.springpoo.service;

import com.sena.springpoo.models.Abono;
import com.sena.springpoo.models.MetaAhorro;
import com.sena.springpoo.repository.AbonoRepository;
import com.sena.springpoo.repository.MetaRepository;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class AbonoService {

    private static final Logger log = LogManager.getLogger(AbonoService.class);

    @Autowired
    private AbonoRepository abonoRepository;

    @Autowired
    private MetaRepository metaRepository;

    public List<Abono> findByMetaId(Long metaId) {
        log.info("Consultando abonos de la meta id={}", metaId);
        return abonoRepository.findByMetaId(metaId);
    }

    @Transactional
    public Abono registrarAbono(Long metaId, Double valor) {
        if (valor == null || valor <= 0) {
            log.warn("Intento de abono con valor inválido={} en meta id={}", valor, metaId);
            throw new IllegalArgumentException("El valor del abono debe ser mayor a cero");
        }
        Optional<MetaAhorro> metaOpt = metaRepository.findById(metaId);
        if (metaOpt.isEmpty()) {
            log.warn("Meta no encontrada id={}", metaId);
            throw new IllegalArgumentException("Meta no encontrada con id=" + metaId);
        }

        MetaAhorro meta = metaOpt.get();
        if ("COMPLETADA".equals(meta.getEstado())) {
            log.warn("Intento de abonar a meta ya COMPLETADA id={}", metaId);
            throw new IllegalArgumentException("La meta ya está completada, no se pueden registrar más abonos");
        }

        Abono abono = new Abono();
        abono.setValor(valor);
        abono.setFecha(LocalDate.now());
        abono.setMeta(meta);

        double nuevoAhorrado = (meta.getMontoAhorrado() == null ? 0.0 : meta.getMontoAhorrado()) + valor;
        meta.setMontoAhorrado(nuevoAhorrado);

        if (nuevoAhorrado >= meta.getMontoObjetivo()) {
            meta.setEstado("COMPLETADA");
            log.info("¡Meta COMPLETADA! id={}, nombre={}", meta.getId(), meta.getNombre());
        }

        metaRepository.save(meta);
        Abono saved = abonoRepository.save(abono);
        log.info("Abono registrado id={}, valor={}, metaId={}", saved.getId(), valor, metaId);
        return saved;
    }
}
