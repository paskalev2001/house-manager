package org.elDom.service;

import org.elDom.entity.Tax;

import java.math.BigDecimal;
import java.util.Optional;

public interface TaxService {

    Tax create(long companyId, Tax tax);
    Tax update(long taxId, Tax patch);
    Optional<Tax> getActiveTax(long companyId);
    Optional<Tax> findById(long taxId);

    BigDecimal calculateApartmentTax(long apartmentId, int year, int month);
    BigDecimal calculateBuildingTax(long buildingId, int year, int month);
    BigDecimal calculateCompanyTax(long companyId, int year, int month);
}
