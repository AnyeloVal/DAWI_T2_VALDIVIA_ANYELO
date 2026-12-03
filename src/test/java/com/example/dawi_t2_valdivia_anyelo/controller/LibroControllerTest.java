package com.example.dawi_t2_valdivia_anyelo.controller;

import com.example.dawi_t2_valdivia_anyelo.dto.*;
import com.example.dawi_t2_valdivia_anyelo.global.ApiException;
import com.example.dawi_t2_valdivia_anyelo.global.GlobalExceptionHandler;
import com.example.dawi_t2_valdivia_anyelo.service.ILibroService;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.sql.SQLException;
import java.util.List;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class LibroControllerTest {
    @Mock private ILibroService libroService;
    @InjectMocks private LibroController libroController;
    private MockMvc mockMvc;
    private LibroResponse libro;
    private static final String URL = "/api/libros";
    private static final String JSON = """
        {"titulo":"Clean Code","autor":"Robert C. Martin","isbn":"9780132350884","stock":10}
        """;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(libroController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(
                    Jackson2ObjectMapperBuilder.json().featuresToDisable(
                        DeserializationFeature.ACCEPT_FLOAT_AS_INT,
                        MapperFeature.ALLOW_COERCION_OF_SCALARS,
                        SerializationFeature.WRITE_DATES_AS_TIMESTAMPS).build()))
                .build();
        libro = new LibroResponse();
        libro.setId(1L);
        libro.setTitulo("Clean Code");
        libro.setAutor("Robert C. Martin");
        libro.setIsbn("9780132350884");
        libro.setStock(10);
    }

    @Test
    void crearLibro_201() throws Exception {
        when(libroService.crearLibro(any())).thenReturn(libro);
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(JSON))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.isbn").value("9780132350884"));
    }

    @Test
    void crearLibro_400DatosInvalidos() throws Exception {
        for (String json : List.of("{}", JSON.replace("9780132350884", "123"),
                JSON.replace("10}", "-1}"), JSON.replace("10}", "1.5}"),
                JSON.replace("10}", "null}"), JSON.replace("Clean Code", ""),
                JSON.replace("Robert C. Martin", ""), JSON.replace("10}", "\"10\"}"), "{")) {
            mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(json))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        }
        verifyNoInteractions(libroService);
    }

    @Test
    void crearLibro_409() throws Exception {
        when(libroService.crearLibro(any())).thenThrow(new ApiException(HttpStatus.CONFLICT, "El ISBN ya existe"));
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(JSON))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message").value("El ISBN ya existe"));
    }

    @Test
    void listarLibros_200() throws Exception {
        when(libroService.listarLibros()).thenReturn(List.of(libro));
        mockMvc.perform(get(URL)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].titulo").value("Clean Code"));
    }

    @Test
    void buscarLibro_200() throws Exception {
        when(libroService.buscarLibro(1L)).thenReturn(libro);
        mockMvc.perform(get(URL + "/1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(10));
    }

    @Test
    void buscarLibro_404() throws Exception {
        when(libroService.buscarLibro(1L)).thenThrow(new ApiException(HttpStatus.NOT_FOUND, "Libro no encontrado"));
        mockMvc.perform(get(URL + "/1")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.timestamp").exists()).andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.path").value(URL + "/1"));
    }

    @Test
    void buscarLibro_idInvalido400() throws Exception {
        mockMvc.perform(get(URL + "/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void actualizarLibro_200() throws Exception {
        when(libroService.actualizarLibro(eq(1L), any())).thenReturn(libro);
        mockMvc.perform(put(URL + "/1").contentType(MediaType.APPLICATION_JSON).content(JSON))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void actualizarLibro_400() throws Exception {
        mockMvc.perform(put(URL + "/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(libroService);
    }

    @Test
    void actualizarLibro_404y409() throws Exception {
        when(libroService.actualizarLibro(eq(1L), any()))
                .thenThrow(new ApiException(HttpStatus.NOT_FOUND, "Libro no encontrado"))
                .thenThrow(new ApiException(HttpStatus.CONFLICT, "ISBN perteneciente a otro libro"));
        mockMvc.perform(put(URL + "/1").contentType(MediaType.APPLICATION_JSON).content(JSON)).andExpect(status().isNotFound());
        mockMvc.perform(put(URL + "/1").contentType(MediaType.APPLICATION_JSON).content(JSON)).andExpect(status().isConflict());
    }

    @Test
    void eliminarLibro_204() throws Exception {
        mockMvc.perform(delete(URL + "/1")).andExpect(status().isNoContent()).andExpect(content().string(""));
        verify(libroService).eliminarLibro(1L);
    }

    @Test
    void eliminarLibro_404() throws Exception {
        doThrow(new ApiException(HttpStatus.NOT_FOUND, "Libro no encontrado")).when(libroService).eliminarLibro(1L);
        mockMvc.perform(delete(URL + "/1")).andExpect(status().isNotFound());
    }

    @Test
    void reservarLibro_200() throws Exception {
        libro.setStock(7);
        when(libroService.reservarLibro(eq(1L), any())).thenReturn(libro);
        mockMvc.perform(post(URL + "/1/reservas").contentType(MediaType.APPLICATION_JSON).content("{\"cantidad\":3}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.stock").value(7));
    }

    @Test
    void reservarLibro_400() throws Exception {
        for (String json : List.of("{}", "{\"cantidad\":0}", "{\"cantidad\":-5}", "{\"cantidad\":2.5}")) {
            mockMvc.perform(post(URL + "/1/reservas").contentType(MediaType.APPLICATION_JSON).content(json))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(libroService);
    }

    @Test
    void reservarLibro_404409422() throws Exception {
        when(libroService.reservarLibro(eq(1L), any()))
                .thenThrow(new ApiException(HttpStatus.NOT_FOUND, "Libro no encontrado"))
                .thenThrow(new ApiException(HttpStatus.CONFLICT, "No existe stock disponible"))
                .thenThrow(new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Stock insuficiente para la reserva"));
        for (int codigo : new int[]{404, 409, 422}) {
            mockMvc.perform(post(URL + "/1/reservas").contentType(MediaType.APPLICATION_JSON).content("{\"cantidad\":3}"))
                    .andExpect(status().is(codigo));
        }
    }

    @Test
    void listarLibros_500() throws Exception {
        when(libroService.listarLibros()).thenThrow(new RuntimeException("Error de base de datos"));
        mockMvc.perform(get(URL)).andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Error interno del servidor"));
    }

    @Test
    void errorDeIntegridad_409y500() throws Exception {
        when(libroService.crearLibro(any()))
                .thenThrow(new DataIntegrityViolationException("Duplicado", new SQLException("Duplicate", "23000", 1062)))
                .thenThrow(new DataIntegrityViolationException("Otro error"));
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(JSON)).andExpect(status().isConflict());
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(JSON)).andExpect(status().isInternalServerError());
    }
}
