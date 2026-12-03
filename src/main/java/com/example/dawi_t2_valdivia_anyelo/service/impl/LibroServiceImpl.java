package com.example.dawi_t2_valdivia_anyelo.service.impl;

import com.example.dawi_t2_valdivia_anyelo.dto.*;
import com.example.dawi_t2_valdivia_anyelo.entity.Libro;
import com.example.dawi_t2_valdivia_anyelo.global.ApiException;
import com.example.dawi_t2_valdivia_anyelo.repository.LibroRepository;
import com.example.dawi_t2_valdivia_anyelo.service.ILibroService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class LibroServiceImpl implements ILibroService {
    private final LibroRepository libroRepository;

    public LibroServiceImpl(LibroRepository libroRepository) {
        this.libroRepository = libroRepository;
    }

    @Override
    @Transactional
    public LibroResponse crearLibro(LibroRequest request) {
        if (libroRepository.existsByIsbn(request.getIsbn())) {
            throw new ApiException(HttpStatus.CONFLICT, "El ISBN ya existe");
        }
        Libro libro = new Libro();
        asignarDatos(libro, request);
        return convertir(libroRepository.saveAndFlush(libro));
    }

    @Override
    @Transactional(readOnly = true)
    public List<LibroResponse> listarLibros() {
        return libroRepository.findAll().stream().map(this::convertir).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public LibroResponse buscarLibro(Long id) {
        return convertir(libroRepository.findById(idValido(id)).orElseThrow(this::noEncontrado));
    }

    @Override
    @Transactional
    public LibroResponse actualizarLibro(Long id, LibroRequest request) {
        Libro libro = buscarParaModificar(id);
        if (libroRepository.existsByIsbnAndIdNot(request.getIsbn(), libro.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "ISBN perteneciente a otro libro");
        }
        asignarDatos(libro, request);
        return convertir(libroRepository.saveAndFlush(libro));
    }

    @Override
    @Transactional
    public void eliminarLibro(Long id) {
        libroRepository.delete(buscarParaModificar(id));
    }

    @Override
    @Transactional
    public LibroResponse reservarLibro(Long id, ReservaRequest request) {
        Libro libro = buscarParaModificar(id);
        Integer cantidad = request.getCantidad();
        if (cantidad == null || cantidad <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La cantidad debe ser mayor que cero");
        }
        if (libro.getStock() == 0) {
            throw new ApiException(HttpStatus.CONFLICT, "No existe stock disponible");
        }
        if (cantidad > libro.getStock()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Stock insuficiente para la reserva");
        }
        libro.setStock(libro.getStock() - cantidad);
        return convertir(libroRepository.saveAndFlush(libro));
    }

    private Libro buscarParaModificar(Long id) {
        return libroRepository.buscarParaModificar(idValido(id)).orElseThrow(this::noEncontrado);
    }

    private Integer idValido(Long id) {
        if (id == null || id <= 0 || id > Integer.MAX_VALUE) {
            throw noEncontrado();
        }
        return id.intValue();
    }

    private ApiException noEncontrado() {
        return new ApiException(HttpStatus.NOT_FOUND, "Libro no encontrado");
    }

    private void asignarDatos(Libro libro, LibroRequest request) {
        libro.setTitulo(request.getTitulo());
        libro.setAutor(request.getAutor());
        libro.setIsbn(request.getIsbn());
        libro.setStock(request.getStock());
    }

    private LibroResponse convertir(Libro libro) {
        LibroResponse response = new LibroResponse();
        response.setId(libro.getId().longValue());
        response.setTitulo(libro.getTitulo());
        response.setAutor(libro.getAutor());
        response.setIsbn(libro.getIsbn());
        response.setStock(libro.getStock());
        return response;
    }
}
