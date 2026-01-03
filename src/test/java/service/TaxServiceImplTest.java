package service;

import org.elDom.entity.*;
import org.elDom.service.TaxService;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class TaxServiceImplTest {

    private static SessionFactory sf;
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
        taxService = new TaxServiceImpl(sf);
    }

    // create

    @Test
    void create_success_persistsAndLinksToCompany() {
        long companyId = seedCompany("FirmA");

        Tax t = new Tax();
        t.setBaseRatePerSqM(1.50);
        t.setExtraPerPersonElevator(10.0);
        t.setExtraPerPet(2.0);
        t.setValidFrom(LocalDate.of(2025, 1, 1));

        Tax created = taxService.create(companyId, t);

        assertTrue(created.getId() > 0);

        try (Session s = sf.openSession()) {
            Tax fromDb = s.find(Tax.class, created.getId());
            assertNotNull(fromDb);
            assertEquals(companyId, fromDb.getCompany().getId());
            assertEquals(1.50, fromDb.getBaseRatePerSqM());
            assertEquals(10.0, fromDb.getExtraPerPersonElevator());
            assertEquals(2.0, fromDb.getExtraPerPet());
            assertEquals(LocalDate.of(2025, 1, 1), fromDb.getValidFrom());
        }
    }

    @Test
    void create_companyNotFound_throws() {
        Tax t = validTax(LocalDate.of(2025, 1, 1));
        assertThrows(ValidationException.class, () -> taxService.create(99999L, t));
    }

    @Test
    void create_taxNull_throws() {
        long companyId = seedCompany("FirmA");
        assertThrows(ValidationException.class, () -> taxService.create(companyId, null));
    }

    @Test
    void create_invalidFields_throw() {
        long companyId = seedCompany("FirmA");

        Tax t1 = validTax(LocalDate.of(2025, 1, 1));
        t1.setBaseRatePerSqM(-1.0);
        assertThrows(ValidationException.class, () -> taxService.create(companyId, t1));

        Tax t2 = validTax(LocalDate.of(2025, 1, 1));
        t2.setExtraPerPersonElevator(-0.01);
        assertThrows(ValidationException.class, () -> taxService.create(companyId, t2));

        Tax t3 = validTax(LocalDate.of(2025, 1, 1));
        t3.setExtraPerPet(-5.0);
        assertThrows(ValidationException.class, () -> taxService.create(companyId, t3));

        Tax t4 = validTax(null);
        assertThrows(ValidationException.class, () -> taxService.create(companyId, t4));
    }

    // update

    @Test
    void update_success_updatesAllowedFields() {
        long companyId = seedCompany("FirmA");

        Tax created = taxService.create(companyId, validTax(LocalDate.of(2025, 1, 1)));
        long taxId = created.getId();

        Tax patch = new Tax();
        patch.setBaseRatePerSqM(2.25);
        patch.setExtraPerPersonElevator(11.0);
        patch.setExtraPerPet(0.0);
        patch.setValidFrom(LocalDate.of(2026, 1, 1));

        Tax updated = taxService.update(taxId, patch);

        assertEquals(2.25, updated.getBaseRatePerSqM());
        assertEquals(11.0, updated.getExtraPerPersonElevator());
        assertEquals(0.0, updated.getExtraPerPet());
        assertEquals(LocalDate.of(2026, 1, 1), updated.getValidFrom());

        // ensure persisted
        try (Session s = sf.openSession()) {
            Tax fromDb = s.find(Tax.class, taxId);
            assertEquals(2.25, fromDb.getBaseRatePerSqM());
            assertEquals(11.0, fromDb.getExtraPerPersonElevator());
            assertEquals(0.0, fromDb.getExtraPerPet());
            assertEquals(LocalDate.of(2026, 1, 1), fromDb.getValidFrom());
            assertEquals(companyId, fromDb.getCompany().getId(), "company link should remain");
        }
    }

    @Test
    void update_patchNull_throws() {
        long companyId = seedCompany("FirmA");
        Tax created = taxService.create(companyId, validTax(LocalDate.of(2025, 1, 1)));

        assertThrows(ValidationException.class, () -> taxService.update(created.getId(), null));
    }

    @Test
    void update_invalidPatch_throws() {
        long companyId = seedCompany("FirmA");
        Tax created = taxService.create(companyId, validTax(LocalDate.of(2025, 1, 1)));

        Tax bad = validTax(LocalDate.of(2025, 1, 1));
        bad.setBaseRatePerSqM(-1.0);

        assertThrows(ValidationException.class, () -> taxService.update(created.getId(), bad));
    }

    @Test
    void update_taxNotFound_throws() {
        Tax patch = validTax(LocalDate.of(2025, 1, 1));
        assertThrows(ValidationException.class, () -> taxService.update(99999L, patch));
    }

    // getActiveTax / findById

    @Test
    void getActiveTax_returnsEmptyWhenNone() {
        long companyId = seedCompany("FirmA");
        assertTrue(taxService.getActiveTax(companyId).isEmpty());
    }

    @Test
    void getActiveTax_returnsLatestByValidFrom() {
        long companyId = seedCompany("FirmA");

        Tax oldT = validTax(LocalDate.of(2024, 1, 1));
        oldT.setBaseRatePerSqM(1.0);
        taxService.create(companyId, oldT);

        Tax newT = validTax(LocalDate.of(2025, 1, 1));
        newT.setBaseRatePerSqM(2.0);
        taxService.create(companyId, newT);

        Optional<Tax> active = taxService.getActiveTax(companyId);
        assertTrue(active.isPresent());
        assertEquals(2.0, active.get().getBaseRatePerSqM());
        assertEquals(LocalDate.of(2025, 1, 1), active.get().getValidFrom());
    }

    @Test
    void findById_returnsOptional() {
        long companyId = seedCompany("FirmA");
        Tax created = taxService.create(companyId, validTax(LocalDate.of(2025, 1, 1)));

        assertTrue(taxService.findById(created.getId()).isPresent());
        assertTrue(taxService.findById(99999L).isEmpty());
    }

    // extra branches + sums

    @Test
    void calculateApartmentTax_apartmentNotFound_throws() {
        assertThrows(ValidationException.class, () -> taxService.calculateApartmentTax(99999L, 2029, 2));
    }

    @Test
    void calculateBuildingTax_buildingNotFound_throws() {
        assertThrows(ValidationException.class, () -> taxService.calculateBuildingTax(99999L, 2029, 2));
    }

    @Test
    void calculateCompanyTax_companyNotFound_throws() {
        assertThrows(ValidationException.class, () -> taxService.calculateCompanyTax(99999L, 2029, 2));
    }

    @Test
    void calculateBuildingTax_sumsApartments() {
        // company + tax: base 2.00, extras 0
        long companyId = seedCompany("FirmA");
        taxService.create(companyId, taxBaseOnly(2.0, LocalDate.of(2025, 1, 1)));

        // employee + building + 2 apartments: areas 10 and 20 => due = (10+20)*2 = 60
        long buildingId;
        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();

            Company c = s.find(Company.class, companyId);
            Employee e = new Employee();
            e.setFirstName("I");
            e.setLastName("P");
            e.setCompany(c);
            e.setActive(true);
            s.persist(e);

            Building b = new Building();
            b.setCompany(c);
            b.setEmployee(e);
            b.setAddress("Addr");
            s.persist(b);
            buildingId = b.getId();

            Apartment a1 = new Apartment();
            a1.setBuilding(b);
            a1.setNumber("1");
            a1.setFloor(1L);
            a1.setArea(new BigDecimal("10.00"));
            s.persist(a1);

            Apartment a2 = new Apartment();
            a2.setBuilding(b);
            a2.setNumber("2");
            a2.setFloor(1L);
            a2.setArea(new BigDecimal("20.00"));
            s.persist(a2);

            tx.commit();
        }

        BigDecimal due = taxService.calculateBuildingTax(buildingId, 2029, 2);
        assertEquals(new BigDecimal("60.00"), due.setScale(2));
    }

    @Test
    void calculateCompanyTax_sumsBuildings() {
        long companyId = seedCompany("FirmA");
        taxService.create(companyId, taxBaseOnly(1.0, LocalDate.of(2025, 1, 1)));

        // 2 buildings:
        // B1: apartment area 10 => 10
        // B2: apartment areas 5 and 15 => 20
        // company total => 30
        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();

            Company c = s.find(Company.class, companyId);

            Employee e = new Employee();
            e.setFirstName("I");
            e.setLastName("P");
            e.setCompany(c);
            e.setActive(true);
            s.persist(e);

            Building b1 = new Building();
            b1.setCompany(c);
            b1.setEmployee(e);
            b1.setAddress("B1");
            s.persist(b1);

            Apartment a1 = new Apartment();
            a1.setBuilding(b1);
            a1.setNumber("1");
            a1.setFloor(1L);
            a1.setArea(new BigDecimal("10.00"));
            s.persist(a1);

            Building b2 = new Building();
            b2.setCompany(c);
            b2.setEmployee(e);
            b2.setAddress("B2");
            s.persist(b2);

            Apartment a2 = new Apartment();
            a2.setBuilding(b2);
            a2.setNumber("1");
            a2.setFloor(1L);
            a2.setArea(new BigDecimal("5.00"));
            s.persist(a2);

            Apartment a3 = new Apartment();
            a3.setBuilding(b2);
            a3.setNumber("2");
            a3.setFloor(1L);
            a3.setArea(new BigDecimal("15.00"));
            s.persist(a3);

            tx.commit();
        }

        BigDecimal due = taxService.calculateCompanyTax(companyId, 2029, 2);
        assertEquals(new BigDecimal("30.00"), due.setScale(2));
    }

    @Test
    void calculateApartmentTax_throwsWhenNoTaxForCompany() {
        long companyId = seedCompany("FirmX");
        long apartmentId = seedOneApartment(companyId);

        assertThrows(ValidationException.class, () -> taxService.calculateApartmentTax(apartmentId, 2029, 2));
    }

    // helpers

    private Tax validTax(LocalDate validFrom) {
        Tax t = new Tax();
        t.setBaseRatePerSqM(1.0);
        t.setExtraPerPersonElevator(0.0);
        t.setExtraPerPet(0.0);
        t.setValidFrom(validFrom);
        return t;
    }

    private Tax taxBaseOnly(double base, LocalDate validFrom) {
        Tax t = new Tax();
        t.setBaseRatePerSqM(base);
        t.setExtraPerPersonElevator(0.0);
        t.setExtraPerPet(0.0);
        t.setValidFrom(validFrom);
        return t;
    }

    private long seedCompany(String name) {
        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();
            Company c = new Company();
            c.setName(name);
            s.persist(c);
            tx.commit();
            return c.getId();
        }
    }

    private long seedOneApartment(long companyId) {
        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();

            Company c = s.find(Company.class, companyId);

            Employee e = new Employee();
            e.setFirstName("E");
            e.setLastName("E");
            e.setCompany(c);
            e.setActive(true);
            s.persist(e);

            Building b = new Building();
            b.setCompany(c);
            b.setEmployee(e);
            b.setAddress("NoTax Street");
            s.persist(b);

            Apartment ap = new Apartment();
            ap.setBuilding(b);
            ap.setNumber("1");
            ap.setFloor(1L);
            ap.setArea(new BigDecimal("10.00"));
            s.persist(ap);

            tx.commit();
            return ap.getId();
        }
    }
}
