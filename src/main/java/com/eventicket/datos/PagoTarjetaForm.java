package com.eventicket.datos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.AssertTrue;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PagoTarjetaForm {

    @AssertTrue(message = "Debes aceptar las condiciones de compra.")
    private boolean aceptaCondiciones;

    @NotBlank(message = "Escribe el nombre del titular.")
    @Size(min = 3, max = 100, message = "El nombre debe tener entre 3 y 100 caracteres.")
    @Pattern(regexp = "[\\p{L} .'-]+", message = "El nombre contiene caracteres no válidos.")
    private String titular;

    @NotBlank(message = "Escribe el número de tarjeta.")
    @Pattern(regexp = "[0-9 ]{13,23}", message = "Escribe un número de tarjeta válido.")
    private String numero;

    @NotBlank(message = "Escribe la fecha de vencimiento.")
    @Pattern(regexp = "(0[1-9]|1[0-2])/[0-9]{2}",
            message = "Usa el formato MM/AA.")
    private String vencimiento;

    @NotBlank(message = "Escribe el código de seguridad.")
    @Pattern(regexp = "[0-9]{3,4}", message = "El CVV debe tener 3 o 4 dígitos.")
    private String cvv;
}
