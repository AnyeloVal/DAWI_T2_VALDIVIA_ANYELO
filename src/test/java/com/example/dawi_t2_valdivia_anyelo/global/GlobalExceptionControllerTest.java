package com.example.dawi_t2_valdivia_anyelo.global;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import java.sql.SQLException;
import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionControllerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/libros/1");

    @Test
    void manejarApi_404() {
        var response = handler.manejarApi(new ApiException(HttpStatus.NOT_FOUND, "Libro no encontrado"), request);
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        var body = response.getBody();
        assertNotNull(body);
        assertEquals(404, body.getStatus());
        assertEquals("Not Found", body.getError());
        assertEquals("Libro no encontrado", body.getMessage());
        assertEquals("/api/libros/1", body.getPath());
        assertNotNull(body.getTimestamp());
    }

    @Test
    void manejarDatos_400() {
        var response = handler.manejarDatos(new IllegalArgumentException(), request);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Datos de entrada inválidos", response.getBody().getMessage());
    }

    @Test
    void manejarIntegridad_409() {
        var response = handler.manejarIntegridad(new DataIntegrityViolationException("Duplicado", new SQLException("Duplicate", "23000", 1062)), request);
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("El ISBN ya existe", response.getBody().getMessage());
    }

    @Test
    void manejarError_500() {
        var response = handler.manejarError(new RuntimeException("Error"), request);
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("Error interno del servidor", response.getBody().getMessage());
    }
}
