package service;

import org.elDom.dao.BuildingDao;
import org.elDom.dao.BuildingDaoHibernate;
import org.elDom.dao.EmployeeDao;
import org.elDom.dao.EmployeeDaoHibernate;
import org.elDom.entity.Building;
import org.elDom.entity.Company;
import org.elDom.entity.Employee;
import org.elDom.service.EmployeeService;
import org.elDom.service.impl.EmployeeServiceImpl;
import org.elDom.validation.ValidationException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.junit.jupiter.api.*;
import testutil.TestDb;
import testutil.TestSessionFactoryUtil;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EmployeeServiceImplTest {

    private static SessionFactory sf;

    private EmployeeService employeeService;
    private EmployeeDao employeeDao;
    private BuildingDao buildingDao;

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

        employeeDao = new EmployeeDaoHibernate(sf);
        buildingDao = new BuildingDaoHibernate(sf);
        employeeService = new EmployeeServiceImpl(sf, employeeDao, buildingDao);
    }

    // create

    @Test
    void create_success_trimsNames_setsDefaultActiveTrue_andPersists() {
        long companyId = seedCompany("FirmA");

        Employee e = new Employee();
        e.setFirstName("  Ivan  ");
        e.setLastName("  Petrov ");
        e.setActive(null);

        Employee created = employeeService.create(companyId, e);

        assertTrue(created.getId() > 0);
        assertEquals("Ivan", created.getFirstName());
        assertEquals("Petrov", created.getLastName());
        assertEquals(true, created.getActive());

        try (Session s = sf.openSession()) {
            Employee fromDb = s.find(Employee.class, created.getId());
            assertNotNull(fromDb);
            assertEquals("Ivan", fromDb.getFirstName());
            assertEquals("Petrov", fromDb.getLastName());
            assertTrue(fromDb.getActive());
            assertEquals(companyId, fromDb.getCompany().getId());
        }
    }

    @Test
    void create_nullEmployee_throws() {
        long companyId = seedCompany("FirmA");
        assertThrows(ValidationException.class, () -> employeeService.create(companyId, null));
    }

    @Test
    void create_missingFirstName_throws() {
        long companyId = seedCompany("FirmA");
        Employee e = new Employee();
        e.setFirstName("   ");
        e.setLastName("Petrov");
        assertThrows(ValidationException.class, () -> employeeService.create(companyId, e));
    }

    @Test
    void create_missingLastName_throws() {
        long companyId = seedCompany("FirmA");
        Employee e = new Employee();
        e.setFirstName("Ivan");
        e.setLastName("  ");
        assertThrows(ValidationException.class, () -> employeeService.create(companyId, e));
    }

    @Test
    void create_companyNotFound_throws() {
        Employee e = new Employee();
        e.setFirstName("Ivan");
        e.setLastName("Petrov");
        assertThrows(ValidationException.class, () -> employeeService.create(99999L, e));
    }

    // update

    @Test
    void update_success_trimsNames_normalizesOptionalFields_andCanUpdateActive() {
        long companyId = seedCompany("FirmA");
        long employeeId = seedEmployee(companyId, "Ivan", "Petrov", true);

        Employee patch = new Employee();
        patch.setFirstName("  Ivo ");
        patch.setLastName("  Petroff  ");
        patch.setEgn("   ");
        patch.setPhone(" 0888 ");
        patch.setEmail(" ");
        patch.setActive(false);

        Employee updated = employeeService.update(employeeId, patch);

        assertEquals("Ivo", updated.getFirstName());
        assertEquals("Petroff", updated.getLastName());
        assertNull(updated.getEgn());
        assertEquals("0888", updated.getPhone());
        assertNull(updated.getEmail());
        assertEquals(false, updated.getActive());

        try (Session s = sf.openSession()) {
            Employee fromDb = s.find(Employee.class, employeeId);
            assertEquals("Ivo", fromDb.getFirstName());
            assertEquals("Petroff", fromDb.getLastName());
            assertNull(fromDb.getEgn());
            assertEquals("0888", fromDb.getPhone());
            assertNull(fromDb.getEmail());
            assertFalse(fromDb.getActive());
        }
    }

    @Test
    void update_nullPatch_throws() {
        long companyId = seedCompany("FirmA");
        long employeeId = seedEmployee(companyId, "Ivan", "Petrov", true);
        assertThrows(ValidationException.class, () -> employeeService.update(employeeId, null));
    }

    @Test
    void update_missingFirstName_throws() {
        long companyId = seedCompany("FirmA");
        long employeeId = seedEmployee(companyId, "Ivan", "Petrov", true);

        Employee patch = new Employee();
        patch.setFirstName(" ");
        patch.setLastName("X");
        assertThrows(ValidationException.class, () -> employeeService.update(employeeId, patch));
    }

    @Test
    void update_missingLastName_throws() {
        long companyId = seedCompany("FirmA");
        long employeeId = seedEmployee(companyId, "Ivan", "Petrov", true);

        Employee patch = new Employee();
        patch.setFirstName("X");
        patch.setLastName(" ");
        assertThrows(ValidationException.class, () -> employeeService.update(employeeId, patch));
    }

    @Test
    void update_employeeNotFound_throws() {
        Employee patch = new Employee();
        patch.setFirstName("X");
        patch.setLastName("Y");
        assertThrows(ValidationException.class, () -> employeeService.update(99999L, patch));
    }

    // list methods

    @Test
    void listByCompany_ordersByLastNameThenFirstName() {
        long companyId = seedCompany("FirmA");
        seedEmployee(companyId, "Boris", "Zlatev", true);
        seedEmployee(companyId, "Ana", "Angelova", true);
        seedEmployee(companyId, "Boris", "Angelova", true);

        List<Employee> list = employeeService.listByCompany(companyId);

        // expected: Angelova Ana, Angelova Boris, Zlatev Boris
        assertEquals(3, list.size());
        assertEquals("Angelova", list.get(0).getLastName());
        assertEquals("Ana", list.get(0).getFirstName());

        assertEquals("Angelova", list.get(1).getLastName());
        assertEquals("Boris", list.get(1).getFirstName());

        assertEquals("Zlatev", list.get(2).getLastName());
    }

    @Test
    void listByCompanyOrderByBuildingsDesc_ordersByBuildingsCountDesc() {
        long companyId = seedCompany("FirmA");

        long e1 = seedEmployee(companyId, "A", "A", true);
        long e2 = seedEmployee(companyId, "B", "B", true);
        long e3 = seedEmployee(companyId, "C", "C", true);

        // e1 has 2 buildings, e2 has 1, e3 has 0
        long b1 = seedBuilding(companyId, e1, "Addr1");
        seedBuilding(companyId, e1, "Addr2");
        seedBuilding(companyId, e2, "Addr3");

        List<Employee> list = employeeService.listByCompanyOrderByBuildingsDesc(companyId);

        assertEquals(3, list.size());
        assertEquals(e1, list.get(0).getId());
        assertEquals(e2, list.get(1).getId());
        assertEquals(e3, list.get(2).getId());
    }

    @Test
    void listByCompanyOrderByBuildingsCountDescER_returnsRowsWithCounts() {
        long companyId = seedCompany("FirmA");

        long e1 = seedEmployee(companyId, "A", "A", true);
        long e2 = seedEmployee(companyId, "B", "B", true);

        seedBuilding(companyId, e1, "Addr1");
        seedBuilding(companyId, e1, "Addr2");
        seedBuilding(companyId, e2, "Addr3");

        var rows = employeeService.listByCompanyOrderByBuildingsCountDescER(companyId);

        assertEquals(2, rows.size());
        assertEquals(e1, rows.get(0).employeeId());
        assertEquals(2L, rows.get(0).buildingsCount());
        assertEquals(e2, rows.get(1).employeeId());
        assertEquals(1L, rows.get(1).buildingsCount());
    }

    // deactivateAndReassign

    @Test
    void deactivateAndReassign_employeeNotFound_throws() {
        assertThrows(ValidationException.class, () -> employeeService.deactivateAndReassign(99999L));
    }

    @Test
    void deactivateAndReassign_whenAlreadyInactive_throws() {
        long companyId = seedCompany("FirmA");
        long e1 = seedEmployee(companyId, "Ivan", "Petrov", false); // inactive

        assertThrows(ValidationException.class, () -> employeeService.deactivateAndReassign(e1));
    }

    @Test
    void deactivateAndReassign_whenHasBuildingsButNoCandidates_throws_andDoesNotDeactivate() {
        long companyId = seedCompany("FirmA");
        long firedId = seedEmployee(companyId, "F", "F", true);

        // fired has a building
        seedBuilding(companyId, firedId, "OnlyBuilding");

        assertThrows(ValidationException.class, () -> employeeService.deactivateAndReassign(firedId));

        try (Session s = sf.openSession()) {
            Employee fired = s.find(Employee.class, firedId);
            assertNotNull(fired);
            assertTrue(fired.getActive(), "should remain active because redistribution failed");
        }
    }

    @Test
    void deactivateAndReassign_reassignsToLeastLoaded_balancesAndDeactivatesFired() {
        long companyId = seedCompany("FirmA");

        long fired = seedEmployee(companyId, "F", "F", true);
        long e2 = seedEmployee(companyId, "A", "A", true); // ensure e2 has lower id than e3
        long e3 = seedEmployee(companyId, "B", "B", true);

        // initial load: e2 has 1 building, e3 has 0
        seedBuilding(companyId, e2, "E2_Existing");

        // fired has 3 buildings to reassign
        long bf1 = seedBuilding(companyId, fired, "F1");
        long bf2 = seedBuilding(companyId, fired, "F2");
        long bf3 = seedBuilding(companyId, fired, "F3");

        employeeService.deactivateAndReassign(fired);

        // verify fired inactive
        try (Session s = sf.openSession()) {
            Employee firedDb = s.find(Employee.class, fired);
            assertFalse(firedDb.getActive());
        }

        // verify no buildings remain on fired
        try (Session s = sf.openSession()) {
            Long cnt = s.createQuery(
                    "select count(b) from Building b where b.employee.id = :eId",
                    Long.class
            ).setParameter("eId", fired).uniqueResult();
            assertEquals(0L, cnt);
        }

        // verify balancing that e2 total should be 2 and e3 total should be 2
        // (e2: existing 1 + gets 1; e3: gets 2)
        try (Session s = sf.openSession()) {
            long e2Count = s.createQuery("select count(b) from Building b where b.employee.id = :eId", Long.class)
                    .setParameter("eId", e2).uniqueResult();
            long e3Count = s.createQuery("select count(b) from Building b where b.employee.id = :eId", Long.class)
                    .setParameter("eId", e3).uniqueResult();

            assertEquals(2L, e2Count);
            assertEquals(2L, e3Count);

            // all reassigned buildings now point to either e2 or e3
            List<Long> owners = s.createQuery(
                    "select b.employee.id from Building b where b.id in (:ids) order by b.id",
                    Long.class
            ).setParameterList("ids", List.of(bf1, bf2, bf3)).list();

            assertTrue(owners.stream().allMatch(id -> id.equals(e2) || id.equals(e3)));
        }
    }

    @Test
    void deactivateAndReassign_tieBreakByEmployeeId_whenLoadsEqual() {
        long companyId = seedCompany("FirmA");

        long fired = seedEmployee(companyId, "F", "F", true);
        long lowId = seedEmployee(companyId, "A", "A", true); // lower id
        long highId = seedEmployee(companyId, "B", "B", true);

        // both candidates have 0 load
        long firedBuildingId = seedBuilding(companyId, fired, "F1");

        employeeService.deactivateAndReassign(fired);

        // single building should go to lowest id candidate
        try (Session s = sf.openSession()) {
            Building b = s.find(Building.class, firedBuildingId);
            assertNotNull(b);
            assertEquals(lowId, b.getEmployee().getId());
        }
    }

    // helpers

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

    private long seedEmployee(long companyId, String first, String last, Boolean active) {
        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();
            Company c = s.find(Company.class, companyId);

            Employee e = new Employee();
            e.setCompany(c);
            e.setFirstName(first);
            e.setLastName(last);
            e.setActive(active);
            s.persist(e);

            tx.commit();
            return e.getId();
        }
    }

    private long seedBuilding(long companyId, long employeeId, String address) {
        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();
            Company c = s.find(Company.class, companyId);
            Employee e = s.find(Employee.class, employeeId);

            Building b = new Building();
            b.setCompany(c);
            b.setEmployee(e);
            b.setAddress(address);
            s.persist(b);

            tx.commit();
            return b.getId();
        }
    }
}
