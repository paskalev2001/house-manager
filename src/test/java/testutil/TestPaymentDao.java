package testutil;

import org.elDom.dao.PaymentDao;
import org.elDom.entity.Payment;
import org.hibernate.Session;
import org.hibernate.SessionFactory;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public class TestPaymentDao implements PaymentDao {

    private final SessionFactory sessionFactory;

    public TestPaymentDao(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    public Optional<Payment> findByApartmentAndPeriod(long apartmentId, int year, int month) {
        try (Session session = sessionFactory.openSession()) {
            Payment p = session.createQuery(
                            "select p from Payment p " +
                                    "where p.apartment.id = :aId and p.periodYear = :y and p.periodMonth = :m",
                            Payment.class
                    )
                    .setParameter("aId", apartmentId)
                    .setParameter("y", year)
                    .setParameter("m", month)
                    .setMaxResults(1)
                    .uniqueResult();

            return Optional.ofNullable(p);
        }
    }

    @Override
    public Optional<Payment> findByApartmentAndPeriod(Long apartmentId, int year, int month) {
        return Optional.empty();
    }

    @Override
    public List<Payment> findByBuilding(Long buildingId, int year, int month) {
        return List.of();
    }

    @Override
    public BigDecimal sumByCompany(Long companyId, int year, int month) {
        return null;
    }

    @Override
    public BigDecimal sumByEmployee(Long employeeId, int year, int month) {
        return null;
    }

    @Override
    public Payment save(Payment entity) {
        return null;
    }

    @Override
    public Payment update(Payment entity) {
        return null;
    }

    @Override
    public void delete(Payment entity) {

    }

    @Override
    public Optional<Payment> findById(Long aLong) {
        return Optional.empty();
    }

    @Override
    public List<Payment> findAll() {
        return List.of();
    }
}

