/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.eventicket.datos;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;
/**
 *
 * @author josem
 */
@Getter
@AllArgsConstructor
public class CarritoLinea {
    private Long tipoEntradaId;
    private Long eventoId;
    private String eventoTitulo;
    private String tipoEntradaNombre;
    private BigDecimal precioUnitario;
    private Integer cantidad;
    private Integer disponibles;
    private BigDecimal subtotal;
}
