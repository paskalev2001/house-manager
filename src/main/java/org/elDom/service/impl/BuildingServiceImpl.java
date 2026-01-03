package org.elDom.service.impl;

import org.elDom.dao.BuildingDao;
import org.elDom.entity.Building;
import org.elDom.entity.Company;
import org.elDom.entity.Employee;
import org.elDom.service.BuildingService;
import org.elDom.validation.ValidationException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

import java.util.List;

public class BuildingServiceImpl implements BuildingService {

    private final SessionFactory sessionFactory;
    private final BuildingDao buildingDao;

    public BuildingServiceImpl(SessionFactory sessionFactory, BuildingDao buildingDao) {
        this.sessionFactory = sessionFactory;
        this.buildingDao = buildingDao;
    }

    @Override
    public Building createBuilding(long companyId, Building building) {
        if (building == null) throw new ValidationException("Building is null.");
        if (building.getAddress() == null || building.getAddress().trim().isEmpty()) {
            throw new ValidationException("Address is mandatory.");
        }
        building.setAddress(building.getAddress().trim());

        Long chosenEmployeeId = buildingDao.findEmployeeIdWithMinBuildings(companyId);
        if (chosenEmployeeId == null) {
            throw new ValidationException("No active employees in the company. Add one and try again.");
        }

        try (Session session = sessionFactory.openSession()) {
            Transaction tx = session.beginTransaction();

            Company company = session.find(Company.class, companyId);
            if (company == null) throw new ValidationException("No company with ID=" + companyId);

            Employee employee = session.find(Employee.class, chosenEmployeeId);
            if (employee == null) throw new ValidationException("Employee for the assignment not found (ID=" + chosenEmployeeId + ")");

            building.setCompany(company);
            building.setEmployee(employee);

            session.persist(building);

            tx.commit();
            return building;
        }
    }

    @Override
    public Building updateBuilding(long buildingId, Building patch) {
        if (patch == null) throw new ValidationException("Building patch is null.");

        if (patch.getAddress() != null && patch.getAddress().trim().isEmpty()) {
            throw new ValidationException("Address cannot be empty.");
        }

        if (patch.getFloors() != null && patch.getFloors() < 1) {
            throw new ValidationException("Floor count must be >= 1.");
        }
        if (patch.getApartmentsCount() != null && patch.getApartmentsCount() < 0) {
            throw new ValidationException("Apartment count mus be >= 0.");
        }
        if (patch.getTotalArea() != null && patch.getTotalArea() <= 0) {
            throw new ValidationException("Total area must be > 0.");
        }
        if (patch.getCommonArea() != null && patch.getCommonArea() < 0) {
            throw new ValidationException("Common area must be >= 0.");
        }

        try (Session session = sessionFactory.openSession()) {
            Transaction tx = session.beginTransaction();

            Building b = session.find(Building.class, buildingId);
            if (b == null) throw new ValidationException("No building with ID=" + buildingId);

            if (patch.getAddress() != null) b.setAddress(patch.getAddress().trim());
            if (patch.getFloors() != null) b.setFloors(patch.getFloors());
            if (patch.getApartmentsCount() != null) b.setApartmentsCount(patch.getApartmentsCount());
            if (patch.getTotalArea() != null) b.setTotalArea(patch.getTotalArea());
            if (patch.getCommonArea() != null) b.setCommonArea(patch.getCommonArea());

            tx.commit();
            return b;
        }
    }

    @Override
    public void deleteBuilding(long buildingId) {
        try (Session session = sessionFactory.openSession()) {
            Transaction tx = session.beginTransaction();

            Building b = session.find(Building.class, buildingId);
            if (b == null) throw new ValidationException("No building with ID=" + buildingId);

            session.remove(b);

            tx.commit();
        }
    }

    @Override
    public List<Building> listByCompany(long companyId) {
        try (Session session = sessionFactory.openSession()) {
            return session.createQuery(
                    "select b from Building b where b.company.id = :cId order by b.address asc",
                    Building.class
            ).setParameter("cId", companyId).list();
        }
    }

    @Override
    public List<Building> listByEmployee(long employeeId) {
        return buildingDao.findBuildingsByEmployee(employeeId);
    }
}
