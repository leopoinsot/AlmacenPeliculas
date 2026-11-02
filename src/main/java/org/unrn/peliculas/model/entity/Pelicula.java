package org.unrn.peliculas.model.entity;

import jakarta.persistence.*;
import org.unrn.peliculas.model.Formato;
import org.unrn.peliculas.model.Genero;
import org.unrn.peliculas.model.dto.ActorDTO;
import org.unrn.peliculas.model.dto.DirectorDTO;
import org.unrn.peliculas.model.dto.PeliculaDTO;

import java.time.LocalDate;
import java.time.LocalDateTime;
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
    @ManyToOne
    @JoinColumn(name = "descuento_id")
    private Descuento descuento;

    protected Pelicula() {
    }

    public Pelicula(
            String titulo, LocalDate fechaSalida, List<Actor> actores, List<Director> directores,
            Formato formato, Genero genero, String sinopsis, String condicion,
            String imagenChica, String imagenGrande, Double precio, int stock) {
        this.titulo = titulo;
        this.fechaSalida = fechaSalida;
        this.actores = actores != null ? new ArrayList<>(actores) : new ArrayList<>();
        this.directores = directores != null ? new ArrayList<>(directores) : new ArrayList<>();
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

    public Descuento getDescuento() {
        return descuento;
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

    public void setDescuento(Descuento descuento) {
        this.descuento = descuento;
    }

    public boolean tieneStockSuficiente(int cantidadRequerida) {
        return this.stock >= cantidadRequerida;
    }

    public void reducirStock(int cantidad) {
        if (cantidad < 0) {
            throw new IllegalArgumentException("La cantidad a reducir no puede ser negativa.");
        }
        if (!tieneStockSuficiente(cantidad)) {
            throw new IllegalStateException("No hay suficiente stock para reducir esa cantidad.");
        }
        this.stock -= cantidad;
    }

    public Double precio() {
        return this.precio;
    }

    public double precioConDescuento(LocalDateTime fecha) {
        if (precio == null || descuento == null) {
            return precio != null ? precio : 0;
        }
        return Math.max(0, precio - descuento.montoAplicable(precio, fecha));
    }

    public String titulo() {
        return this.titulo;
    }

    public PeliculaDTO toDTO() {
        List<ActorDTO> actorDTOs = this.actores != null ? this.actores.stream()
                .map(Actor::toDTO)
                .toList() : List.of();

        List<DirectorDTO> directorDTOs = this.directores != null ? this.directores.stream()
                .map(Director::toDTO)
                .toList() : List.of();

        return new PeliculaDTO(
                this.idPelicula,
                this.titulo,
                this.fechaSalida,
                actorDTOs,
                directorDTOs,
                this.formato,
                this.genero,
                this.sinopsis,
                this.condicion,
                this.imagenChica,
                this.imagenGrande,
                this.precio,
                this.stock
        );
    }
}