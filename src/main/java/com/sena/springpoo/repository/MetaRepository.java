package com.sena.springpoo.repository;

import com.sena.springpoo.models.MetaAhorro;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MetaRepository extends JpaRepository<MetaAhorro, Long> {
    List<MetaAhorro> findByUsuarioId(Long usuarioId);
}
