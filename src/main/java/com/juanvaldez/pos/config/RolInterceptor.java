package com.juanvaldez.pos.config;

import com.juanvaldez.pos.model.PuestoAsignado;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Restringe el acceso a los módulos según el puesto asignado en el turno del día.
 * El menú solo es una ayuda visual: este interceptor aplica la misma matriz en
 * el servidor para evitar accesos por URL directa.
 */
@Component
public class RolInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("empleadoId") == null) {
            // La autenticación la resuelve SessionInterceptor.
            return true;
        }

        PuestoAsignado puesto = (PuestoAsignado) session.getAttribute("puesto");
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (permitido(puesto, path, request.getMethod())) {
            return true;
        }
        response.sendRedirect(request.getContextPath() + "/acceso-denegado");
        return false;
    }

    static boolean permitido(PuestoAsignado puesto, String path, String method) {
        if (path.equals("/inicio") || path.equals("/acceso-denegado")
                || path.equals("/logout") || path.equals("/")) {
            return true;
        }
        if (puesto == PuestoAsignado.ADMINISTRADOR) {
            return true;
        }
        if (puesto == null) {
            return false;
        }

        // --- Pedidos ---
        if (path.equals("/pedidos")) {
            return puesto == PuestoAsignado.CAJERO;
        }
        if (path.equals("/pedidos/lista")) {
            return puesto == PuestoAsignado.CAJERO;
        }
        if (path.startsWith("/pedidos/barra")) {
            return puesto == PuestoAsignado.BARISTA;
        }
        if (path.matches("^/pedidos/\\d+/estado$")) {
            return puesto == PuestoAsignado.BARISTA;
        }
        if (path.matches("^/pedidos/\\d+/cancelar$")) {
            return puesto == PuestoAsignado.CAJERO;
        }
        if (path.matches("^/pedidos/\\d+$")) {
            // El detalle se consulta tanto desde caja como desde barra.
            return true;
        }

        // --- Cobro y caja ---
        if (path.startsWith("/cobros") || path.startsWith("/caja")) {
            return puesto == PuestoAsignado.CAJERO;
        }

        // --- Inventario: el barista solo consulta stock/kardex ---
        if (path.equals("/inventario") || path.matches("^/inventario/insumos/\\d+$")) {
            return puesto == PuestoAsignado.BARISTA;
        }

        // Catálogo, turnos, recetas y movimientos de inventario: solo administrador.
        return false;
    }
}
