package org.elDom.service.impl;

import org.elDom.entity.*;
import org.elDom.service.TaxService;
import org.elDom.validation.ValidationException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.Optional;

public class TaxServiceImpl implements TaxService {

    private final SessionFactory sessionFactory;

    public TaxServiceImpl(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    @Override
    public Tax create(long companyId, Tax tax) {
        validateTaxInput(tax);

        try (Session session = sessionFactory.openSession()) {
            Transaction tx = session.beginTransaction();

            Company company = session.find(Company.class, companyId);
            if (company == null) throw new ValidationException("No company with ID=" + companyId);

            tax.setCompany(company);

            session.persist(tax);

            tx.commit();
            return tax;
        }
    }

    @Override
    public Tax update(long taxId, Tax patch) {
        if (patch == null) throw new ValidationException("Tax patch is null.");
        validateTaxInput(patch);

        try (Session session = sessionFactory.openSession()) {
            Transaction tx = session.beginTransaction();

            Tax t = session.find(Tax.class, taxId);
            if (t == null) throw new ValidationException("No Tax with ID=" + taxId);

            t.setBaseRatePerSqM(patch.getBaseRatePerSqM());
            t.setExtraPerPersonElevator(patch.getExtraPerPersonElevator());
            t.setExtraPerPet(patch.getExtraPerPet());
            t.setValidFrom(patch.getValidFrom());

            tx.commit();
            return t;
        }
    }

    @Override
    public Optional<Tax> getActiveTax(long companyId) {
        try (Session session = sessionFactory.openSession()) {
            Tax t = session.createQuery(
                            "select t from Tax t where t.company.id = :cId order by t.validFrom desc",
                            Tax.class
                    ).setParameter("cId", companyId)
                    .setMaxResults(1)
                    .uniqueResult();
            return Optional.ofNullable(t);
        }
    }

    @Override
    public Optional<Tax> findById(long taxId) {
        try (Session session = sessionFactory.openSession()) {
            return Optional.ofNullable(session.find(Tax.class, taxId));
        }
    }

    private void validateTaxInput(Tax tax) {
        if (tax == null) throw new ValidationException("Tax is null.");

        if (tax.getBaseRatePerSqM() == null || tax.getBaseRatePerSqM() < 0)
            throw new ValidationException("baseRatePerSqM must be >= 0.");

        if (tax.getExtraPerPersonElevator() == null || tax.getExtraPerPersonElevator() < 0)
            throw new ValidationException("extraPerPersonElevator must be >= 0.");

        if (tax.getExtraPerPet() == null || tax.getExtraPerPet() < 0)
            throw new ValidationException("extraPerPet must be >= 0.");

        if (tax.getValidFrom() == null)
            throw new ValidationException("validFrom is mandatory.");
    }


    @Override
    public BigDecimal calculateApartmentTax(long apartmentId, int year, int month) {
        try (Session session = sessionFactory.openSession()) {

            Apartment ap = session.find(Apartment.class, apartmentId);
            if (ap == null) throw new ValidationException("No apartment with ID=" + apartmentId);

            Building building = ap.getBuilding();
            if (building == null) throw new ValidationException("The apartment has no building. (Inconsistent data)");

            Company company = building.getCompany();
            if (company == null) throw new ValidationException("The building has no company (Inconsistent data).");

            Tax tax = session.createQuery(
                            "select t from Tax t where t.company.id = :cId order by t.validFrom desc",
                            Tax.class
                    ).setParameter("cId", company.getId())
                    .setMaxResults(1)
                    .uniqueResult();

            if (tax == null) throw new ValidationException("No tax was entered for company with ID=" + company.getId());

            BigDecimal baseRatePerSqM = bd(tax.getBaseRatePerSqM());
            BigDecimal extraPerPersonElevator = bd(tax.getExtraPerPersonElevator());
            BigDecimal extraPerPet = bd(tax.getExtraPerPet());

            BigDecimal base = ap.getArea().multiply(baseRatePerSqM);

            List<Resident> residents = session.createQuery(
                    "select r from Resident r where r.apartment.id = :aId",
                    Resident.class
            ).setParameter("aId", apartmentId).list();

            int countOver7UsingElevator = 0;
            for (Resident r : residents) {
                if (!r.isUsesElevator()) continue;
                if (ageYears(r.getBirthDate()) > 7) countOver7UsingElevator++;
            }

            BigDecimal elevatorPart = extraPerPersonElevator.multiply(BigDecimal.valueOf(countOver7UsingElevator));

            int petsCount = 0; // TODO
            BigDecimal petsPart = extraPerPet.multiply(BigDecimal.valueOf(petsCount));

            return base.add(elevatorPart).add(petsPart);
        }
    }

    @Override
    public BigDecimal calculateBuildingTax(long buildingId, int year, int month) {
        try (Session session = sessionFactory.openSession()) {
            Building b = session.find(Building.class, buildingId);
            if (b == null) throw new ValidationException("No building with ID=" + buildingId);

            List<Long> apartmentIds = session.createQuery(
                    "select a.id from Apartment a where a.building.id = :bId",
                    Long.class
            ).setParameter("bId", buildingId).list();

            BigDecimal sum = BigDecimal.ZERO;
            for (Long apId : apartmentIds) {
                sum = sum.add(calculateApartmentTax(apId, year, month));
            }
            return sum;
        }
    }

    @Override
    public BigDecimal calculateCompanyTax(long companyId, int year, int month) {
        try (Session session = sessionFactory.openSession()) {
            Company c = session.find(Company.class, companyId);
            if (c == null) throw new ValidationException("No company with ID=" + companyId);

            List<Long> buildingIds = session.createQuery(
                    "select b.id from Building b where b.company.id = :cId",
                    Long.class
            ).setParameter("cId", companyId).list();

            BigDecimal sum = BigDecimal.ZERO;
            for (Long bId : buildingIds) {
                sum = sum.add(calculateBuildingTax(bId, year, month));
            }
            return sum;
        }
    }

    private static BigDecimal bd(Double v) {
        return v == null ? BigDecimal.ZERO : BigDecimal.valueOf(v);
    }

    private static int ageYears(LocalDate birthDate) {
        if (birthDate == null) return 0;
        return Period.between(birthDate, LocalDate.now()).getYears();
    }
}
