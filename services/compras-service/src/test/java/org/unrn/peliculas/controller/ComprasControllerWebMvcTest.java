package org.unrn.peliculas.controller;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.unrn.peliculas.model.CheckoutAttempt;
import org.unrn.peliculas.model.CheckoutState;
import org.unrn.peliculas.model.CompraResponse;
import org.unrn.peliculas.model.PurchaseDocument;
import org.unrn.peliculas.repository.PurchaseRepository;
import org.unrn.peliculas.service.CompraCheckoutService;
import org.unrn.peliculas.service.CompraResponseMapper;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ComprasControllerWebMvcTest {

    @Mock
    private CompraCheckoutService checkoutService;
    @Mock
    private PurchaseRepository purchaseRepository;
    @Mock
    private CompraResponseMapper responseMapper;
    private MockMvc mvc;
    private final Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject("subject").build();

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(
                        new ComprasController(checkoutService, purchaseRepository, responseMapper))
                .setCustomArgumentResolvers(
                        new org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver())
                .setControllerAdvice(new ComprasExceptionHandler())
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void checkoutReturnsCreatedWhenConfirmedAndAcceptedWhenPending() throws Exception {
        CompraResponse confirmed = response("CONFIRMED");
        when(checkoutService.checkout(jwt, "confirmed-key"))
                .thenReturn(new CompraCheckoutService.CheckoutResult(confirmed, true));
        when(checkoutService.checkout(jwt, "pending-key"))
                .thenReturn(new CompraCheckoutService.CheckoutResult(response("PENDING"), false));

        mvc.perform(post("/compras").header("Idempotency-Key", "confirmed-key").with(this::authenticate))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("CONFIRMED"));
        mvc.perform(post("/compras").header("Idempotency-Key", "pending-key").with(this::authenticate))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.estado").value("PENDING"));
    }

    @Test
    void obtieneCompraConfirmadaYPendienteConSusRespuestasCorrespondientes() throws Exception {
        PurchaseDocument confirmed = purchase("confirmed-id");
        confirmed.confirmar();
        when(purchaseRepository.findByIdAndSubject("confirmed-id", "subject"))
                .thenReturn(Optional.of(confirmed));
        when(responseMapper.from(confirmed)).thenReturn(response("CONFIRMED"));

        PurchaseDocument pending = purchase("pending-id");
        when(purchaseRepository.findByIdAndSubject("pending-id", "subject"))
                .thenReturn(Optional.of(pending));
        CheckoutAttempt attempt = new CheckoutAttempt("pending-id", "subject", "key", Instant.now());
        when(checkoutService.ownedAttempt("pending-id", "subject")).thenReturn(attempt);
        when(responseMapper.pending(attempt)).thenReturn(response("PENDING"));

        mvc.perform(get("/compras/confirmed-id").with(this::authenticate))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CONFIRMED"));
        mvc.perform(get("/compras/pending-id").with(this::authenticate))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.checkoutId").value("pending-id"))
                .andExpect(jsonPath("$.estado").value("RECEIVED"))
                .andExpect(jsonPath("$.compra.estado").value("PENDING"));
    }

    @Test
    void retorna404ConErrorJsonParaCompraInexistente() throws Exception {
        when(purchaseRepository.findByIdAndSubject("missing", "subject")).thenReturn(Optional.empty());

        mvc.perform(get("/compras/missing").with(this::authenticate))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No existe la compra."));
    }

    @Test
    void historialDevuelveComprasConfirmadasMapeadas() throws Exception {
        PurchaseDocument purchase = purchase("purchase-id");
        when(purchaseRepository.findAllBySubjectAndStateOrderByFechaDesc("subject", CheckoutState.CONFIRMED))
                .thenReturn(List.of(purchase));
        when(responseMapper.from(purchase)).thenReturn(response("CONFIRMED"));

        mvc.perform(get("/compras").with(this::authenticate))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estado").value("CONFIRMED"));
    }

    @Test
    void convierteErroresInesperadosEnRespuestaGenerica500() throws Exception {
        when(checkoutService.checkout(any(), any())).thenThrow(new IllegalStateException("private details"));

        mvc.perform(post("/compras").header("Idempotency-Key", "key").with(this::authenticate))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("No se pudo completar la operación de compra."));
    }

    private static PurchaseDocument purchase(String id) {
        return new PurchaseDocument(new CheckoutAttempt(id, "subject", "key", Instant.now()), id);
    }

    private static CompraResponse response(String state) {
        return new CompraResponse("purchase", LocalDateTime.now(), 10.0, 0.0,
                new CompraResponse.ClienteResponse(null, "Ana", "Doe", "ana@example.test", null, List.of()),
                List.of(), state, "ARS", 1000, 0, 1000);
    }

    private org.springframework.mock.web.MockHttpServletRequest authenticate(
            org.springframework.mock.web.MockHttpServletRequest request) {
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
        return request;
    }
}
