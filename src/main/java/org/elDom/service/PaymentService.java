package org.elDom.service;

import org.elDom.entity.Payment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

public interface PaymentService {
    Payment pay(long companyId, long employeeId, long buildingId, long apartmentId,
                BigDecimal amount, LocalDate paymentDate, int year, int month);

    Optional<Payment> findByApartmentAndPeriod(long apartmentId, int year, int month);
}
