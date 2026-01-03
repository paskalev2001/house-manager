package service;

import org.elDom.dao.PaymentDao;
import org.elDom.dao.PaymentDaoHibernate;
import org.elDom.entity.*;
import org.elDom.export.PaymentExportRow;
import org.elDom.service.PaymentService;
import org.elDom.service.impl.PaymentServiceImpl;
import org.elDom.validation.ValidationException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.junit.jupiter.api.*;
import testutil.FakePaymentExporter;
import testutil.TestDb;
import testutil.TestSessionFactoryUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class PaymentServiceImplTest {

    private static SessionFactory sf;

    private PaymentService service;
    private FakePaymentExporter exporter;

    @BeforeAll
    static void beforeAll() {
        sf = TestSessionFactoryUtil.getSessionFactory();
    }

    @AfterAll
    static void afterAll() {
        TestSessionFactoryUtil.shutdown();
    }

    @BeforeEach
    void setUp() {
        TestDb.clearAll(sf);
        exporter = new FakePaymentExporter();
        PaymentDao paymentDao = new PaymentDaoHibernate(sf);
        service = new PaymentServiceImpl(sf, paymentDao, exporter);
    }

    // ---------------- SUCCESS ----------------

    @Test
    void pay_success_persists_and_exports() {
        var seed = TestDb.seedMinimalGraph(sf);

        Payment p = service.pay(
                seed.companyId(), seed.employeeId(), seed.buildingId(), seed.apartmentId(),
                new BigDecimal("200.00"),
                LocalDate.of(2029, 2, 10),
                2029, 2
        );

        assertNotNull(p);
        assertTrue(p.getId() > 0);

        try (Session s = sf.openSession()) {
            Payment fromDb = s.find(Payment.class, p.getId());
            assertNotNull(fromDb);
            assertEquals(new BigDecimal("200.00"), fromDb.getAmount());
            assertEquals(LocalDate.of(2029, 2, 10), fromDb.getPaymentDate());
            assertEquals(2029, fromDb.getPeriodYear());
            assertEquals(2, fromDb.getPeriodMonth());
        }

        assertEquals(1, exporter.getExported().size());
        PaymentExportRow row = exporter.getExported().get(0);
        assertEquals(seed.companyId(), row.companyId());
        assertEquals(seed.employeeId(), row.employeeId());
        assertEquals(seed.buildingId(), row.buildingId());
        assertEquals(seed.apartmentId(), row.apartmentId());
        assertEquals(new BigDecimal("200.00"), row.amount());
        assertEquals(LocalDate.of(2029, 2, 10), row.paymentDate());
    }

    // INPUT VALIDATION

    @Test
    void pay_amountNull_throws_and_doesNotExport() {
        var seed = TestDb.seedMinimalGraph(sf);

        assertThrows(ValidationException.class, () -> service.pay(
                seed.companyId(), seed.employeeId(), seed.buildingId(), seed.apartmentId(),
                null,
                LocalDate.of(2029, 2, 10),
                2029, 2
        ));
        assertEquals(0, exporter.getExported().size());
    }

    @Test
    void pay_amountNegative_throws_and_doesNotExport() {
        var seed = TestDb.seedMinimalGraph(sf);

        assertThrows(ValidationException.class, () -> service.pay(
                seed.companyId(), seed.employeeId(), seed.buildingId(), seed.apartmentId(),
                new BigDecimal("-0.01"),
                LocalDate.of(2029, 2, 10),
                2029, 2
        ));
        assertEquals(0, exporter.getExported().size());
    }

    @Test
    void pay_paymentDateNull_throws_and_doesNotExport() {
        var seed = TestDb.seedMinimalGraph(sf);

        assertThrows(ValidationException.class, () -> service.pay(
                seed.companyId(), seed.employeeId(), seed.buildingId(), seed.apartmentId(),
                new BigDecimal("10.00"),
                null,
                2029, 2
        ));
        assertEquals(0, exporter.getExported().size());
    }

    @Test
    void pay_invalidMonth_throws_and_doesNotExport() {
        var seed = TestDb.seedMinimalGraph(sf);

        assertThrows(ValidationException.class, () -> service.pay(
                seed.companyId(), seed.employeeId(), seed.buildingId(), seed.apartmentId(),
                new BigDecimal("10.00"),
                LocalDate.of(2029, 2, 10),
                2029, 0
        ));
        assertEquals(0, exporter.getExported().size());

        assertThrows(ValidationException.class, () -> service.pay(
                seed.companyId(), seed.employeeId(), seed.buildingId(), seed.apartmentId(),
                new BigDecimal("10.00"),
                LocalDate.of(2029, 2, 10),
                2029, 13
        ));
        assertEquals(0, exporter.getExported().size());
    }

    @Test
    void pay_invalidYear_throws_and_doesNotExport() {
        var seed = TestDb.seedMinimalGraph(sf);

        assertThrows(ValidationException.class, () -> service.pay(
                seed.companyId(), seed.employeeId(), seed.buildingId(), seed.apartmentId(),
                new BigDecimal("10.00"),
                LocalDate.of(2029, 2, 10),
                1999, 2
        ));

        assertThrows(ValidationException.class, () -> service.pay(
                seed.companyId(), seed.employeeId(), seed.buildingId(), seed.apartmentId(),
                new BigDecimal("10.00"),
                LocalDate.of(2029, 2, 10),
                2101, 2
        ));

        assertEquals(0, exporter.getExported().size());
    }

    // UNIQUENESS

    @Test
    void pay_duplicatePeriod_throwsValidationException_and_doesNotExportSecondTime() {
        var seed = TestDb.seedMinimalGraph(sf);

        service.pay(seed.companyId(), seed.employeeId(), seed.buildingId(), seed.apartmentId(),
                new BigDecimal("10.00"), LocalDate.of(2029, 2, 1), 2029, 2);

        assertThrows(ValidationException.class, () -> service.pay(
                seed.companyId(), seed.employeeId(), seed.buildingId(), seed.apartmentId(),
                new BigDecimal("11.00"), LocalDate.of(2029, 2, 2), 2029, 2
        ));

        assertEquals(1, exporter.getExported().size());
    }

    // NOT FOUND CHECKS

    @Test
    void pay_companyNotFound_throws_and_doesNotExport() {
        var seed = TestDb.seedMinimalGraph(sf);

        assertThrows(ValidationException.class, () -> service.pay(
                99999L, seed.employeeId(), seed.buildingId(), seed.apartmentId(),
                new BigDecimal("10.00"), LocalDate.of(2029, 2, 1), 2029, 2
        ));
        assertEquals(0, exporter.getExported().size());
    }

    @Test
    void pay_employeeNotFound_throws_and_doesNotExport() {
        var seed = TestDb.seedMinimalGraph(sf);

        assertThrows(ValidationException.class, () -> service.pay(
                seed.companyId(), 99999L, seed.buildingId(), seed.apartmentId(),
                new BigDecimal("10.00"), LocalDate.of(2029, 2, 1), 2029, 2
        ));
        assertEquals(0, exporter.getExported().size());
    }

    @Test
    void pay_buildingNotFound_throws_and_doesNotExport() {
        var seed = TestDb.seedMinimalGraph(sf);

        assertThrows(ValidationException.class, () -> service.pay(
                seed.companyId(), seed.employeeId(), 99999L, seed.apartmentId(),
                new BigDecimal("10.00"), LocalDate.of(2029, 2, 1), 2029, 2
        ));
        assertEquals(0, exporter.getExported().size());
    }

    @Test
    void pay_apartmentNotFound_throws_and_doesNotExport() {
        var seed = TestDb.seedMinimalGraph(sf);

        assertThrows(ValidationException.class, () -> service.pay(
                seed.companyId(), seed.employeeId(), seed.buildingId(), 99999L,
                new BigDecimal("10.00"), LocalDate.of(2029, 2, 1), 2029, 2
        ));
        assertEquals(0, exporter.getExported().size());
    }

    // CONSISTENCY RULES

    @Test
    void pay_apartmentDoesNotBelongToBuilding_throws() {
        long companyId, employeeId, building1Id, building2Id, apartmentInB2Id;

        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();

            Company c = new Company(); c.setName("C"); s.persist(c); companyId = c.getId();
            Employee e = new Employee(); e.setFirstName("E"); e.setLastName("E"); e.setCompany(c); s.persist(e); employeeId = e.getId();

            Building b1 = new Building(); b1.setCompany(c); b1.setEmployee(e); b1.setAddress("B1"); s.persist(b1); building1Id = b1.getId();
            Building b2 = new Building(); b2.setCompany(c); b2.setEmployee(e); b2.setAddress("B2"); s.persist(b2); building2Id = b2.getId();

            Apartment apB2 = new Apartment(); apB2.setBuilding(b2); apB2.setNumber("1"); apB2.setFloor(1L); apB2.setArea(new BigDecimal("10")); s.persist(apB2);
            apartmentInB2Id = apB2.getId();

            tx.commit();
        }

        assertThrows(ValidationException.class, () -> service.pay(
                companyId, employeeId, building1Id, apartmentInB2Id,
                new BigDecimal("10.00"), LocalDate.of(2029, 2, 1), 2029, 2
        ));
        assertEquals(0, exporter.getExported().size());
    }

    @Test
    void pay_buildingDoesNotBelongToCompany_throws() {
        long company1Id, company2Id, employeeOfC1Id, buildingOfC2Id, apartmentOfC2Id;

        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();

            Company c1 = new Company(); c1.setName("C1"); s.persist(c1); company1Id = c1.getId();
            Company c2 = new Company(); c2.setName("C2"); s.persist(c2); company2Id = c2.getId();

            Employee e1 = new Employee(); e1.setFirstName("E"); e1.setLastName("1"); e1.setCompany(c1); s.persist(e1); employeeOfC1Id = e1.getId();

            Employee e2 = new Employee(); e2.setFirstName("E"); e2.setLastName("2"); e2.setCompany(c2); s.persist(e2);

            Building b2 = new Building(); b2.setCompany(c2); b2.setEmployee(e2); b2.setAddress("B2"); s.persist(b2); buildingOfC2Id = b2.getId();
            Apartment ap = new Apartment(); ap.setBuilding(b2); ap.setNumber("1"); ap.setFloor(1L); ap.setArea(new BigDecimal("10")); s.persist(ap); apartmentOfC2Id = ap.getId();

            tx.commit();
        }

        assertThrows(ValidationException.class, () -> service.pay(
                company1Id, employeeOfC1Id, buildingOfC2Id, apartmentOfC2Id,
                new BigDecimal("10.00"), LocalDate.of(2029, 2, 1), 2029, 2
        ));
        assertEquals(0, exporter.getExported().size());
    }

    @Test
    void pay_employeeDoesNotBelongToCompany_throws() {
        long company1Id, employeeOfC2Id, buildingOfC1Id, apartmentOfC1Id;

        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();

            Company c1 = new Company(); c1.setName("C1"); s.persist(c1); company1Id = c1.getId();
            Company c2 = new Company(); c2.setName("C2"); s.persist(c2);

            Employee e2 = new Employee(); e2.setFirstName("E"); e2.setLastName("2"); e2.setCompany(c2); s.persist(e2); employeeOfC2Id = e2.getId();

            Employee e1 = new Employee(); e1.setFirstName("E"); e1.setLastName("1"); e1.setCompany(c1); s.persist(e1);

            Building b1 = new Building(); b1.setCompany(c1); b1.setEmployee(e1); b1.setAddress("B1"); s.persist(b1); buildingOfC1Id = b1.getId();
            Apartment ap1 = new Apartment(); ap1.setBuilding(b1); ap1.setNumber("1"); ap1.setFloor(1L); ap1.setArea(new BigDecimal("10")); s.persist(ap1); apartmentOfC1Id = ap1.getId();

            tx.commit();
        }

        assertThrows(ValidationException.class, () -> service.pay(
                company1Id, employeeOfC2Id, buildingOfC1Id, apartmentOfC1Id,
                new BigDecimal("10.00"), LocalDate.of(2029, 2, 1), 2029, 2
        ));
        assertEquals(0, exporter.getExported().size());
    }

    @Test
    void pay_buildingNotServedByEmployee_throws() {
        long companyId, e1Id, e2Id, buildingId, apartmentId;

        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();

            Company c = new Company(); c.setName("C"); s.persist(c); companyId = c.getId();

            Employee e1 = new Employee(); e1.setFirstName("A"); e1.setLastName("A"); e1.setCompany(c); s.persist(e1); e1Id = e1.getId();
            Employee e2 = new Employee(); e2.setFirstName("B"); e2.setLastName("B"); e2.setCompany(c); s.persist(e2); e2Id = e2.getId();

            Building b = new Building(); b.setCompany(c); b.setEmployee(e1); b.setAddress("Addr"); s.persist(b); buildingId = b.getId();
            Apartment ap = new Apartment(); ap.setBuilding(b); ap.setNumber("1"); ap.setFloor(1L); ap.setArea(new BigDecimal("10")); s.persist(ap); apartmentId = ap.getId();

            tx.commit();
        }

        assertThrows(ValidationException.class, () -> service.pay(
                companyId, e2Id, buildingId, apartmentId,
                new BigDecimal("10.00"), LocalDate.of(2029, 2, 1), 2029, 2
        ));
        assertEquals(0, exporter.getExported().size());
    }

    // findByApartmentAndPeriod

    @Test
    void findByApartmentAndPeriod_returnsEmpty_whenNoPayment() {
        var seed = TestDb.seedMinimalGraph(sf);

        Optional<Payment> p = service.findByApartmentAndPeriod(seed.apartmentId(), 2029, 2);
        assertTrue(p.isEmpty());
    }

    @Test
    void findByApartmentAndPeriod_returnsPresent_whenExists() {
        var seed = TestDb.seedMinimalGraph(sf);

        service.pay(seed.companyId(), seed.employeeId(), seed.buildingId(), seed.apartmentId(),
                new BigDecimal("10.00"), LocalDate.of(2029, 2, 1), 2029, 2);

        Optional<Payment> p = service.findByApartmentAndPeriod(seed.apartmentId(), 2029, 2);
        assertTrue(p.isPresent());
        assertEquals(new BigDecimal("10.00"), p.get().getAmount());
    }
}
