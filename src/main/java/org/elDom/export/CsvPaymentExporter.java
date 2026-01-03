package org.elDom.export;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.format.DateTimeFormatter;

public class CsvPaymentExporter implements PaymentExporter {

    private final Path filePath;
    private final DateTimeFormatter dateFmt = DateTimeFormatter.ISO_LOCAL_DATE;

    public CsvPaymentExporter(String filePath) {
        this.filePath = Paths.get(filePath);
    }

    @Override
    public void export(PaymentExportRow row) {
        try {
            ensureParentDir();

            boolean newFile = Files.notExists(filePath) || Files.size(filePath) == 0;

            try (BufferedWriter w = Files.newBufferedWriter(
                    filePath,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.WRITE,
                    StandardOpenOption.APPEND
            )) {
                if (newFile) {
                    w.write("companyId,companyName,employeeId,employeeName,buildingId,buildingAddress,apartmentId,apartmentNumber,amount,paymentDate");
                    w.newLine();
                }

                w.write(csv(row.companyId()));
                w.write(",");
                w.write(csv(row.companyName()));
                w.write(",");
                w.write(csv(row.employeeId()));
                w.write(",");
                w.write(csv(row.employeeName()));
                w.write(",");
                w.write(csv(row.buildingId()));
                w.write(",");
                w.write(csv(row.buildingAddress()));
                w.write(",");
                w.write(csv(row.apartmentId()));
                w.write(",");
                w.write(csv(row.apartmentNumber()));
                w.write(",");
                w.write(csv(row.amount() == null ? "" : row.amount().toPlainString()));
                w.write(",");
                w.write(csv(row.paymentDate() == null ? "" : row.paymentDate().format(dateFmt)));
                w.newLine();
            }

        } catch (IOException e) {
            System.err.println("WARN: Could not export payment to file: " + e.getMessage());
        }
    }

    private void ensureParentDir() throws IOException {
        Path parent = filePath.getParent();
        if (parent != null && Files.notExists(parent)) {
            Files.createDirectories(parent);
        }
    }

    private static String csv(Object value) {
        if (value == null) return "";
        String s = String.valueOf(value);
        boolean mustQuote = s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r");
        if (!mustQuote) return s;
        s = s.replace("\"", "\"\"");
        return "\"" + s + "\"";
    }
}
