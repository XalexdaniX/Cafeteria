package com.juanvaldez.pos.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ComprobanteVentaTest {

    @Test
    void formateaNumeroCorrelativoConSerieYOchoDigitos() {
        ComprobanteVenta comprobante = new ComprobanteVenta();
        comprobante.setSerie("B001");
        comprobante.setNumero(7);

        assertEquals("B001-00000007", comprobante.getNumeroCompleto());
    }

    @Test
    void mantieneCerosALaIzquierdaEnNumerosGrandes() {
        ComprobanteVenta comprobante = new ComprobanteVenta();
        comprobante.setSerie("F001");
        comprobante.setNumero(123456);

        assertEquals("F001-00123456", comprobante.getNumeroCompleto());
    }
}
