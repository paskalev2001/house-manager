package org.elDom.service.impl;

import org.elDom.dao.BuildingDao;
import org.elDom.dao.PaymentDao;
import org.elDom.entity.Apartment;
import org.elDom.entity.Building;
import org.elDom.entity.Employee;
import org.elDom.entity.Resident;
import org.elDom.service.TaxService;
import org.elDom.service.ReportService;
import org.hibernate.Session;
import org.hibernate.SessionFactory;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class ReportServiceImpl implements ReportService {

    private final SessionFactory sessionFactory;
    private final BuildingDao buildingDao;
    private final PaymentDao paymentDao;
    private final TaxService taxService;

    public ReportServiceImpl(SessionFactory sessionFactory,
                             BuildingDao buildingDao,
                             PaymentDao paymentDao,
                             TaxService taxService) {
        this.sessionFactory = sessionFactory;
        this.buildingDao = buildingDao;
        this.paymentDao = paymentDao;
        this.taxService = taxService;
    }

    @Override
    public List<String> buildingsByEmployee(long companyId) {
        try (Session session = sessionFactory.openSession()) {
            List<Employee> employees = session.createQuery(
                    "select e from Employee e where e.company.id = :cId order by e.lastName, e.firstName",
                    Employee.class
            ).setParameter("cId", companyId).list();

            List<String> out = new ArrayList<>();
            for (Employee e : employees) {
                List<Building> buildings = session.createQuery(
                        "select b from Building b where b.employee.id = :eId order by b.address",
                        Building.class
                ).setParameter("eId", e.getId()).list();

                out.add(String.format("Employee %d (%s %s) -> count=%d",
                        e.getId(), e.getFirstName(), e.getLastName(), buildings.size()));

                for (Building b : buildings) {
                    out.add("   - Building " + b.getId() + " | " + b.getAddress());
                }
            }
            return out;
        }
    }

    @Override
    public List<String> apartmentsInBuilding(long buildingId) {
        List<Apartment> apartments = buildingDao.findApartmentsByBuilding(buildingId);
        List<String> out = new ArrayList<>();
        out.add("Apartments count=" + apartments.size());
        for (Apartment a : apartments) {
            out.add(String.format("Apartment %d | number=%s | floor=%d | area=%s",
                    a.getId(), a.getNumber(), a.getFloor(), a.getArea()));
        }
        return out;
    }

    @Override
    public List<String> residentsInBuilding(long buildingId) {
        List<Resident> residents = buildingDao.findResidentsByBuilding(buildingId);
        List<String> out = new ArrayList<>();
        out.add("Residents count=" + residents.size());
        for (Resident r : residents) {
            out.add(String.format("Resident %d | %s %s | birthDate=%s | elevator=%s | role=%s",
                    r.getId(), r.getFirstName(), r.getLastName(),
                    r.getBirthDate(), r.isUsesElevator(), r.getRole()));
        }
        return out;
    }

    @Override
    public BigDecimal dueByCompany(long companyId, int year, int month) {
        return taxService.calculateCompanyTax(companyId, year, month);
    }

    @Override
    public BigDecimal dueByBuilding(long buildingId, int year, int month) {
        return taxService.calculateBuildingTax(buildingId, year, month);
    }

    @Override
    public BigDecimal dueByEmployee(long employeeId, int year, int month) {
        try (Session session = sessionFactory.openSession()) {
            List<Long> buildingIds = session.createQuery(
                    "select b.id from Building b where b.employee.id = :eId",
                    Long.class
            ).setParameter("eId", employeeId).list();

            if (buildingIds.isEmpty()) return BigDecimal.ZERO;

            BigDecimal sum = BigDecimal.ZERO;
            for (Long bId : buildingIds) {
                sum = sum.add(taxService.calculateBuildingTax(bId, year, month));
            }
            return sum;
        }
    }

    @Override
    public BigDecimal paidByCompany(long companyId, int year, int month) {
        return paymentDao.sumByCompany(companyId, year, month);
    }

    @Override
    public BigDecimal paidByBuilding(long buildingId, int year, int month) {
        try (Session session = sessionFactory.openSession()) {
            BigDecimal sum = session.createQuery(
                            "select coalesce(sum(p.amount), 0) from Payment p " +
                                    "where p.building.id = :bId and p.periodYear = :y and p.periodMonth = :m",
                            BigDecimal.class
                    ).setParameter("bId", buildingId)
                    .setParameter("y", year)
                    .setParameter("m", month)
                    .uniqueResult();
            return sum == null ? BigDecimal.ZERO : sum;
        }
    }

    @Override
    public BigDecimal paidByEmployee(long employeeId, int year, int month) {
        return paymentDao.sumByEmployee(employeeId, year, month);
    }

    @Override
    public List<CompanyRevenueRow> companiesByRevenue(int year, int month) {
        try (Session session = sessionFactory.openSession()) {
            List<Object[]> rows = session.createQuery(
                            "select c.id, c.name, coalesce(sum(p.amount), 0) " +
                                    "from Company c " +
                                    "left join Payment p on p.company.id = c.id and p.periodYear = :y and p.periodMonth = :m " +
                                    "group by c.id, c.name " +
                                    "order by coalesce(sum(p.amount), 0) desc, c.name asc",
                            Object[].class
                    ).setParameter("y", year)
                    .setParameter("m", month)
                    .list();

            return rows.stream()
                    .map(r -> new CompanyRevenueRow(
                            (Long) r[0],
                            (String) r[1],
                            (BigDecimal) r[2]
                    ))
                    .toList();
        }
    }

}
