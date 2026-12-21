package com.villacrespo.back.repository;

import com.villacrespo.back.dto.ConductoresDTO;
import com.villacrespo.back.dto.UsuarioPublicaDTO;
import com.villacrespo.back.model.Usuario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByUsuario(String usuario);
    Optional<Usuario> findByUsuarioIgnoreCase(String usuario);

    @Query("""
        SELECT u FROM Usuario u
        WHERE (:busqueda IS NULL OR :busqueda = ''
               OR LOWER(u.nombre) LIKE LOWER(CONCAT('%', :busqueda, '%'))
               OR LOWER(u.apellido) LIKE LOWER(CONCAT('%', :busqueda, '%'))
               OR LOWER(u.usuario) LIKE LOWER(CONCAT('%', :busqueda, '%')))
          AND (:carrito IS NULL OR u.tieneCarrito = :carrito)
          AND (:banner IS NULL OR u.tieneBanner = :banner)
          AND (:rol IS NULL OR :rol = '' OR UPPER(u.privilegio) = UPPER(:rol))
          AND (:grupo IS NULL OR u.grupoServicio = :grupo)
    """)
    Page<Usuario> buscarPaginado(
            @Param("busqueda") String busqueda,
            @Param("carrito") Boolean carrito,
            @Param("banner") Boolean banner,
            @Param("rol") String rol,
            @Param("grupo") Integer grupo,
            Pageable pageable
    );

    @Query("""
    SELECT new com.villacrespo.back.dto.UsuarioPublicaDTO(
        u.id, u.usuario, u.nombre, u.apellido, u.tieneCarrito, u.tieneBanner, u.numeroTelefono
    )
    FROM Usuario u
    WHERE u.aptoPredicacionPublica = true
    ORDER BY u.apellido ASC, u.nombre ASC
""")
    List<UsuarioPublicaDTO> findHabilitadosPublica();



    @Query("""
            SELECT new com.villacrespo.back.dto.ConductoresDTO(
            u.id, u.usuario,u.nombre,u.apellido) 
            FROM Usuario u 
            WHERE u.conductor=true
            ORDER BY u.apellido ASC, u.nombre ASC
            """)
    List<ConductoresDTO>findConductores();




}