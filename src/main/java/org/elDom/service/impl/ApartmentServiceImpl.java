package org.elDom.service.impl;

import org.elDom.dao.BuildingDao;
import org.elDom.entity.Apartment;
import org.elDom.entity.Building;
import org.elDom.service.ApartmentService;
import org.elDom.validation.ValidationException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

import java.math.BigDecimal;
import java.util.List;

public class ApartmentServiceImpl implements ApartmentService {

    private final SessionFactory sessionFactory;
    private final BuildingDao buildingDao;

    public ApartmentServiceImpl(SessionFactory sessionFactory, BuildingDao buildingDao) {
        this.sessionFactory = sessionFactory;
        this.buildingDao = buildingDao;
    }

    @Override
    public Apartment create(long buildingId, Apartment apartment) {
        if (apartment == null) throw new ValidationException("Apartment is null.");

        if (apartment.getNumber() == null || apartment.getNumber().trim().isEmpty())
            throw new ValidationException("Apartment Number is mandatory.");
        apartment.setNumber(apartment.getNumber().trim());

        if (apartment.getFloor() == null || apartment.getFloor() < 0)
            throw new ValidationException("Floor must be >= 0.");

        BigDecimal area = apartment.getArea();
        if (area == null || area.signum() <= 0)
            throw new ValidationException("Area must be > 0.");

        try (Session session = sessionFactory.openSession()) {
            Transaction tx = session.beginTransaction();

            Building building = session.find(Building.class, buildingId);
            if (building == null) throw new ValidationException("No building with ID=" + buildingId);

            apartment.setBuilding(building);

            session.persist(apartment);

            tx.commit();
            return apartment;
        }
    }

    @Override
    public List<Apartment> listByBuilding(long buildingId) {
        return buildingDao.findApartmentsByBuilding(buildingId);
    }

    @Override
    public void delete(long apartmentId) {
        try (Session session = sessionFactory.openSession()) {
            Transaction tx = session.beginTransaction();

            Apartment a = session.find(Apartment.class, apartmentId);
            if (a == null) throw new ValidationException("No apartment with ID=" + apartmentId);

            session.remove(a);

            tx.commit();
        }
    }

    @Override
    public Apartment update(long apartmentId, Apartment patch) {
        if (patch == null) throw new ValidationException("Apartment patch is null.");

        if (patch.getNumber() != null && patch.getNumber().trim().isEmpty()) {
            throw new ValidationException("The apartment number cannot be empty.");
        }

        if (patch.getFloor() != null && patch.getFloor() < 0) {
            throw new ValidationException("Floor must be >= 0.");
        }

        if (patch.getArea() != null && patch.getArea().signum() <= 0) {
            throw new ValidationException("Area must be > 0.");
        }

        try (Session session = sessionFactory.openSession()) {
            Transaction tx = session.beginTransaction();

            Apartment a = session.find(Apartment.class, apartmentId);
            if (a == null) throw new ValidationException("No apartment with ID=" + apartmentId);

            if (patch.getNumber() != null) a.setNumber(patch.getNumber().trim());
            if (patch.getFloor() != null) a.setFloor(patch.getFloor());
            if (patch.getArea() != null) a.setArea(patch.getArea());

            tx.commit();
            return a;
        }
    }
}
