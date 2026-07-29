package com.sena.springpoo.service;

import com.sena.springpoo.models.Categoria;
import com.sena.springpoo.repository.CategoriaRepository;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class CategoriaService {

    private static final Logger log = LogManager.getLogger(CategoriaService.class);

    @Autowired
    private CategoriaRepository categoriaRepository;

    public List<Categoria> findAll() {
        log.info("Consultando todas las categorías");
        return categoriaRepository.findAll();
    }

    public Optional<Categoria> findById(Long id) {
        log.info("Buscando categoría id={}", id);
        return categoriaRepository.findById(id);
    }

    @Transactional
    public Categoria save(Categoria categoria) {
        Categoria saved = categoriaRepository.save(categoria);
        log.info("Categoría guardada id={}, nombre={}", saved.getId(), saved.getNombre());
        return saved;
    }

    @Transactional
    public void deleteById(Long id) {
        categoriaRepository.deleteById(id);
        log.info("Categoría eliminada id={}", id);
    }

    public boolean existsById(Long id) {
        return categoriaRepository.existsById(id);
    }
}
