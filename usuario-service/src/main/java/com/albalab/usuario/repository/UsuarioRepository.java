package com.albalab.usuario.repository;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.albalab.usuario.model.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<Usuario> findAllByOrderByIdAsc();

    @Query(value = "select * from usuarios where email = :email for update", nativeQuery = true)
    Optional<Usuario> buscarParaRecuperacion(String email);

    @Modifying(flushAutomatically = true)
    @Query("update Usuario u set u.resetHash = null, u.resetExpira = null, u.resetIntentos = 0 where u.id = :id")
    void invalidarRecuperacion(Long id);

    @Transactional
    @Modifying
    @Query("""
            update Usuario u set u.resetHash = :hash, u.resetExpira = :expira, u.resetIntentos = 0
            where u.id = :id and u.email = :email and u.password = :password
            and (u.resetExpira is null or u.resetExpira <= :ahora
                or (u.resetIntentos < :maxIntentos and u.resetExpira <= :limite))
            """)
    int generarRecuperacion(Long id, String email, String password, String hash,
                            Instant expira, Instant ahora, Instant limite, int maxIntentos);
}
