package org.unrn.peliculas.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.unrn.peliculas.model.dto.RatingDTO;
import org.unrn.peliculas.model.dto.RatingRequest;
import org.unrn.peliculas.service.RatingService;

import java.util.List;

@RestController
@RequestMapping("/ratings")
public class RatingsController {

    private final RatingService ratingService;

    public RatingsController(RatingService ratingService) {
        this.ratingService = ratingService;
    }

    @PostMapping("/peliculas/{peliculaId}")
    @ResponseStatus(HttpStatus.CREATED)
    public RatingDTO crear(
            @PathVariable Long peliculaId,
            @RequestBody RatingRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return ratingService.crear(peliculaId, request, jwt);
    }

    @GetMapping("/peliculas/{peliculaId}")
    public List<RatingDTO> porPelicula(@PathVariable Long peliculaId) {
        return ratingService.porPelicula(peliculaId);
    }
}
