package com.sena.springpoo.service;

import com.sena.springpoo.models.Usuario;
import com.sena.springpoo.repository.UsuarioJpaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class UsuarioService {

    @Autowired
    private UsuarioJpaRepository usuarioRepository;

    public List<Usuario> findAll() {
        return usuarioRepository.findAll();
    }

    public Page<Usuario> findPaginated(String search, int page, int size) {
        if (search == null || search.trim().isEmpty()) {
            return usuarioRepository.findAll(PageRequest.of(page, size));
        } else {
            return usuarioRepository.findBySearchTerm(search.trim(), PageRequest.of(page, size));
        }
    }

    public Optional<Usuario> findById(Long id) {
        return usuarioRepository.findById(id);
    }

    public Optional<Usuario> findByTipoDocumentoAndDocumento(String tipoDocumento, String documento) {
        return usuarioRepository.findByTipoDocumentoAndDocumento(tipoDocumento, documento);
    }

    public boolean existsById(Long id) {
        return usuarioRepository.existsById(id);
    }

    public Usuario save(Usuario usuario) {
        return usuarioRepository.save(usuario);
    }

    public void deleteById(Long id) {
        usuarioRepository.deleteById(id);
    }

    public int countDistinctGroups() {
        return usuarioRepository.countDistinctGroups();
    }
}
