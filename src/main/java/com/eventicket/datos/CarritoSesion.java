/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.eventicket.datos;
import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.Getter;
/**
 *
 * @author josem
 */
@Getter
public class CarritoSesion implements Serializable {
    private static final long serialVersionUID = 1L;

    // ID del tipo de entrada -> cantidad seleccionada
    private final Map<Long, Integer> cantidades = new LinkedHashMap<>();
}
