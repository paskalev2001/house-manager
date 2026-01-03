package org.elDom.dao;

import org.elDom.entity.Company;

import java.math.BigDecimal;
import java.util.List;

public interface CompanyDao extends GenericDao<Company, Long> {

    List<Company> findAllOrderByIncomeDesc();

    List<Company> findAllOrderByIncomeDesc(int year, int month);

    BigDecimal totalIncome(Long companyId);

    BigDecimal totalIncome(Long companyId, int year, int month);
}
