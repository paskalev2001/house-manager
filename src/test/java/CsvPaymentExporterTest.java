package org.elDom.export;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CsvPaymentExporterTest {

    @TempDir
    Path tempDir;

    @Test
    void export_writesHeaderAndRow() throws Exception {
        Path file = tempDir.resolve("payments.csv");
        CsvPaymentExporter exporter = new CsvPaymentExporter(file.toString());

        PaymentExportRow row = new PaymentExportRow(
                1L, "Firm,A",                // contains comma => quoted
                2L, "Ivan \"The Boss\" Petrov",// contains quotes => escaped
                3L, "Sofia, Test 1",
                4L, "12",
                new BigDecimal("200.50"),
                LocalDate.of(2025, 12, 30)
        );

        exporter.export(row);

        List<String> lines = Files.readAllLines(file);

        assertEquals(2, lines.size());
        assertTrue(lines.get(0).startsWith("companyId,companyName"));
        assertTrue(lines.get(1).contains("\"Firm,A\""));
        assertTrue(lines.get(1).contains("\"Ivan \"\"The Boss\"\" Petrov\""));
        assertTrue(lines.get(1).contains("200.50"));
        assertTrue(lines.get(1).contains("2025-12-30"));
    }
}
