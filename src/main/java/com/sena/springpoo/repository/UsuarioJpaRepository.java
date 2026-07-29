package com.sena.springpoo.repository;

import com.sena.springpoo.models.Usuario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UsuarioJpaRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByTipoDocumentoAndDocumento(String tipoDocumento, String documento);

    Optional<Usuario> findByTipoDocumentoAndDocumentoAndContrasena(String tipoDocumento, String documento, String contrasena);

    @Query("SELECT COUNT(DISTINCT u.grupoFormacion) FROM Usuario u WHERE u.grupoFormacion IS NOT NULL AND u.grupoFormacion <> ''")
    int countDistinctGroups();

    @Query("SELECT u FROM Usuario u WHERE LOWER(CONCAT(u.primerNombre, ' ', COALESCE(u.segundoNombre, ''), ' ', u.primerApellido, ' ', COALESCE(u.segundoApellido, ''))) LIKE LOWER(CONCAT('%', :search, '%')) OR CAST(u.id AS string) = :search")
    Page<Usuario> findBySearchTerm(@Param("search") String search, Pageable pageable);
}
