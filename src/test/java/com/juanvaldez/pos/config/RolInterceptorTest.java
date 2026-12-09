package com.juanvaldez.pos.config;

import com.juanvaldez.pos.model.PuestoAsignado;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RolInterceptorTest {

    @Test
    void administradorAccedeATodo() {
        assertTrue(RolInterceptor.permitido(PuestoAsignado.ADMINISTRADOR, "/catalogo", "GET"));
        assertTrue(RolInterceptor.permitido(PuestoAsignado.ADMINISTRADOR, "/turnos", "GET"));
        assertTrue(RolInterceptor.permitido(PuestoAsignado.ADMINISTRADOR, "/inventario/recetas", "GET"));
        assertTrue(RolInterceptor.permitido(PuestoAsignado.ADMINISTRADOR, "/caja", "POST"));
    }

    @Test
    void cajeroOperaPedidosCobrosYCajaPeroNoAdministracion() {
        assertTrue(RolInterceptor.permitido(PuestoAsignado.CAJERO, "/pedidos", "GET"));
        assertTrue(RolInterceptor.permitido(PuestoAsignado.CAJERO, "/pedidos", "POST"));
        assertTrue(RolInterceptor.permitido(PuestoAsignado.CAJERO, "/cobros/3", "POST"));
        assertTrue(RolInterceptor.permitido(PuestoAsignado.CAJERO, "/caja/cierre", "POST"));
        assertTrue(RolInterceptor.permitido(PuestoAsignado.CAJERO, "/pedidos/7", "GET"));

        assertFalse(RolInterceptor.permitido(PuestoAsignado.CAJERO, "/pedidos/barra", "GET"));
        assertFalse(RolInterceptor.permitido(PuestoAsignado.CAJERO, "/pedidos/7/estado", "POST"));
        assertFalse(RolInterceptor.permitido(PuestoAsignado.CAJERO, "/catalogo", "GET"));
        assertFalse(RolInterceptor.permitido(PuestoAsignado.CAJERO, "/turnos", "GET"));
        assertFalse(RolInterceptor.permitido(PuestoAsignado.CAJERO, "/inventario", "GET"));
    }

    @Test
    void baristaAtiendeBarraYConsultaInventarioSinModificarlo() {
        assertTrue(RolInterceptor.permitido(PuestoAsignado.BARISTA, "/pedidos/barra", "GET"));
        assertTrue(RolInterceptor.permitido(PuestoAsignado.BARISTA, "/pedidos/7/estado", "POST"));
        assertTrue(RolInterceptor.permitido(PuestoAsignado.BARISTA, "/pedidos/7", "GET"));
        assertTrue(RolInterceptor.permitido(PuestoAsignado.BARISTA, "/inventario", "GET"));
        assertTrue(RolInterceptor.permitido(PuestoAsignado.BARISTA, "/inventario/insumos/2", "GET"));

        assertFalse(RolInterceptor.permitido(PuestoAsignado.BARISTA, "/pedidos", "POST"));
        assertFalse(RolInterceptor.permitido(PuestoAsignado.BARISTA, "/caja", "GET"));
        assertFalse(RolInterceptor.permitido(PuestoAsignado.BARISTA, "/inventario/entrada", "POST"));
        assertFalse(RolInterceptor.permitido(PuestoAsignado.BARISTA, "/inventario/recetas", "GET"));
        assertFalse(RolInterceptor.permitido(PuestoAsignado.BARISTA, "/catalogo", "GET"));
    }

    @Test
    void sinPuestoSoloAccedeAlInicio() {
        assertTrue(RolInterceptor.permitido(null, "/inicio", "GET"));
        assertTrue(RolInterceptor.permitido(null, "/acceso-denegado", "GET"));
        assertTrue(RolInterceptor.permitido(null, "/logout", "POST"));
        assertFalse(RolInterceptor.permitido(null, "/pedidos", "GET"));
        assertFalse(RolInterceptor.permitido(null, "/inventario", "GET"));
        assertFalse(RolInterceptor.permitido(null, "/caja", "GET"));
    }

    @Test
    void accesoDenegadoEstaDisponibleParaCualquierPuesto() {
        assertTrue(RolInterceptor.permitido(PuestoAsignado.CAJERO, "/acceso-denegado", "GET"));
        assertTrue(RolInterceptor.permitido(PuestoAsignado.BARISTA, "/acceso-denegado", "GET"));
    }
}
