package org.unrn.peliculas.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.unrn.peliculas.model.dto.DescuentoDTO;
import org.unrn.peliculas.model.dto.DescuentoRequest;
import org.unrn.peliculas.service.DescuentoService;

import java.util.List;

@RestController
@RequestMapping("/descuentos")
public class DescuentosController {

    private final DescuentoService descuentoService;

    public DescuentosController(DescuentoService descuentoService) {
        this.descuentoService = descuentoService;
    }

    @GetMapping("/vigentes")
    public List<DescuentoDTO> vigentes(@RequestParam List<Long> peliculaIds) {
        return descuentoService.vigentes(peliculaIds);
    }

    @GetMapping("/publicados")
    public List<DescuentoDTO> publicadosVigentes() {
        return descuentoService.publicadosVigentes();
    }

    @GetMapping
    public List<DescuentoDTO> todos() {
        return descuentoService.todos();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DescuentoDTO crear(@RequestBody DescuentoRequest request) {
        return descuentoService.crear(request);
    }

    @PutMapping("/{id}")
    public DescuentoDTO actualizar(@PathVariable Long id, @RequestBody DescuentoRequest request) {
        return descuentoService.actualizar(id, request);
    }

    @org.springframework.web.bind.annotation.RequestMapping(
            path = "/{id}/publicar", method = {RequestMethod.POST, RequestMethod.PATCH})
    public DescuentoDTO alternarPublicacion(@PathVariable Long id) {
        return descuentoService.alternarPublicacion(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        descuentoService.eliminar(id);
    }
}
