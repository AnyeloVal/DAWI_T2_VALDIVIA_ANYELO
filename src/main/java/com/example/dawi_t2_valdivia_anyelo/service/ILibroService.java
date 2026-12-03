package com.example.dawi_t2_valdivia_anyelo.service;

import com.example.dawi_t2_valdivia_anyelo.dto.*;
import java.util.List;

public interface ILibroService {
    LibroResponse crearLibro(LibroRequest request);
    List<LibroResponse> listarLibros();
    LibroResponse buscarLibro(Long id);
    LibroResponse actualizarLibro(Long id, LibroRequest request);
    void eliminarLibro(Long id);
    LibroResponse reservarLibro(Long id, ReservaRequest request);
}
