package com.juanvaldez.pos.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
public class ResumenCaja {

    private final BigDecimal montoInicial;
    private final BigDecimal efectivoTotal;
    private final BigDecimal tarjetaTotal;
    private final BigDecimal totalCobros;
    private final BigDecimal efectivoEsperado;
    private final long cantidadCobros;
}
