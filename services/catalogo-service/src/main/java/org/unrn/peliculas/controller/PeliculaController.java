package org.unrn.peliculas.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.unrn.peliculas.model.dto.ActorDTO;
import org.unrn.peliculas.model.dto.DirectorDTO;
import org.unrn.peliculas.model.dto.PeliculaDTO;
import org.unrn.peliculas.service.IPeliculaService;
import org.unrn.peliculas.service.StockManager;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/peliculas")
public class PeliculaController {

    @Autowired
    private IPeliculaService peliculaService;
    @Autowired
    private StockManager stockManager;

    // --- PELÍCULAS ---

    @GetMapping
    public ResponseEntity<List<PeliculaDTO>> obtenerPeliculas(@RequestParam("page") int page) {
        if (page < 0) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(peliculaService.obtenerPeliculas(page));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PeliculaDTO> obtenerPelicula(@PathVariable Long id) {
        return ResponseEntity.ok(peliculaService.obtenerPelicula(id));
    }

    @PostMapping
    @Operation(security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<PeliculaDTO> crearPelicula(@RequestBody PeliculaDTO peliculaDTO) {
        PeliculaDTO creada = peliculaService.crearPelicula(peliculaDTO);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @PutMapping("/{id}")
    @Operation(security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<PeliculaDTO> actualizarPelicula(
            @PathVariable Long id,
            @RequestBody PeliculaDTO peliculaDTO) {
        return ResponseEntity.ok(peliculaService.actualizarPelicula(id, peliculaDTO));
    }

    @DeleteMapping("/{id}")
    @Operation(security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Void> eliminarPelicula(@PathVariable Long id) {
        peliculaService.eliminarPelicula(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/stock/descontar")
    public ResponseEntity<Void> descontarStock(@RequestBody Map<Long, Integer> cantidadesPorPelicula) {
        stockManager.descontar(cantidadesPorPelicula);
        return ResponseEntity.noContent().build();
    }

    // --- ACTORES ---

    @GetMapping("/actores")
    @Operation(security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<List<ActorDTO>> obtenerActores() {
        return ResponseEntity.ok(peliculaService.obtenerActores());
    }

    @PostMapping("/actores")
    @Operation(security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ActorDTO> crearActor(@RequestBody ActorDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(peliculaService.crearActor(dto));
    }

    @DeleteMapping("/actores/{id}")
    @Operation(security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Void> eliminarActor(@PathVariable Long id) {
        peliculaService.eliminarActor(id);
        return ResponseEntity.noContent().build();
    }

    // --- DIRECTORES ---

    @GetMapping("/directores")
    @Operation(security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<List<DirectorDTO>> obtenerDirectores() {
        return ResponseEntity.ok(peliculaService.obtenerDirectores());
    }

    @PostMapping("/directores")
    @Operation(security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<DirectorDTO> crearDirector(@RequestBody DirectorDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(peliculaService.crearDirector(dto));
    }

    @DeleteMapping("/directores/{id}")
    @Operation(security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Void> eliminarDirector(@PathVariable Long id) {
        peliculaService.eliminarDirector(id);
        return ResponseEntity.noContent().build();
    }
}
