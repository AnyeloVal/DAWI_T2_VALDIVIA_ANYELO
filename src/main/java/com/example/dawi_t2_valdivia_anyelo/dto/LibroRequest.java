package com.example.dawi_t2_valdivia_anyelo.dto;

import jakarta.validation.constraints.*;

public class LibroRequest {
    @NotBlank
    @Size(max = 100)
    private String titulo;

    @NotBlank
    @Size(max = 100)
    private String autor;

    @NotBlank
    @Pattern(regexp = "^[0-9]{13}$")
    private String isbn;

    @NotNull
    @Min(0)
    private Integer stock;

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getAutor() { return autor; }
    public void setAutor(String autor) { this.autor = autor; }

    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }

    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }

}
