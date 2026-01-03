package org.elDom.service.impl;

import org.elDom.dao.BuildingDao;
import org.elDom.dao.EmployeeDao;
import org.elDom.entity.Building;
import org.elDom.entity.Company;
import org.elDom.entity.Employee;
import org.elDom.service.EmployeeService;
import org.elDom.validation.ValidationException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class EmployeeServiceImpl implements EmployeeService {

    private final SessionFactory sessionFactory;
    private final EmployeeDao employeeDao;
    private final BuildingDao buildingDao;

    public EmployeeServiceImpl(SessionFactory sessionFactory, EmployeeDao employeeDao, BuildingDao buildingDao) {
        this.sessionFactory = sessionFactory;
        this.employeeDao = employeeDao;
        this.buildingDao = buildingDao;
    }

    @Override
    public Employee create(long companyId, Employee employee) {
        if (employee == null) throw new ValidationException("Employee is null.");
        if (employee.getFirstName() == null || employee.getFirstName().trim().isEmpty())
            throw new ValidationException("First name is mandatory.");
        if (employee.getLastName() == null || employee.getLastName().trim().isEmpty())
            throw new ValidationException("Last name is mandatory.");

        employee.setFirstName(employee.getFirstName().trim());
        employee.setLastName(employee.getLastName().trim());
        if (employee.getActive() == null) employee.setActive(true);

        try (Session session = sessionFactory.openSession()) {
            Transaction tx = session.beginTransaction();

            Company company = session.find(Company.class, companyId);
            if (company == null) throw new ValidationException("No company with ID=" + companyId);

            employee.setCompany(company);

            session.persist(employee);

            tx.commit();
            return employee;
        }
    }

    @Override
    public List<Employee> listByCompany(long companyId) {
        return employeeDao.findByCompanyOrderByName(companyId);
    }

    @Override
    public List<EmployeeDao.EmployeeBuildingsRow> listByCompanyOrderByBuildingsCountDescER(long companyId) {
        return employeeDao.findByCompanyOrderByBuildingsCountDescER(companyId);
    }

    @Override
    public List<Employee> listByCompanyOrderByBuildingsDesc(long companyId) {
        return employeeDao.findByCompanyOrderByBuildingsCountDesc(companyId);
    }

    @Override
    public void deactivateAndReassign(long employeeId) {
        try (Session session = sessionFactory.openSession()) {
            Transaction tx = session.beginTransaction();

            Employee fired = session.find(Employee.class, employeeId);
            if (fired == null) throw new ValidationException("No employee ID=" + employeeId);

            if (Boolean.FALSE.equals(fired.getActive())) {
                throw new ValidationException("Could not perform operation. The employee is inactive.");
            }

            Company company = fired.getCompany();
            if (company == null) throw new ValidationException("Employee does not have company. (Data is inconsistent).");
            long companyId = company.getId();

            // getting building for the employee
            List<Building> buildingsToReassign = session.createQuery(
                    "select b from Building b where b.employee.id = :eId order by b.id asc",
                    Building.class
            ).setParameter("eId", employeeId).list();

            // getting the canditates for reassignment
            List<Employee> candidates = session.createQuery(
                            "select e from Employee e " +
                                    "where e.company.id = :cId and e.id <> :eId and (e.active = true or e.active is null)",
                            Employee.class
                    ).setParameter("cId", companyId)
                    .setParameter("eId", employeeId)
                    .list();

            if (!buildingsToReassign.isEmpty() && candidates.isEmpty()) {
                throw new ValidationException("There are no employees to redistribute the buildings to.");
            }


            // getting Buildings count per Employee so we can redistribute to the available
            Map<Long, Long> load = session.createQuery(
                            "select e.id, count(b.id) " +
                                    "from Employee e left join Building b on b.employee.id = e.id " +
                                    "where e.id in (:ids) " +
                                    "group by e.id",
                            Object[].class
                    ).setParameterList("ids", candidates.stream().map(Employee::getId).collect(Collectors.toList()))
                    .list()
                    .stream()
                    .collect(Collectors.toMap(
                            row -> (Long) row[0],
                            row -> (Long) row[1]
                    ));

            for (Employee e : candidates) load.putIfAbsent(e.getId(), 0L);

            // Redistributing to the employee with least amount of building
            for (Building b : buildingsToReassign) {
                Employee target = candidates.stream()
                        .min(Comparator.<Employee>comparingLong(e -> load.getOrDefault(e.getId(), 0L))
                                .thenComparingLong(Employee::getId))
                        .orElseThrow();

                b.setEmployee(target);
                load.put(target.getId(), load.get(target.getId()) + 1);
            }

            fired.setActive(false);

            tx.commit();
        }
    }

    @Override
    public Employee update(long employeeId, Employee patch) {
        if (patch == null) throw new ValidationException("Employee patch is null.");

        if (patch.getFirstName() == null || patch.getFirstName().trim().isEmpty())
            throw new ValidationException("First Name is mandatory.");
        if (patch.getLastName() == null || patch.getLastName().trim().isEmpty())
            throw new ValidationException("Last Name is mandatory.");

        patch.setFirstName(patch.getFirstName().trim());
        patch.setLastName(patch.getLastName().trim());

        try (Session session = sessionFactory.openSession()) {
            Transaction tx = session.beginTransaction();

            Employee e = session.find(Employee.class, employeeId);
            if (e == null) throw new ValidationException("No employee with ID=" + employeeId);

            e.setFirstName(patch.getFirstName());
            e.setLastName(patch.getLastName());
            e.setEgn(normalizeOptional(patch.getEgn()));
            e.setPhone(normalizeOptional(patch.getPhone()));
            e.setEmail(normalizeOptional(patch.getEmail()));

            if (patch.getActive() != null) {
                e.setActive(patch.getActive());
            }

            tx.commit();
            return e;
        }
    }

    private String normalizeOptional(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
