package service;

import org.elDom.entity.*;
import org.elDom.service.ResidentService;
import org.elDom.service.impl.ResidentServiceImpl;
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

class ResidentServiceImplTest {

    private static SessionFactory sf;
    private ResidentService residentService;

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
        residentService = new ResidentServiceImpl(sf);
    }

    // create

    @Test
    void create_success_trimsNames_persistsAndLinksToApartment() {
        Seed seed = seedBaseGraph();

        Resident r = new Resident();
        r.setFirstName("  Ivan ");
        r.setLastName(" Petrov  ");
        r.setBirthDate(LocalDate.of(1990, 1, 1));
        r.setUsesElevator(true);
        r.setRole(ResidentRole.RESIDENT);

        Resident created = residentService.create(seed.apartmentId, r);

        assertTrue(created.getId() > 0);
        assertEquals("Ivan", created.getFirstName());
        assertEquals("Petrov", created.getLastName());
        assertEquals(seed.apartmentId, created.getApartment().getId());

        try (Session s = sf.openSession()) {
            Resident fromDb = s.find(Resident.class, created.getId());
            assertNotNull(fromDb);
            assertEquals("Ivan", fromDb.getFirstName());
            assertEquals("Petrov", fromDb.getLastName());
            assertEquals(LocalDate.of(1990, 1, 1), fromDb.getBirthDate());
            assertTrue(fromDb.isUsesElevator());
            assertEquals(ResidentRole.RESIDENT, fromDb.getRole());
            assertEquals(seed.apartmentId, fromDb.getApartment().getId());
        }
    }

    @Test
    void create_nullResident_throws() {
        Seed seed = seedBaseGraph();
        assertThrows(ValidationException.class, () -> residentService.create(seed.apartmentId, null));
    }

    @Test
    void create_missingFirstName_throws() {
        Seed seed = seedBaseGraph();
        Resident r = validResident();
        r.setFirstName("   ");
        assertThrows(ValidationException.class, () -> residentService.create(seed.apartmentId, r));
    }

    @Test
    void create_missingLastName_throws() {
        Seed seed = seedBaseGraph();
        Resident r = validResident();
        r.setLastName(" ");
        assertThrows(ValidationException.class, () -> residentService.create(seed.apartmentId, r));
    }

    @Test
    void create_birthDateNull_throws() {
        Seed seed = seedBaseGraph();
        Resident r = validResident();
        r.setBirthDate(null);
        assertThrows(ValidationException.class, () -> residentService.create(seed.apartmentId, r));
    }

    @Test
    void create_birthDateInFuture_throws() {
        Seed seed = seedBaseGraph();
        Resident r = validResident();
        r.setBirthDate(LocalDate.now().plusDays(1));
        assertThrows(ValidationException.class, () -> residentService.create(seed.apartmentId, r));
    }

    @Test
    void create_roleNull_throws() {
        Seed seed = seedBaseGraph();
        Resident r = validResident();
        r.setRole(null);
        assertThrows(ValidationException.class, () -> residentService.create(seed.apartmentId, r));
    }

    @Test
    void create_apartmentNotFound_throws() {
        Resident r = validResident();
        assertThrows(ValidationException.class, () -> residentService.create(99999L, r));
    }

    // listByBuildingOrderByName

    @Test
    void listByBuildingOrderByName_sortsByLastNameThenFirstName() {
        Seed seed = seedBaseGraph();

        // 3 residents in same building (same apartment is fine)
        Resident r1 = validResident("Boris", "Zlatev", LocalDate.of(1990, 1, 1));
        Resident r2 = validResident("Ana", "Angelova", LocalDate.of(1995, 1, 1));
        Resident r3 = validResident("Boris", "Angelova", LocalDate.of(1985, 1, 1));

        residentService.create(seed.apartmentId, r1);
        residentService.create(seed.apartmentId, r2);
        residentService.create(seed.apartmentId, r3);

        List<Resident> list = residentService.listByBuildingOrderByName(seed.buildingId);

        assertEquals(3, list.size());
        // Angelova Ana, Angelova Boris, Zlatev Boris
        assertEquals("Angelova", list.get(0).getLastName());
        assertEquals("Ana", list.get(0).getFirstName());
        assertEquals("Angelova", list.get(1).getLastName());
        assertEquals("Boris", list.get(1).getFirstName());
        assertEquals("Zlatev", list.get(2).getLastName());
    }

    // listByBuildingOrderByAge

    @Test
    void listByBuildingOrderByAge_sortsOldestFirst_birthDateAsc_thenName() {
        Seed seed = seedBaseGraph();

        // oldest = earliest birthDate
        residentService.create(seed.apartmentId, validResident("Ivan", "Petrov", LocalDate.of(1980, 1, 1)));
        residentService.create(seed.apartmentId, validResident("Ana", "Petrova", LocalDate.of(1990, 1, 1)));
        residentService.create(seed.apartmentId, validResident("Boris", "Angelov", LocalDate.of(1975, 1, 1)));

        List<Resident> list = residentService.listByBuildingOrderByAge(seed.buildingId);

        assertEquals(3, list.size());
        assertEquals(LocalDate.of(1975, 1, 1), list.get(0).getBirthDate());
        assertEquals(LocalDate.of(1980, 1, 1), list.get(1).getBirthDate());
        assertEquals(LocalDate.of(1990, 1, 1), list.get(2).getBirthDate());
    }

    // update

    @Test
    void update_success_updatesOnlyProvidedFields_trims_andNormalizesEgn_setsUsesElevatorAlways() {
        Seed seed = seedBaseGraph();

        Resident created = residentService.create(seed.apartmentId, validResident("Ivan", "Petrov", LocalDate.of(1990, 1, 1)));

        Resident patch = new Resident();
        patch.setFirstName("  Ivo ");
        patch.setLastName(" Petroff ");
        patch.setEgn("   "); // normalize -> null
        patch.setBirthDate(LocalDate.of(1991, 2, 2));
        patch.setUsesElevator(true); // always applied
        patch.setRole(ResidentRole.BOTH);

        Resident updated = residentService.update(created.getId(), patch);

        assertEquals("Ivo", updated.getFirstName());
        assertEquals("Petroff", updated.getLastName());
        assertNull(updated.getEgn());
        assertEquals(LocalDate.of(1991, 2, 2), updated.getBirthDate());
        assertTrue(updated.isUsesElevator());
        assertEquals(ResidentRole.BOTH, updated.getRole());

        // apartment is NOT changed by update
        assertEquals(seed.apartmentId, updated.getApartment().getId());
    }

    @Test
    void update_nullPatch_throws() {
        Seed seed = seedBaseGraph();
        Resident created = residentService.create(seed.apartmentId, validResident());
        assertThrows(ValidationException.class, () -> residentService.update(created.getId(), null));
    }

    @Test
    void update_firstNameProvidedButEmpty_throws() {
        Seed seed = seedBaseGraph();
        Resident created = residentService.create(seed.apartmentId, validResident());

        Resident patch = new Resident();
        patch.setFirstName("   "); // invalid
        patch.setUsesElevator(false);

        assertThrows(ValidationException.class, () -> residentService.update(created.getId(), patch));
    }

    @Test
    void update_lastNameProvidedButEmpty_throws() {
        Seed seed = seedBaseGraph();
        Resident created = residentService.create(seed.apartmentId, validResident());

        Resident patch = new Resident();
        patch.setLastName("   "); // invalid
        patch.setUsesElevator(false);

        assertThrows(ValidationException.class, () -> residentService.update(created.getId(), patch));
    }

    @Test
    void update_birthDateInFuture_throws() {
        Seed seed = seedBaseGraph();
        Resident created = residentService.create(seed.apartmentId, validResident());

        Resident patch = new Resident();
        patch.setBirthDate(LocalDate.now().plusDays(1));
        patch.setUsesElevator(false);

        assertThrows(ValidationException.class, () -> residentService.update(created.getId(), patch));
    }

    @Test
    void update_residentNotFound_throws() {
        Resident patch = new Resident();
        patch.setUsesElevator(false);
        assertThrows(ValidationException.class, () -> residentService.update(99999L, patch));
    }

    @Test
    void update_egnNotNull_isNormalizedTrimmed() {
        Seed seed = seedBaseGraph();
        Resident created = residentService.create(seed.apartmentId, validResident());

        Resident patch = new Resident();
        patch.setEgn(" 12345 ");
        patch.setUsesElevator(false);

        Resident updated = residentService.update(created.getId(), patch);
        assertEquals("12345", updated.getEgn());
        assertFalse(updated.isUsesElevator());
    }

    // delete

    @Test
    void delete_success_removesResident() {
        Seed seed = seedBaseGraph();
        Resident created = residentService.create(seed.apartmentId, validResident());

        residentService.delete(created.getId());

        try (Session s = sf.openSession()) {
            Resident fromDb = s.find(Resident.class, created.getId());
            assertNull(fromDb);
        }
    }

    @Test
    void delete_notFound_throws() {
        assertThrows(ValidationException.class, () -> residentService.delete(99999L));
    }

    // helpers

    private Resident validResident() {
        return validResident("A", "A", LocalDate.of(1990, 1, 1));
    }

    private Resident validResident(String first, String last, LocalDate birth) {
        Resident r = new Resident();
        r.setFirstName(first);
        r.setLastName(last);
        r.setBirthDate(birth);
        r.setUsesElevator(false);
        r.setRole(ResidentRole.RESIDENT);
        return r;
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

            Apartment ap = new Apartment();
            ap.setBuilding(b);
            ap.setNumber("12");
            ap.setFloor(3L);
            ap.setArea(new BigDecimal("80.00"));
            s.persist(ap);

            tx.commit();
            return new Seed(c.getId(), e.getId(), b.getId(), ap.getId());
        }
    }

    private record Seed(long companyId, long employeeId, long buildingId, long apartmentId) {}
}
