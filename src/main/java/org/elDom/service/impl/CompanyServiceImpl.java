package org.elDom.service.impl;

import org.elDom.dao.CompanyDao;
import org.elDom.entity.Company;
import org.elDom.service.CompanyService;
import org.elDom.validation.ValidationException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

import java.util.List;

public class CompanyServiceImpl implements CompanyService {

    private final SessionFactory sessionFactory;
    private final CompanyDao companyDao;

    public CompanyServiceImpl(SessionFactory sessionFactory, CompanyDao companyDao) {
        this.sessionFactory = sessionFactory;
        this.companyDao = companyDao;
    }

    @Override
    public Company create(Company company) {
        validateCompany(company);

        try (Session session = sessionFactory.openSession()) {
            Transaction tx = session.beginTransaction();

            session.persist(company);

            tx.commit();
            return company;
        }
    }

    @Override
    public List<Company> listAll() {

        return companyDao.findAll();
    }

    @Override
    public void delete(long companyId) {
        try (Session session = sessionFactory.openSession()) {
            Transaction tx = session.beginTransaction();

            Company c = session.find(Company.class, companyId);
            if (c == null) {
                throw new ValidationException("No company with ID=" + companyId);
            }

            session.remove(c);

            tx.commit();
        }
    }

    @Override
    public Company update(long companyId, Company patch) {
        validateCompany(patch);

        try (Session session = sessionFactory.openSession()) {
            Transaction tx = session.beginTransaction();

            Company c = session.find(Company.class, companyId);
            if (c == null) throw new ValidationException("No company with ID=" + companyId);

            c.setName(patch.getName());
            c.setEik(patch.getEik());
            c.setAddress(patch.getAddress());
            c.setPhone(patch.getPhone());
            c.setEmail(patch.getEmail());

            tx.commit();
            return c;
        }
    }

    private void validateCompany(Company c) {
        if (c == null) throw new ValidationException("Company is null.");

        String name = c.getName() == null ? "" : c.getName().trim();
        if (name.isEmpty()) throw new ValidationException("Name of the company is mandatory.");
        c.setName(name);

        if (c.getEik() != null && !c.getEik().isBlank()) {
            String eik = c.getEik().trim();
            if (eik.length() < 9 || eik.length() > 13) {
                throw new ValidationException("EIK must be between 9 and 13 characters long.");
            }
            c.setEik(eik);
        } else {
            c.setEik(null);
        }

        c.setAddress(normalizeOptional(c.getAddress()));
        c.setPhone(normalizeOptional(c.getPhone()));
        c.setEmail(normalizeOptional(c.getEmail()));
    }

    private String normalizeOptional(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
