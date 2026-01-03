package service;

import org.elDom.dao.BuildingDao;
import org.elDom.dao.BuildingDaoHibernate;
import org.elDom.entity.*;
import org.elDom.service.ApartmentService;
import org.elDom.service.impl.ApartmentServiceImpl;
import org.elDom.validation.ValidationException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.*;
import testutil.TestDb;
import testutil.TestSessionFactoryUtil;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ApartmentServiceImplTest {

    private static SessionFactory sf;

    private ApartmentService apartmentService;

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
        apartmentService = new ApartmentServiceImpl(sf, buildingDao);
    }

    // CREATE

    @Test
    void create_success_trimsNumber_persistsAndLinksToBuilding() {
        Seed seed = seedBaseGraph();

        Apartment a = new Apartment();
        a.setNumber(" 12 ");
        a.setFloor(3L);
        a.setArea(new BigDecimal("80.00"));

        Apartment created = apartmentService.create(seed.buildingId, a);

        assertTrue(created.getId() > 0);
        assertEquals("12", created.getNumber());
        assertEquals(3L, created.getFloor());
        assertEquals(new BigDecimal("80.00"), created.getArea());

        try (Session s = sf.openSession()) {
            Apartment fromDb = s.find(Apartment.class, created.getId());
            assertNotNull(fromDb);
            assertEquals("12", fromDb.getNumber());
            assertEquals(seed.buildingId, fromDb.getBuilding().getId());
        }
    }

    @Test
    void create_nullApartment_throws() {
        Seed seed = seedBaseGraph();
        assertThrows(ValidationException.class, () -> apartmentService.create(seed.buildingId, null));
    }

    @Test
    void create_missingNumber_throws() {
        Seed seed = seedBaseGraph();

        Apartment a = new Apartment();
        a.setNumber("   ");
        a.setFloor(1L);
        a.setArea(new BigDecimal("10.00"));

        assertThrows(ValidationException.class, () -> apartmentService.create(seed.buildingId, a));
    }

    @Test
    void create_invalidFloor_throws() {
        Seed seed = seedBaseGraph();

        Apartment a = new Apartment();
        a.setNumber("1");
        a.setFloor(-1L);
        a.setArea(new BigDecimal("10.00"));

        assertThrows(ValidationException.class, () -> apartmentService.create(seed.buildingId, a));
    }

    @Test
    void create_floorNull_throws() {
        Seed seed = seedBaseGraph();

        Apartment a = new Apartment();
        a.setNumber("1");
        a.setFloor(null);
        a.setArea(new BigDecimal("10.00"));

        assertThrows(ValidationException.class, () -> apartmentService.create(seed.buildingId, a));
    }

    @Test
    void create_areaNullOrNonPositive_throws() {
        Seed seed = seedBaseGraph();

        Apartment a1 = new Apartment();
        a1.setNumber("1");
        a1.setFloor(1L);
        a1.setArea(null);
        assertThrows(ValidationException.class, () -> apartmentService.create(seed.buildingId, a1));

        Apartment a2 = new Apartment();
        a2.setNumber("2");
        a2.setFloor(1L);
        a2.setArea(new BigDecimal("0"));
        assertThrows(ValidationException.class, () -> apartmentService.create(seed.buildingId, a2));

        Apartment a3 = new Apartment();
        a3.setNumber("3");
        a3.setFloor(1L);
        a3.setArea(new BigDecimal("-1"));
        assertThrows(ValidationException.class, () -> apartmentService.create(seed.buildingId, a3));
    }

    @Test
    void create_buildingNotFound_throws() {
        Apartment a = new Apartment();
        a.setNumber("1");
        a.setFloor(1L);
        a.setArea(new BigDecimal("10.00"));

        assertThrows(ValidationException.class, () -> apartmentService.create(99999L, a));
    }

    @Test
    void create_duplicateNumberInSameBuilding_throwsConstraintViolation() {
        Seed seed = seedBaseGraph();

        Apartment a1 = new Apartment();
        a1.setNumber("12");
        a1.setFloor(1L);
        a1.setArea(new BigDecimal("10.00"));
        apartmentService.create(seed.buildingId, a1);

        Apartment a2 = new Apartment();
        a2.setNumber(" 12 "); // same after trim
        a2.setFloor(2L);
        a2.setArea(new BigDecimal("20.00"));

        assertThrows(ConstraintViolationException.class, () -> apartmentService.create(seed.buildingId, a2));
    }

    @Test
    void create_sameNumberDifferentBuilding_isAllowed() {
        Seed seed = seedBaseGraph();
        long otherBuildingId = seedSecondBuildingSameCompany(seed.companyId, seed.employeeId);

        Apartment a1 = new Apartment();
        a1.setNumber("12");
        a1.setFloor(1L);
        a1.setArea(new BigDecimal("10.00"));
        apartmentService.create(seed.buildingId, a1);

        Apartment a2 = new Apartment();
        a2.setNumber("12");
        a2.setFloor(1L);
        a2.setArea(new BigDecimal("10.00"));

        Apartment created = apartmentService.create(otherBuildingId, a2);
        assertTrue(created.getId() > 0);
    }

    // listByBuilding

    @Test
    void listByBuilding_ordersByFloorAscThenNumberAsc() {
        Seed seed = seedBaseGraph();

        apartmentService.create(seed.buildingId, ap("2", 1L, "10.00"));
        apartmentService.create(seed.buildingId, ap("10", 1L, "10.00"));
        apartmentService.create(seed.buildingId, ap("1", 2L, "10.00"));

        List<Apartment> list = apartmentService.listByBuilding(seed.buildingId);

        assertEquals(3, list.size());

        assertEquals(1L, list.get(0).getFloor());
        assertEquals("10", list.get(0).getNumber());

        assertEquals(1L, list.get(1).getFloor());
        assertEquals("2", list.get(1).getNumber());

        assertEquals(2L, list.get(2).getFloor());
        assertEquals("1", list.get(2).getNumber());
    }

    // UPDATE

    @Test
    void update_success_updatesOnlyProvidedFields_trimsNumber() {
        Seed seed = seedBaseGraph();

        Apartment created = apartmentService.create(seed.buildingId, ap("12", 3L, "80.00"));

        Apartment patch = new Apartment();
        patch.setNumber(" 13 ");
        patch.setArea(new BigDecimal("90.00"));

        patch.setFloor(null);

        Apartment updated = apartmentService.update(created.getId(), patch);

        assertEquals("13", updated.getNumber());
        assertEquals(new BigDecimal("90.00"), updated.getArea());
        assertEquals(3L, updated.getFloor());
        assertEquals(seed.buildingId, updated.getBuilding().getId());
    }

    @Test
    void update_nullPatch_throws() {
        Seed seed = seedBaseGraph();
        Apartment created = apartmentService.create(seed.buildingId, ap("12", 3L, "80.00"));

        assertThrows(ValidationException.class, () -> apartmentService.update(created.getId(), null));
    }

    @Test
    void update_numberProvidedButEmpty_throws() {
        Seed seed = seedBaseGraph();
        Apartment created = apartmentService.create(seed.buildingId, ap("12", 3L, "80.00"));

        Apartment patch = new Apartment();
        patch.setNumber("   ");

        assertThrows(ValidationException.class, () -> apartmentService.update(created.getId(), patch));
    }

    @Test
    void update_invalidFloor_throws() {
        Seed seed = seedBaseGraph();
        Apartment created = apartmentService.create(seed.buildingId, ap("12", 3L, "80.00"));

        Apartment patch = new Apartment();
        patch.setFloor(-1L);

        assertThrows(ValidationException.class, () -> apartmentService.update(created.getId(), patch));
    }

    @Test
    void update_invalidArea_throws() {
        Seed seed = seedBaseGraph();
        Apartment created = apartmentService.create(seed.buildingId, ap("12", 3L, "80.00"));

        Apartment patch = new Apartment();
        patch.setArea(new BigDecimal("0"));

        assertThrows(ValidationException.class, () -> apartmentService.update(created.getId(), patch));
    }

    @Test
    void update_apartmentNotFound_throws() {
        Apartment patch = new Apartment();
        patch.setNumber("1");
        assertThrows(ValidationException.class, () -> apartmentService.update(99999L, patch));
    }

    @Test
    void update_duplicateNumberInSameBuilding_throwsConstraintViolation() {
        Seed seed = seedBaseGraph();

        Apartment a1 = apartmentService.create(seed.buildingId, ap("12", 1L, "10.00"));
        Apartment a2 = apartmentService.create(seed.buildingId, ap("13", 1L, "10.00"));

        Apartment patch = new Apartment();
        patch.setNumber("12"); // duplicates a1 in same building

        assertThrows(ConstraintViolationException.class, () -> apartmentService.update(a2.getId(), patch));
    }

    // DELETE

    @Test
    void delete_success_removesApartment() {
        Seed seed = seedBaseGraph();
        Apartment created = apartmentService.create(seed.buildingId, ap("12", 1L, "10.00"));

        apartmentService.delete(created.getId());

        try (Session s = sf.openSession()) {
            Apartment fromDb = s.find(Apartment.class, created.getId());
            assertNull(fromDb);
        }
    }

    @Test
    void delete_notFound_throws() {
        assertThrows(ValidationException.class, () -> apartmentService.delete(99999L));
    }

    // HELPERS

    private Apartment ap(String number, long floor, String area) {
        Apartment a = new Apartment();
        a.setNumber(number);
        a.setFloor(floor);
        a.setArea(new BigDecimal(area));
        return a;
    }

    private Seed seedBaseGraph() {
        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();

            Company c = new Company();
            c.setName("FirmA");
            s.persist(c);

            Employee e = new Employee();
            e.setFirstName("Ivan");
            e.setLastName("Petrov");
            e.setCompany(c);
            e.setActive(true);
            s.persist(e);

            Building b = new Building();
            b.setAddress("Sofia, Test 1");
            b.setCompany(c);
            b.setEmployee(e);
            s.persist(b);

            tx.commit();
            return new Seed(c.getId(), e.getId(), b.getId());
        }
    }

    private long seedSecondBuildingSameCompany(long companyId, long employeeId) {
        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();
            Company c = s.find(Company.class, companyId);
            Employee e = s.find(Employee.class, employeeId);

            Building b = new Building();
            b.setCompany(c);
            b.setEmployee(e);
            b.setAddress("Other Building");
            s.persist(b);

            tx.commit();
            return b.getId();
        }
    }

    private record Seed(long companyId, long employeeId, long buildingId) {}
}
