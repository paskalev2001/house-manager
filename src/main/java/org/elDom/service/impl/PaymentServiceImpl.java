package org.elDom.service.impl;

import org.elDom.dao.PaymentDao;
import org.elDom.entity.*;
import org.elDom.export.PaymentExportRow;
import org.elDom.export.PaymentExporter;
import org.elDom.service.PaymentService;
import org.elDom.validation.ValidationException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

public class PaymentServiceImpl implements PaymentService {

    private final SessionFactory sessionFactory;
    private final PaymentDao paymentDao;
    private final PaymentExporter paymentExporter;

    public PaymentServiceImpl(SessionFactory sessionFactory, PaymentDao paymentDao, PaymentExporter paymentExporter) {
        this.sessionFactory = sessionFactory;
        this.paymentDao = paymentDao;
        this.paymentExporter = paymentExporter;
    }

    @Override
    public Payment pay(long companyId, long employeeId, long buildingId, long apartmentId,
                       BigDecimal amount, LocalDate paymentDate, int year, int month) {

        if (amount == null || amount.signum() < 0) throw new ValidationException("The amount must be >= 0.");
        if (paymentDate == null) throw new ValidationException("Date of pay is mandatory.");
        if (month < 1 || month > 12) throw new ValidationException("Month must be between 1 and 12.");
        if (year < 2000 || year > 2100) throw new ValidationException("Invalid year.");

        Optional<Payment> existing = paymentDao.findByApartmentAndPeriod(apartmentId, year, month);
        if (existing.isPresent()) {
            throw new ValidationException("There is already a payment for this period.");
        }

        try (Session session = sessionFactory.openSession()) {
            Transaction tx = session.beginTransaction();

            Company company = session.find(Company.class, companyId);
            if (company == null) throw new ValidationException("No company with ID=" + companyId);

            Employee employee = session.find(Employee.class, employeeId);
            if (employee == null) throw new ValidationException("No employee with ID=" + employeeId);

            Building building = session.find(Building.class, buildingId);
            if (building == null) throw new ValidationException("No building with ID=" + buildingId);

            Apartment apartment = session.find(Apartment.class, apartmentId);
            if (apartment == null) throw new ValidationException("No apartment with ID=" + apartmentId);

            if (apartment.getBuilding() == null ||
                    apartment.getBuilding().getId() != buildingId) {
                throw new ValidationException("This apartment does not belong to the selected building.");
            }

            if (building.getCompany() == null ||
                    building.getCompany().getId() != companyId) {
                throw new ValidationException("This building does not belong to the selected company.");
            }

            if (employee.getCompany() == null ||
                    employee.getCompany().getId() != companyId) {
                throw new ValidationException("The employee does not belong to the selected company.");
            }

            if (building.getEmployee() == null ||
                    building.getEmployee().getId() != employeeId) {
                throw new ValidationException("This building is not served by the selected employee.");
            }

            Payment p = new Payment();
            p.setAmount(amount);
            p.setPaymentDate(paymentDate);
            p.setPeriodYear(year);
            p.setPeriodMonth(month);

            p.setCompany(company);
            p.setEmployee(employee);
            p.setBuilding(building);
            p.setApartment(apartment);

            session.persist(p);

            tx.commit();

            PaymentExportRow row = new PaymentExportRow(
                    company.getId(), company.getName(),
                    employee.getId(), employee.getFirstName() + " " + employee.getLastName(),
                    building.getId(), building.getAddress(),
                    apartment.getId(), apartment.getNumber(),
                    amount,
                    paymentDate
            );

            paymentExporter.export(row);

            return p;
        }
    }

    @Override
    public Optional<Payment> findByApartmentAndPeriod(long apartmentId, int year, int month) {
        return paymentDao.findByApartmentAndPeriod(apartmentId, year, month);
    }
}
