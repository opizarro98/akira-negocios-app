package ec.akira.akira_negocios.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class ProductImportPricesTest {

    private static final BigDecimal IVA = new BigDecimal("15");

    /** Para cualquier PVP de 0.01 a 50.00, el precio sin IVA calculado da ese PVP o uno a 1 centavo. */
    @Test
    void retailFromPvpRoundTripsWheneverPossible() {
        int exact = 0;
        for (int cents = 1; cents <= 5000; cents++) {
            BigDecimal pvp = BigDecimal.valueOf(cents, 2);
            BigDecimal retail = ProductImportServiceImpl.retailFromPvp(pvp, IVA, null);
            BigDecimal back = ProductImportServiceImpl.withTax(retail, IVA);
            assertThat(back.subtract(pvp).abs()).isLessThanOrEqualTo(new BigDecimal("0.01"));
            if (back.compareTo(pvp) == 0) {
                exact++;
            }
        }
        // Con el precio sin IVA en 2 decimales y IVA 15%, ~87% de los PVP se pueden obtener exactos
        // (1/1.15); para el resto se avisa en la fila y queda a 1 centavo.
        assertThat(exact).isGreaterThan(4300);
        assertThat(ProductImportServiceImpl.retailFromPvp(new BigDecimal("1.15"), IVA, null))
                .isEqualByComparingTo("1.00");
        assertThat(ProductImportServiceImpl.retailFromPvp(new BigDecimal("2.50"), BigDecimal.ZERO, null))
                .isEqualByComparingTo("2.50");
    }
}
