package org.unrn.peliculas.model.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.Check;
import org.unrn.peliculas.model.Formato;
import org.unrn.peliculas.model.Genero;
import org.unrn.peliculas.model.dto.ActorDTO;
import org.unrn.peliculas.model.dto.PeliculaDTO;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Entity
@Table(name = "pelicula")
@Check(name = "ck_pelicula_stock_no_negativo", constraints = "stock >= 0")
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

    @Column(length = 10000)
    private String sinopsis;
    private String condicion;

    @Lob
    private String imagenChica;

    @Lob
    private String imagenGrande;

    private Double precio;
    private int stock;
    @Version
    private Long version;
    @Column(nullable = false)
    private long sumaEstrellasValoraciones;
    @Column(nullable = false)
    private long cantidadValoraciones;

    protected Pelicula() {
    }

    public Pelicula(
            String titulo, LocalDate fechaSalida, List<Actor> actores, List<Director> directores,
            Formato formato, Genero genero, String sinopsis, String condicion,
            String imagenChica, String imagenGrande, Double precio, int stock) {

        validarDatos(titulo, fechaSalida, actores, directores, formato, genero,
                sinopsis, condicion, imagenChica, imagenGrande, precio, stock);

        this.titulo = titulo.trim();
        this.fechaSalida = Objects.requireNonNull(fechaSalida, "La fecha de salida es obligatoria.");
        this.actores = Optional.ofNullable(actores).map(ArrayList::new).orElseGet(ArrayList::new);
        this.directores = Optional.ofNullable(directores).map(ArrayList::new).orElseGet(ArrayList::new);
        this.formato = Objects.requireNonNull(formato, "El formato es obligatorio.");
        this.genero = Objects.requireNonNull(genero, "El género es obligatorio.");
        this.sinopsis = sinopsis;
        this.condicion = condicion;
        this.imagenChica = imagenChica;
        this.imagenGrande = imagenGrande;
        this.precio = precio;
        this.stock = stock;
    }

    public void actualizarDatos(
            String titulo, LocalDate fechaSalida, List<Actor> actores, List<Director> directores,
            Formato formato, Genero genero, String sinopsis, String condicion,
            String imagenChica, String imagenGrande, Double precio, int stock) {

        validarDatos(titulo, fechaSalida, actores, directores, formato, genero,
                sinopsis, condicion, imagenChica, imagenGrande, precio, stock);

        this.titulo = titulo.trim();
        this.fechaSalida = fechaSalida;

        this.actores.clear();
        if (actores != null) {
            this.actores.addAll(actores);
        }

        this.directores.clear();
        if (directores != null) {
            this.directores.addAll(directores);
        }

        this.formato = formato;
        this.genero = genero;
        this.sinopsis = sinopsis;
        this.condicion = condicion;
        this.imagenChica = imagenChica;
        this.imagenGrande = imagenGrande;
        this.precio = precio;
        this.stock = stock;
    }

    private void validarDatos(String titulo, LocalDate fechaSalida, List<Actor> actores, List<Director> directores,
                              Formato formato, Genero genero, String sinopsis, String condicion,
                              String imagenChica, String imagenGrande, Double precio, int stock) {
        validarTextoObligatorio(titulo, "El título es obligatorio.");
        validarTextoObligatorio(sinopsis, "La sinopsis es obligatoria.");
        validarTextoObligatorio(condicion, "La condición es obligatoria.");
        validarTextoObligatorio(imagenChica, "La imagen chica es obligatoria.");
        validarTextoObligatorio(imagenGrande, "La imagen grande es obligatoria.");

        this.fechaSalida = Objects.requireNonNull(fechaSalida, "La fecha de salida es obligatoria.");
        this.formato = Objects.requireNonNull(formato, "El formato es obligatorio.");
        this.genero = Objects.requireNonNull(genero, "El género es obligatorio.");

        Objects.requireNonNull(actores, "Los actores no pueden ser nulos.");

        if(actores.isEmpty()){
            throw new IllegalArgumentException("La película debe tener al menos un actor.");
        }
        Objects.requireNonNull(directores, "directores no puede ser nulo.");

        if(directores.isEmpty()){
            throw new IllegalArgumentException("La película debe tener al menos un director.");
        }
        Objects.requireNonNull(precio, "el precio no puede estar vacio.");

        if (precio <= 0) {
            throw new IllegalArgumentException("El precio debe ser mayor a cero.");
        }
        if (stock < 0) {
            throw new IllegalArgumentException("El stock no puede ser negativo.");
        }
    }

    private void validarTextoObligatorio(String valor, String mensajeError) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensajeError);
        }
    }

    public boolean tieneStockSuficiente(int cantidadRequerida) {
        return cantidadRequerida > 0 && this.stock >= cantidadRequerida;
    }

    public void reducirStock(int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad a reducir debe ser mayor a cero.");
        }
        if (!tieneStockSuficiente(cantidad)) {
            throw new IllegalStateException("No hay suficiente stock para la película: " + this.titulo);
        }
        this.stock -= cantidad;
    }

    public void reponerStock(int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad a reponer debe ser mayor a cero.");
        }
        this.stock = Math.addExact(this.stock, cantidad);
    }

    public Double precio() {
        return this.precio;
    }

    public int stock() {
        return this.stock;
    }

    public void registrarValoracion(int estrellas) {
        if (estrellas < 1 || estrellas > 5) {
            throw new IllegalArgumentException("Las estrellas deben estar entre 1 y 5.");
        }
        sumaEstrellasValoraciones = Math.addExact(sumaEstrellasValoraciones, estrellas);
        cantidadValoraciones = Math.addExact(cantidadValoraciones, 1);
    }

    public double promedioValoraciones() {
        return cantidadValoraciones == 0 ? 0.0 : (double) sumaEstrellasValoraciones / cantidadValoraciones;
    }

    public long cantidadValoraciones() {
        return cantidadValoraciones;
    }

    public PeliculaDTO toDTO() {
        return new PeliculaDTO(
                this.idPelicula,
                this.titulo,
                this.fechaSalida,
                this.actores.stream().map(Actor::toDTO).toList(),
                this.directores.stream().map(Director::toDTO).toList(),
                this.formato,
                this.genero,
                this.sinopsis,
                this.condicion,
                this.imagenChica,
                this.imagenGrande,
                this.precio,
                this.precio,
                this.stock,
                promedioValoraciones(),
                cantidadValoraciones
        );
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Pelicula other)) return false;
        return this.idPelicula != null && Objects.equals(this.idPelicula, other.idPelicula);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}