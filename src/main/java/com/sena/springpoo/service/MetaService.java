package com.sena.springpoo.service;

import com.sena.springpoo.models.MetaAhorro;
import com.sena.springpoo.repository.MetaRepository;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class MetaService {

    private static final Logger log = LogManager.getLogger(MetaService.class);

    @Autowired
    private MetaRepository metaRepository;

    public List<MetaAhorro> findAll() {
        log.info("Consultando todas las metas de ahorro");
        return metaRepository.findAll();
    }

    public List<MetaAhorro> findByUsuarioId(Long usuarioId) {
        log.info("Consultando metas del usuario id={}", usuarioId);
        return metaRepository.findByUsuarioId(usuarioId);
    }

    public Optional<MetaAhorro> findById(Long id) {
        log.info("Buscando meta id={}", id);
        return metaRepository.findById(id);
    }

    @Transactional
    public MetaAhorro save(MetaAhorro metaAhorro) {
        MetaAhorro saved = metaRepository.save(metaAhorro);
        if (saved.getId() != null) {
            log.info("Meta guardada/actualizada correctamente id={}, nombre={}", saved.getId(), saved.getNombre());
        }
        return saved;
    }

    @Transactional
    public void deleteById(Long id) {
        metaRepository.deleteById(id);
        log.info("Meta eliminada id={}", id);
    }

    public boolean existsById(Long id) {
        return metaRepository.existsById(id);
    }
}
