package org.elDom.service;

import java.math.BigDecimal;
import java.util.List;

public interface ReportService {

    List<String> buildingsByEmployee(long companyId);

    List<String> apartmentsInBuilding(long buildingId);

    List<String> residentsInBuilding(long buildingId);

    BigDecimal dueByCompany(long companyId, int year, int month);
    BigDecimal dueByBuilding(long buildingId, int year, int month);
    BigDecimal dueByEmployee(long employeeId, int year, int month);

    BigDecimal paidByCompany(long companyId, int year, int month);
    BigDecimal paidByBuilding(long buildingId, int year, int month);
    BigDecimal paidByEmployee(long employeeId, int year, int month);

    List<CompanyRevenueRow> companiesByRevenue(int year, int month);

    record CompanyRevenueRow(long companyId, String companyName, BigDecimal paid) {}
}
