package com.sena.springpoo.repository;

import com.sena.springpoo.models.Abono;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AbonoRepository extends JpaRepository<Abono, Long> {
    List<Abono> findByMetaId(Long metaId);
}
