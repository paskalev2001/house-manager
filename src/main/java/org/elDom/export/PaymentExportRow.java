package org.elDom.export;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PaymentExportRow(
        long companyId,
        String companyName,
        long employeeId,
        String employeeName,
        long buildingId,
        String buildingAddress,
        long apartmentId,
        String apartmentNumber,
        BigDecimal amount,
        LocalDate paymentDate
) {}
