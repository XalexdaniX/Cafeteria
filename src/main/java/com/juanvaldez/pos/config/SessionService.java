package com.juanvaldez.pos.config;

import com.juanvaldez.pos.exception.ReglaNegocioException;
import com.juanvaldez.pos.model.Empleado;
import com.juanvaldez.pos.service.AuthService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;

@Component
public class SessionService {

    private final AuthService authService;

    public SessionService(AuthService authService) {
        this.authService = authService;
    }

    public Empleado actual(HttpSession session) {
        Object id = session.getAttribute("empleadoId");
        if (id == null) {
            throw new ReglaNegocioException("La sesión expiró. Vuelva a iniciar sesión.");
        }
        return authService.obtener((Long) id);
    }
}
