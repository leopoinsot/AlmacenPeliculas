package org.unrn.peliculas.model.entity;

import jakarta.persistence.*;
import org.unrn.peliculas.model.Formato;
import org.unrn.peliculas.model.Genero;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "pelicula")
public class Pelicula {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pelicula")
    private Long idPelicula;
    @Column(nullable = false)
    private String titulo;
    private LocalDate fechaSalida;
    @ManyToMany(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinTable(
            name = "pelicula_actor",
            joinColumns = @JoinColumn(name = "id_pelicula"),
            inverseJoinColumns = @JoinColumn(name = "id_actor")
    )
    private List<Actor> actores = new ArrayList<>();
    @ManyToMany(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinTable(
            name = "pelicula_director",
            joinColumns = @JoinColumn(name = "id_pelicula"),
            inverseJoinColumns = @JoinColumn(name = "id_director")
    )
    private List<Director> directores = new ArrayList<>();
    @Enumerated(EnumType.STRING)
    private Formato formato;
    @Enumerated(EnumType.STRING)
    private Genero genero;
    private String sinopsis;
    private String condicion;
    @Column(length = 1000000)
    private String imagenChica;
    @Column(length = 1000000)
    private String imagenGrande;
    private Double precio;
    private int stock;

    protected Pelicula() {
    }

    public Pelicula(
            String titulo, LocalDate fechaSalida, List<Actor> actores, List<Director> directores,
            Formato formato, Genero genero, String sinopsis, String condicion,
            String imagenChica, String imagenGrande, Double precio, int stock) {
        this.titulo = titulo;
        this.fechaSalida = fechaSalida;
        this.actores = actores;
        this.directores = directores;
        this.formato = formato;
        this.genero = genero;
        this.sinopsis = sinopsis;
        this.condicion = condicion;
        this.imagenChica = imagenChica;
        this.imagenGrande = imagenGrande;
        this.precio = precio;
        this.stock = stock;
    }

    public Long getId() {
        return idPelicula;
    }

    public String getTitulo() {
        return titulo;
    }

    public LocalDate getFechaSalida() {
        return fechaSalida;
    }

    public List<Actor> getActores() {
        return actores;
    }

    public List<Director> getDirectores() {
        return directores;
    }

    public Formato getFormato() {
        return formato;
    }

    public Genero getGenero() {
        return genero;
    }

    public String getSinopsis() {
        return sinopsis;
    }

    public String getCondicion() {
        return condicion;
    }

    public String getImagenChica() {
        return imagenChica;
    }

    public String getImagenGrande() {
        return imagenGrande;
    }

    public Double getPrecio() {
        return precio;
    }

    public int getStock() {
        return stock;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public void setFechaSalida(LocalDate fechaSalida) {
        this.fechaSalida = fechaSalida;
    }

    public void setActores(List<Actor> actores) {
        this.actores = actores;
    }

    public void setDirectores(List<Director> directores) {
        this.directores = directores;
    }

    public void setFormato(Formato formato) {
        this.formato = formato;
    }

    public void setGenero(Genero genero) {
        this.genero = genero;
    }

    public void setSinopsis(String sinopsis) {
        this.sinopsis = sinopsis;
    }

    public void setCondicion(String condicion) {
        this.condicion = condicion;
    }

    public void setImagenChica(String imagenChica) {
        this.imagenChica = imagenChica;
    }

    public void setImagenGrande(String imagenGrande) {
        this.imagenGrande = imagenGrande;
    }

    public void setPrecio(Double precio) {
        this.precio = precio;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }
}
