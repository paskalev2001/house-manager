package org.elDom.service;

import org.elDom.entity.Company;

import java.util.List;

public interface CompanyService {
    Company create(Company company);
    Company update(long companyId, Company patch);
    List<Company> listAll();
    void delete(long companyId);
}
