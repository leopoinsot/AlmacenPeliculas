package org.unrn.peliculas.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class NotificationHealthController {

    @GetMapping("/notificaciones/health")
    public String health() {
        return "UP";
    }
}
