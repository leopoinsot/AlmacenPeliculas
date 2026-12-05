package org.unrn.peliculas.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PurchaseItemSnapshotTest {

    @Test
    void normalizaListasAusentesYCalculaMontosPorCantidad() {
        PurchaseItemSnapshot withoutPeople = item(null, null);
        assertThat(withoutPeople.actores()).isEmpty();
        assertThat(withoutPeople.directores()).isEmpty();

        ArrayList<String> actors = new ArrayList<>(List.of("Actor"));
        PurchaseItemSnapshot withPeople = item(actors, List.of("Director"));
        actors.add("Mutated");

        assertThat(withPeople.actores()).containsExactly("Actor");
        assertThat(withPeople.directores()).containsExactly("Director");
        assertThat(withPeople.totalDiscountMinor()).isEqualTo(300);
        assertThat(withPeople.totalPriceMinor()).isEqualTo(2000);
    }

    @Test
    void calculaElDescuentoTotalCuandoUnDocumentoAntiguoNoTieneEseCampo() {
        PurchaseItemSnapshot legacy = new PurchaseItemSnapshot(
                "detail", 7L, "Film", LocalDate.of(2020, 1, 1),
                List.of(), List.of(), "DVD", "Accion", "Sinopsis", "Nuevo",
                "small", "large", 5, 2, 1000, 150, 2000, null);

        assertThat(legacy.totalDiscountMinor()).isEqualTo(300);
        assertThat(legacy.totalPriceMinor()).isEqualTo(1700);
    }

    private static PurchaseItemSnapshot item(List<String> actors, List<String> directors) {
        return new PurchaseItemSnapshot("detail", 7L, "Film", LocalDate.of(2020, 1, 1),
                actors, directors, "DVD", "Accion", "Sinopsis", "Nuevo",
                "small", "large", 5, 2, 1000, 150, 2300);
    }
}
