package org.elDom.service.impl;

import org.elDom.entity.Apartment;
import org.elDom.entity.Resident;
import org.elDom.service.ResidentService;
import org.elDom.validation.ValidationException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

import java.time.LocalDate;
import java.util.List;

public class ResidentServiceImpl implements ResidentService {

    private final SessionFactory sessionFactory;

    public ResidentServiceImpl(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    @Override
    public Resident create(long apartmentId, Resident resident) {
        if (resident == null) throw new ValidationException("Resident is null.");

        if (resident.getFirstName() == null || resident.getFirstName().trim().isEmpty())
            throw new ValidationException("First name is mandatory.");
        if (resident.getLastName() == null || resident.getLastName().trim().isEmpty())
            throw new ValidationException("Last name is mandatory.");
        if (resident.getBirthDate() == null)
            throw new ValidationException("BirthDate is mandatory.");

        if (resident.getBirthDate().isAfter(LocalDate.now()))
            throw new ValidationException("BirthDate cannot be in the future.");

        resident.setFirstName(resident.getFirstName().trim());
        resident.setLastName(resident.getLastName().trim());

        if (resident.getRole() == null)
            throw new ValidationException("Role is mandatory (OWNER/RESIDENT/BOTH).");

        try (Session session = sessionFactory.openSession()) {
            Transaction tx = session.beginTransaction();

            Apartment ap = session.find(Apartment.class, apartmentId);
            if (ap == null) throw new ValidationException("No apartment with ID=" + apartmentId);

            resident.setApartment(ap);

            session.persist(resident);

            tx.commit();
            return resident;
        }
    }

    @Override
    public List<Resident> listByBuildingOrderByName(long buildingId) {
        try (Session session = sessionFactory.openSession()) {
            return session.createQuery(
                    "select r from Resident r " +
                            "join r.apartment a " +
                            "where a.building.id = :bId " +
                            "order by r.lastName asc, r.firstName asc",
                    Resident.class
            ).setParameter("bId", buildingId).list();
        }
    }

    @Override
    public List<Resident> listByBuildingOrderByAge(long buildingId) {
        try (Session session = sessionFactory.openSession()) {
            return session.createQuery(
                    "select r from Resident r " +
                            "join r.apartment a " +
                            "where a.building.id = :bId " +
                            "order by r.birthDate asc, r.lastName asc, r.firstName asc",
                    Resident.class
            ).setParameter("bId", buildingId).list();
        }
    }

    @Override
    public void delete(long residentId) {
        try (Session session = sessionFactory.openSession()) {
            Transaction tx = session.beginTransaction();

            Resident r = session.find(Resident.class, residentId);
            if (r == null) throw new ValidationException("No resident with ID=" + residentId);

            session.remove(r);

            tx.commit();
        }
    }

    @Override
    public Resident update(long residentId, Resident patch) {
        if (patch == null) throw new ValidationException("Resident patch is null.");

        if (patch.getFirstName() != null && patch.getFirstName().trim().isEmpty())
            throw new ValidationException("First name cannot be empty.");
        if (patch.getLastName() != null && patch.getLastName().trim().isEmpty())
            throw new ValidationException("Last name cannot be empty.");

        if (patch.getBirthDate() != null && patch.getBirthDate().isAfter(LocalDate.now()))
            throw new ValidationException("BirthDate cannot be in the future.");

        try (Session session = sessionFactory.openSession()) {
            Transaction tx = session.beginTransaction();

            Resident r = session.find(Resident.class, residentId);
            if (r == null) throw new ValidationException("No resident with ID=" + residentId);

            if (patch.getFirstName() != null) r.setFirstName(patch.getFirstName().trim());
            if (patch.getLastName() != null) r.setLastName(patch.getLastName().trim());

            if (patch.getEgn() != null) r.setEgn(normalizeOptional(patch.getEgn()));

            if (patch.getBirthDate() != null) r.setBirthDate(patch.getBirthDate());

            r.setUsesElevator(patch.isUsesElevator());

            if (patch.getRole() != null) r.setRole(patch.getRole());

            tx.commit();
            return r;
        }
    }

    private String normalizeOptional(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

}
