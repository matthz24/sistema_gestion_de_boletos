package com.eventicket.datos;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class CarritoEvento {
    private Long id;
    private String titulo;
    private String fechaBanner;
    private String fechaLarga;
    private String venueNombre;
    private String estiloFondo;
    private List<CarritoLinea> lineas;
}
