package org.elDom.export;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class PaymentExportRowTest {

    @Test
    void constructorAndAccessors_work() {
        PaymentExportRow row = new PaymentExportRow(
                1L, "FirmA",
                2L, "Ivan Petrov",
                3L, "Sofia, Test 1",
                4L, "12",
                new BigDecimal("200.50"),
                LocalDate.of(2025, 12, 30)
        );

        assertEquals(1L, row.companyId());
        assertEquals("FirmA", row.companyName());
        assertEquals(2L, row.employeeId());
        assertEquals("Ivan Petrov", row.employeeName());
        assertEquals(3L, row.buildingId());
        assertEquals("Sofia, Test 1", row.buildingAddress());
        assertEquals(4L, row.apartmentId());
        assertEquals("12", row.apartmentNumber());
        assertEquals(new BigDecimal("200.50"), row.amount());
        assertEquals(LocalDate.of(2025, 12, 30), row.paymentDate());
    }

    @Test
    void equalsAndHashCode_work() {
        PaymentExportRow a = new PaymentExportRow(
                1L, "FirmA",
                2L, "Ivan Petrov",
                3L, "Sofia, Test 1",
                4L, "12",
                new BigDecimal("200.50"),
                LocalDate.of(2025, 12, 30)
        );

        PaymentExportRow b = new PaymentExportRow(
                1L, "FirmA",
                2L, "Ivan Petrov",
                3L, "Sofia, Test 1",
                4L, "12",
                new BigDecimal("200.50"),
                LocalDate.of(2025, 12, 30)
        );

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void toString_containsKeyFields() {
        PaymentExportRow row = new PaymentExportRow(
                1L, "FirmA",
                2L, "Ivan Petrov",
                3L, "Sofia, Test 1",
                4L, "12",
                new BigDecimal("200.50"),
                LocalDate.of(2025, 12, 30)
        );

        String s = row.toString();
        assertTrue(s.contains("FirmA"));
        assertTrue(s.contains("200.50"));
        assertTrue(s.contains("2025-12-30"));
    }
}
