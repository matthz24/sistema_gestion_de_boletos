/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.eventicket.datos;
import java.math.BigDecimal;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 *
 * @author josem
 */
@Getter
@AllArgsConstructor
public class CarritoResumen {
    private List<CarritoEvento> eventos;
    private BigDecimal subtotal;
    private BigDecimal cargoServicio;
    private BigDecimal total;
}
