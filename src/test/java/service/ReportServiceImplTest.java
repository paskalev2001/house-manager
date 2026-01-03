package service;

import org.elDom.dao.BuildingDao;
import org.elDom.dao.BuildingDaoHibernate;
import org.elDom.dao.PaymentDao;
import org.elDom.dao.PaymentDaoHibernate;
import org.elDom.entity.*;
import org.elDom.service.ReportService;
import org.elDom.service.TaxService;
import org.elDom.service.impl.ReportServiceImpl;
import org.elDom.service.impl.TaxServiceImpl;
import org.elDom.validation.ValidationException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.junit.jupiter.api.*;
import testutil.TestDb;
import testutil.TestSessionFactoryUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReportServiceImplTest {

    private static SessionFactory sf;

    private ReportService reportService;
    private TaxService taxService;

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

        BuildingDao buildingDao = new BuildingDaoHibernate(sf);
        PaymentDao paymentDao = new PaymentDaoHibernate(sf);
        taxService = new TaxServiceImpl(sf);

        reportService = new ReportServiceImpl(sf, buildingDao, paymentDao, taxService);
    }

    // apartmentsInBuilding

    @Test
    void apartmentsInBuilding_returnsCountAndSortedByFloorThenNumber_lexicographicNumber() {
        long buildingId;

        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();

            Company c = new Company(); c.setName("C"); s.persist(c);
            Employee e = new Employee(); e.setFirstName("Ivan"); e.setLastName("Petrov"); e.setCompany(c); s.persist(e);

            Building b = new Building(); b.setCompany(c); b.setEmployee(e); b.setAddress("Addr"); s.persist(b);
            buildingId = b.getId();

            // floor 1: number "10" should come before "2" (String ordering)
            Apartment a1_2 = new Apartment(); a1_2.setBuilding(b); a1_2.setFloor(1L); a1_2.setNumber("2"); a1_2.setArea(new BigDecimal("40")); s.persist(a1_2);
            Apartment a1_10 = new Apartment(); a1_10.setBuilding(b); a1_10.setFloor(1L); a1_10.setNumber("10"); a1_10.setArea(new BigDecimal("45")); s.persist(a1_10);

            Apartment a2_1 = new Apartment(); a2_1.setBuilding(b); a2_1.setFloor(2L); a2_1.setNumber("1"); a2_1.setArea(new BigDecimal("50")); s.persist(a2_1);

            tx.commit();
        }

        List<String> out = reportService.apartmentsInBuilding(buildingId);

        assertEquals("Apartments count=3", out.get(0));

        assertTrue(out.get(1).contains("floor=1"));
        assertTrue(out.get(1).contains("number=10"));

        assertTrue(out.get(2).contains("floor=1"));
        assertTrue(out.get(2).contains("number=2"));

        assertTrue(out.get(3).contains("floor=2"));
        assertTrue(out.get(3).contains("number=1"));
    }

    // residentsInBuilding

    @Test
    void residentsInBuilding_returnsCountAndSortedByLastNameThenFirstName() {
        long buildingId;
        long apartmentId;

        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();

            Company c = new Company(); c.setName("C"); s.persist(c);
            Employee e = new Employee(); e.setFirstName("Ivan"); e.setLastName("Petrov"); e.setCompany(c); s.persist(e);

            Building b = new Building(); b.setCompany(c); b.setEmployee(e); b.setAddress("Addr"); s.persist(b);
            buildingId = b.getId();

            Apartment ap = new Apartment(); ap.setBuilding(b); ap.setFloor(1L); ap.setNumber("1"); ap.setArea(new BigDecimal("50")); s.persist(ap);
            apartmentId = ap.getId();

            tx.commit();
        }

        // add residents (outside previous tx is fine)
        TestDb.addResident(sf, apartmentId, "Ivan", "Zlatev", LocalDate.of(2000, 1, 1), true, ResidentRole.RESIDENT);
        TestDb.addResident(sf, apartmentId, "Ana", "Angelova", LocalDate.of(1990, 1, 1), false, ResidentRole.OWNER);
        TestDb.addResident(sf, apartmentId, "Boris", "Angelova", LocalDate.of(1985, 1, 1), true, ResidentRole.BOTH);

        List<String> out = reportService.residentsInBuilding(buildingId);

        assertEquals("Residents count=3", out.get(0));
        // sorted: Angelova Ana, Angelova Boris, Zlatev Ivan
        assertTrue(out.get(1).contains("Angelova") && out.get(1).contains("Ana"));
        assertTrue(out.get(2).contains("Angelova") && out.get(2).contains("Boris"));
        assertTrue(out.get(3).contains("Zlatev") && out.get(3).contains("Ivan"));

        assertTrue(out.get(1).contains("birthDate="));
        assertTrue(out.get(1).contains("elevator="));
        assertTrue(out.get(1).contains("role="));
    }

    // buildingsByEmployee

    @Test
    void buildingsByEmployee_ordersEmployeesAndBuildings_andShowsCounts() {
        long companyId;

        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();

            Company c = new Company(); c.setName("FirmA"); s.persist(c); companyId = c.getId();

            Employee eB = new Employee(); eB.setFirstName("B"); eB.setLastName("Ivanov"); eB.setCompany(c); s.persist(eB);
            Employee eA = new Employee(); eA.setFirstName("A"); eA.setLastName("Dimitrov"); eA.setCompany(c); s.persist(eA);

            Building b2 = new Building(); b2.setCompany(c); b2.setEmployee(eA); b2.setAddress("B Street"); s.persist(b2);
            Building b1 = new Building(); b1.setCompany(c); b1.setEmployee(eA); b1.setAddress("A Street"); s.persist(b1);

            tx.commit();
        }

        List<String> out = reportService.buildingsByEmployee(companyId);

        assertTrue(out.get(0).contains("Dimitrov"));
        assertTrue(out.get(0).contains("count=2"));

        assertTrue(out.get(1).contains("A Street"));
        assertTrue(out.get(2).contains("B Street"));

        // somewhere later should be Ivanov with count=0
        assertTrue(out.stream().anyMatch(line -> line.contains("Ivanov") && line.contains("count=0")));
    }

    // paidByBuilding / paidByCompany / paidByEmployee

    @Test
    void paidByBuilding_sumsOnlyForPeriod_andReturnsZeroWhenNone() {
        long companyId, employeeId, buildingId, apartmentId;

        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();

            Company c = new Company(); c.setName("C"); s.persist(c); companyId = c.getId();
            Employee e = new Employee(); e.setFirstName("E"); e.setLastName("E"); e.setCompany(c); s.persist(e); employeeId = e.getId();
            Building b = new Building(); b.setCompany(c); b.setEmployee(e); b.setAddress("Addr"); s.persist(b); buildingId = b.getId();
            Apartment ap = new Apartment(); ap.setBuilding(b); ap.setNumber("1"); ap.setFloor(1L); ap.setArea(new BigDecimal("10")); s.persist(ap); apartmentId = ap.getId();

            // payment in Feb
            Payment p1 = new Payment();
            p1.setCompany(c); p1.setEmployee(e); p1.setBuilding(b); p1.setApartment(ap);
            p1.setAmount(new BigDecimal("10.00")); p1.setPaymentDate(LocalDate.of(2029, 2, 5)); p1.setPeriodYear(2029); p1.setPeriodMonth(2);
            s.persist(p1);

            // payment in Mar
            Payment p2 = new Payment();
            p2.setCompany(c); p2.setEmployee(e); p2.setBuilding(b); p2.setApartment(ap);
            p2.setAmount(new BigDecimal("20.00")); p2.setPaymentDate(LocalDate.of(2029, 3, 5)); p2.setPeriodYear(2029); p2.setPeriodMonth(3);
            s.persist(p2);

            tx.commit();
        }

        assertEquals(new BigDecimal("10.00"), reportService.paidByBuilding(buildingId, 2029, 2).setScale(2));
        assertEquals(new BigDecimal("0.00"), reportService.paidByBuilding(buildingId, 2029, 1).setScale(2));
    }

    @Test
    void paidByCompany_and_paidByEmployee_usePaymentDaoAggregations() {
        long companyId, e1Id, e2Id, b1Id, ap1Id, b2Id, ap2Id;

        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();

            Company c = new Company(); c.setName("FirmA"); s.persist(c); companyId = c.getId();

            Employee e1 = new Employee(); e1.setFirstName("A"); e1.setLastName("A"); e1.setCompany(c); s.persist(e1); e1Id = e1.getId();
            Employee e2 = new Employee(); e2.setFirstName("B"); e2.setLastName("B"); e2.setCompany(c); s.persist(e2); e2Id = e2.getId();

            Building b1 = new Building(); b1.setCompany(c); b1.setEmployee(e1); b1.setAddress("B1"); s.persist(b1); b1Id = b1.getId();
            Apartment ap1 = new Apartment(); ap1.setBuilding(b1); ap1.setNumber("1"); ap1.setFloor(1L); ap1.setArea(new BigDecimal("10")); s.persist(ap1); ap1Id = ap1.getId();

            Building b2 = new Building(); b2.setCompany(c); b2.setEmployee(e2); b2.setAddress("B2"); s.persist(b2); b2Id = b2.getId();
            Apartment ap2 = new Apartment(); ap2.setBuilding(b2); ap2.setNumber("1"); ap2.setFloor(1L); ap2.setArea(new BigDecimal("10")); s.persist(ap2); ap2Id = ap2.getId();

            // Feb payments: e1=10, e2=30, company total=40
            Payment p1 = new Payment();
            p1.setCompany(c); p1.setEmployee(e1); p1.setBuilding(b1); p1.setApartment(ap1);
            p1.setAmount(new BigDecimal("10.00")); p1.setPaymentDate(LocalDate.of(2029, 2, 1)); p1.setPeriodYear(2029); p1.setPeriodMonth(2);
            s.persist(p1);

            Payment p2 = new Payment();
            p2.setCompany(c); p2.setEmployee(e2); p2.setBuilding(b2); p2.setApartment(ap2);
            p2.setAmount(new BigDecimal("30.00")); p2.setPaymentDate(LocalDate.of(2029, 2, 2)); p2.setPeriodYear(2029); p2.setPeriodMonth(2);
            s.persist(p2);

            tx.commit();
        }

        assertEquals(new BigDecimal("40.00"), reportService.paidByCompany(companyId, 2029, 2).setScale(2));
        assertEquals(new BigDecimal("10.00"), reportService.paidByEmployee(e1Id, 2029, 2).setScale(2));
        assertEquals(new BigDecimal("30.00"), reportService.paidByEmployee(e2Id, 2029, 2).setScale(2));
    }

    // companiesByRevenue

    @Test
    void companiesByRevenue_includesZeroPaid_andSortsByPaidDescThenNameAsc() {
        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();

            Company alpha = new Company(); alpha.setName("Alpha"); s.persist(alpha);
            Company beta  = new Company(); beta.setName("Beta");  s.persist(beta);
            Company gamma = new Company(); gamma.setName("Gamma"); s.persist(gamma);

            // Beta has 50, Gamma has 50, Alpha has 0 => Beta before Gamma by name asc, then Alpha
            Employee eb = new Employee(); eb.setFirstName("E"); eb.setLastName("B"); eb.setCompany(beta); s.persist(eb);
            Building bb = new Building(); bb.setCompany(beta); bb.setEmployee(eb); bb.setAddress("B"); s.persist(bb);
            Apartment ab = new Apartment(); ab.setBuilding(bb); ab.setNumber("1"); ab.setFloor(1L); ab.setArea(new BigDecimal("10")); s.persist(ab);

            Payment pb = new Payment();
            pb.setCompany(beta); pb.setEmployee(eb); pb.setBuilding(bb); pb.setApartment(ab);
            pb.setAmount(new BigDecimal("50.00")); pb.setPaymentDate(LocalDate.of(2029, 2, 1)); pb.setPeriodYear(2029); pb.setPeriodMonth(2);
            s.persist(pb);

            Employee eg = new Employee(); eg.setFirstName("E"); eg.setLastName("G"); eg.setCompany(gamma); s.persist(eg);
            Building bg = new Building(); bg.setCompany(gamma); bg.setEmployee(eg); bg.setAddress("G"); s.persist(bg);
            Apartment ag = new Apartment(); ag.setBuilding(bg); ag.setNumber("1"); ag.setFloor(1L); ag.setArea(new BigDecimal("10")); s.persist(ag);

            Payment pg = new Payment();
            pg.setCompany(gamma); pg.setEmployee(eg); pg.setBuilding(bg); pg.setApartment(ag);
            pg.setAmount(new BigDecimal("50.00")); pg.setPaymentDate(LocalDate.of(2029, 2, 2)); pg.setPeriodYear(2029); pg.setPeriodMonth(2);
            s.persist(pg);

            tx.commit();
        }

        var rows = reportService.companiesByRevenue(2029, 2);

        assertEquals(3, rows.size());
        assertEquals("Beta", rows.get(0).companyName());
        assertEquals(new BigDecimal("50.00"), rows.get(0).paid().setScale(2));

        assertEquals("Gamma", rows.get(1).companyName());
        assertEquals(new BigDecimal("50.00"), rows.get(1).paid().setScale(2));

        assertEquals("Alpha", rows.get(2).companyName());
        assertEquals(new BigDecimal("0.00"), rows.get(2).paid().setScale(2));
    }

    // dueByCompany / dueByBuilding / dueByEmployee

    @Test
    void dueByBuilding_and_dueByCompany_useTaxRules() {
        long companyId, employeeId, buildingId, apartmentId;

        // Seed graph + tax
        var seed = TestDb.seedMinimalGraph(sf);
        companyId = seed.companyId();
        employeeId = seed.employeeId();
        buildingId = seed.buildingId();
        apartmentId = seed.apartmentId();

        // Tax: base 2.00 per sqm, elevator extra 10
        // apartment area is 80.00 (from seed) => base=160
        TestDb.seedTax(sf, companyId, 2.0, 10.0, 0.0, LocalDate.of(2025, 1, 1));

        TestDb.addResident(sf, apartmentId, "A", "A", LocalDate.now().minusYears(8), true, ResidentRole.RESIDENT);
        TestDb.addResident(sf, apartmentId, "B", "B", LocalDate.now().minusYears(6), true, ResidentRole.RESIDENT);
        TestDb.addResident(sf, apartmentId, "C", "C", LocalDate.now().minusYears(30), false, ResidentRole.OWNER);

        // expected: base 80*2=160 + elevator 1*10=170
        assertEquals(new BigDecimal("170.00"), reportService.dueByBuilding(buildingId, 2029, 2).setScale(2));
        assertEquals(new BigDecimal("170.00"), reportService.dueByCompany(companyId, 2029, 2).setScale(2));

        // also dueByEmployee with single building should match
        assertEquals(new BigDecimal("170.00"), reportService.dueByEmployee(employeeId, 2029, 2).setScale(2));
    }

    @Test
    void dueByEmployee_sumsDueAcrossAllEmployeeBuildings_andReturnsZeroWhenNoBuildings() {
        long companyId, e1Id, e2Id, b1Id, b2Id;

        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();

            Company c = new Company(); c.setName("FirmA"); s.persist(c); companyId = c.getId();

            Employee e1 = new Employee(); e1.setFirstName("A"); e1.setLastName("A"); e1.setCompany(c); s.persist(e1); e1Id = e1.getId();
            Employee e2 = new Employee(); e2.setFirstName("B"); e2.setLastName("B"); e2.setCompany(c); s.persist(e2); e2Id = e2.getId();

            // building 1 for e1, apartment area=10
            Building b1 = new Building(); b1.setCompany(c); b1.setEmployee(e1); b1.setAddress("B1"); s.persist(b1); b1Id = b1.getId();
            Apartment ap1 = new Apartment(); ap1.setBuilding(b1); ap1.setNumber("1"); ap1.setFloor(1L); ap1.setArea(new BigDecimal("10.00")); s.persist(ap1);

            // building 2 for e1, apartment area=20
            Building b2 = new Building(); b2.setCompany(c); b2.setEmployee(e1); b2.setAddress("B2"); s.persist(b2); b2Id = b2.getId();
            Apartment ap2 = new Apartment(); ap2.setBuilding(b2); ap2.setNumber("1"); ap2.setFloor(1L); ap2.setArea(new BigDecimal("20.00")); s.persist(ap2);

            tx.commit();
        }

        // tax: base 1.00 per sqm, no extras => due(b1)=10, due(b2)=20 => due(employee)=30
        TestDb.seedTax(sf, companyId, 1.0, 0.0, 0.0, LocalDate.of(2025, 1, 1));

        assertEquals(new BigDecimal("30.00"), reportService.dueByEmployee(e1Id, 2029, 2).setScale(2));
        assertEquals(new BigDecimal("0.00"), reportService.dueByEmployee(e2Id, 2029, 2).setScale(2));
    }

    @Test
    void due_throwsWhenNoTaxForCompany() {
        var seed = TestDb.seedMinimalGraph(sf);
        assertThrows(ValidationException.class, () -> reportService.dueByCompany(seed.companyId(), 2029, 2));
        assertThrows(ValidationException.class, () -> reportService.dueByBuilding(seed.buildingId(), 2029, 2));
    }
}
