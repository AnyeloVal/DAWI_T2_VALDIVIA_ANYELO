package com.example.dawi_t2_valdivia_anyelo.service.impl;

import com.example.dawi_t2_valdivia_anyelo.dto.*;
import com.example.dawi_t2_valdivia_anyelo.entity.Libro;
import com.example.dawi_t2_valdivia_anyelo.global.ApiException;
import com.example.dawi_t2_valdivia_anyelo.repository.LibroRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LibroServiceImplTest {
    @Mock private LibroRepository libroRepository;
    @InjectMocks private LibroServiceImpl libroService;
    private Libro libro;
    private LibroRequest request;

    @BeforeEach
    void setUp() {
        libro = new Libro();
        libro.setId(1);
        libro.setTitulo("Clean Code");
        libro.setAutor("Robert C. Martin");
        libro.setIsbn("9780132350884");
        libro.setStock(10);
        request = new LibroRequest();
        request.setTitulo(libro.getTitulo());
        request.setAutor(libro.getAutor());
        request.setIsbn(libro.getIsbn());
        request.setStock(libro.getStock());
    }

    @Test
    void crearLibro_correctamente() {
        when(libroRepository.saveAndFlush(any(Libro.class))).thenAnswer(inv -> {
            Libro guardado = inv.getArgument(0);
            guardado.setId(1);
            return guardado;
        });
        LibroResponse resultado = libroService.crearLibro(request);
        assertEquals(1L, resultado.getId());
        assertEquals(request.getTitulo(), resultado.getTitulo());
        assertEquals(request.getAutor(), resultado.getAutor());
        assertEquals(request.getIsbn(), resultado.getIsbn());
        assertEquals(10, resultado.getStock());
        verify(libroRepository).saveAndFlush(any(Libro.class));
    }

    @Test
    void crearLibro_isbnDuplicado() {
        when(libroRepository.existsByIsbn(request.getIsbn())).thenReturn(true);
        assertEquals(HttpStatus.CONFLICT, assertThrows(ApiException.class,
                () -> libroService.crearLibro(request)).getStatus());
        verify(libroRepository, never()).saveAndFlush(any());
    }

    @Test
    void listarLibros_retornaLista() {
        when(libroRepository.findAll()).thenReturn(List.of(libro));
        assertEquals(1, libroService.listarLibros().size());
    }

    @Test
    void listarLibros_listaVacia() {
        when(libroRepository.findAll()).thenReturn(List.of());
        assertTrue(libroService.listarLibros().isEmpty());
    }

    @Test
    void buscarLibro_existente() {
        when(libroRepository.findById(1)).thenReturn(Optional.of(libro));
        assertEquals(1L, libroService.buscarLibro(1L).getId());
    }

    @Test
    void buscarLibro_inexistente() {
        when(libroRepository.findById(1)).thenReturn(Optional.empty());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ApiException.class,
                () -> libroService.buscarLibro(1L)).getStatus());
    }

    @Test
    void buscarLibro_idFueraDeRango() {
        for (Long id : new Long[]{null, 0L, 2147483648L}) {
            assertEquals(HttpStatus.NOT_FOUND, assertThrows(ApiException.class,
                    () -> libroService.buscarLibro(id)).getStatus());
        }
        verifyNoInteractions(libroRepository);
    }

    @Test
    void actualizarLibro_correctamente() {
        when(libroRepository.buscarParaModificar(1)).thenReturn(Optional.of(libro));
        when(libroRepository.saveAndFlush(libro)).thenReturn(libro);
        request.setTitulo("Nuevo título");
        request.setStock(20);
        LibroResponse resultado = libroService.actualizarLibro(1L, request);
        assertEquals("Nuevo título", resultado.getTitulo());
        assertEquals(20, resultado.getStock());
        verify(libroRepository).existsByIsbnAndIdNot(request.getIsbn(), 1);
    }

    @Test
    void actualizarLibro_isbnDeOtroLibro() {
        when(libroRepository.buscarParaModificar(1)).thenReturn(Optional.of(libro));
        when(libroRepository.existsByIsbnAndIdNot(request.getIsbn(), 1)).thenReturn(true);
        assertEquals(HttpStatus.CONFLICT, assertThrows(ApiException.class,
                () -> libroService.actualizarLibro(1L, request)).getStatus());
        verify(libroRepository, never()).saveAndFlush(any());
    }

    @Test
    void actualizarLibro_inexistente() {
        when(libroRepository.buscarParaModificar(1)).thenReturn(Optional.empty());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ApiException.class,
                () -> libroService.actualizarLibro(1L, request)).getStatus());
    }

    @Test
    void eliminarLibro_correctamente() {
        when(libroRepository.buscarParaModificar(1)).thenReturn(Optional.of(libro));
        libroService.eliminarLibro(1L);
        verify(libroRepository).delete(libro);
    }

    @Test
    void eliminarLibro_inexistente() {
        when(libroRepository.buscarParaModificar(1)).thenReturn(Optional.empty());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ApiException.class,
                () -> libroService.eliminarLibro(1L)).getStatus());
        verify(libroRepository, never()).delete(any());
    }

    @Test
    void reservarLibro_descuentaStock() {
        when(libroRepository.buscarParaModificar(1)).thenReturn(Optional.of(libro));
        when(libroRepository.saveAndFlush(libro)).thenReturn(libro);
        assertEquals(7, libroService.reservarLibro(1L, reserva(3)).getStock());
        assertEquals(7, libro.getStock());
    }

    @Test
    void reservarLibro_stockExacto() {
        when(libroRepository.buscarParaModificar(1)).thenReturn(Optional.of(libro));
        when(libroRepository.saveAndFlush(libro)).thenReturn(libro);
        assertEquals(0, libroService.reservarLibro(1L, reserva(10)).getStock());
    }

    @Test
    void reservarLibro_cantidadInvalida() {
        when(libroRepository.buscarParaModificar(1)).thenReturn(Optional.of(libro));
        for (Integer cantidad : new Integer[]{null, 0, -5}) {
            assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ApiException.class,
                    () -> libroService.reservarLibro(1L, reserva(cantidad))).getStatus());
        }
        verify(libroRepository, never()).saveAndFlush(any());
    }

    @Test
    void reservarLibro_sinStock() {
        libro.setStock(0);
        when(libroRepository.buscarParaModificar(1)).thenReturn(Optional.of(libro));
        assertEquals(HttpStatus.CONFLICT, assertThrows(ApiException.class,
                () -> libroService.reservarLibro(1L, reserva(1))).getStatus());
        verify(libroRepository, never()).saveAndFlush(any());
    }

    @Test
    void reservarLibro_stockInsuficiente() {
        when(libroRepository.buscarParaModificar(1)).thenReturn(Optional.of(libro));
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, assertThrows(ApiException.class,
                () -> libroService.reservarLibro(1L, reserva(11))).getStatus());
        assertEquals(10, libro.getStock());
        verify(libroRepository, never()).saveAndFlush(any());
    }

    @Test
    void reservarLibro_inexistente() {
        when(libroRepository.buscarParaModificar(1)).thenReturn(Optional.empty());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ApiException.class,
                () -> libroService.reservarLibro(1L, reserva(3))).getStatus());
    }

    private ReservaRequest reserva(Integer cantidad) {
        ReservaRequest r = new ReservaRequest();
        r.setCantidad(cantidad);
        return r;
    }
}
