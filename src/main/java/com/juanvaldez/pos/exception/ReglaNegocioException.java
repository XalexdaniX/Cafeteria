package com.juanvaldez.pos.exception;

/**
 * Excepción para violaciones de reglas de negocio que deben mostrarse
 * al usuario (mensaje legible), no como error técnico.
 */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String message) {
        super(message);
    }
}
