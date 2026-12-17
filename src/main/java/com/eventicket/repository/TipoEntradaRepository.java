/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.eventicket.repository;
import com.eventicket.domain.TipoEntrada;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
/**
 *
 * @author josem
 */
@Repository
public interface TipoEntradaRepository extends JpaRepository<TipoEntrada, Long>{

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select tipo from TipoEntrada tipo where tipo.id = :id")
    Optional<TipoEntrada> buscarParaCompra(@Param("id") Long id);
}
