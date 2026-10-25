package org.unrn.peliculas.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.unrn.peliculas.model.dto.ActorDTO;
import org.unrn.peliculas.model.dto.DirectorDTO;
import org.unrn.peliculas.model.dto.PeliculaDTO;
import org.unrn.peliculas.service.IPeliculaService;

import java.util.List;

@RestController
@RequestMapping("/peliculas")
@CrossOrigin(origins = {"http://localhost:5173", "http://127.0.0.1:5173"})
public class PeliculaController {

    @Autowired
    private IPeliculaService peliculaService;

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
    public ResponseEntity<PeliculaDTO> crearPelicula(@RequestBody PeliculaDTO peliculaDTO) {
        PeliculaDTO creada = peliculaService.crearPelicula(peliculaDTO);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @PutMapping("/{id}")
    public ResponseEntity<PeliculaDTO> actualizarPelicula(
            @PathVariable Long id,
            @RequestBody PeliculaDTO peliculaDTO) {
        return ResponseEntity.ok(peliculaService.actualizarPelicula(id, peliculaDTO));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarPelicula(@PathVariable Long id) {
        peliculaService.eliminarPelicula(id);
        return ResponseEntity.noContent().build();
    }

    // --- ACTORES ---

    @GetMapping("/actores")
    public ResponseEntity<List<ActorDTO>> obtenerActores() {
        return ResponseEntity.ok(peliculaService.obtenerActores());
    }

    @PostMapping("/actores")
    public ResponseEntity<ActorDTO> crearActor(@RequestBody ActorDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(peliculaService.crearActor(dto));
    }

    @DeleteMapping("/actores/{id}")
    public ResponseEntity<Void> eliminarActor(@PathVariable Long id) {
        peliculaService.eliminarActor(id);
        return ResponseEntity.noContent().build();
    }

    // --- DIRECTORES ---

    @GetMapping("/directores")
    public ResponseEntity<List<DirectorDTO>> obtenerDirectores() {
        return ResponseEntity.ok(peliculaService.obtenerDirectores());
    }

    @PostMapping("/directores")
    public ResponseEntity<DirectorDTO> crearDirector(@RequestBody DirectorDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(peliculaService.crearDirector(dto));
    }

    @DeleteMapping("/directores/{id}")
    public ResponseEntity<Void> eliminarDirector(@PathVariable Long id) {
        peliculaService.eliminarDirector(id);
        return ResponseEntity.noContent().build();
    }
}
