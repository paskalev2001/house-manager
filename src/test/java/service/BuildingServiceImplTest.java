package service;

import org.elDom.dao.BuildingDao;
import org.elDom.dao.BuildingDaoHibernate;
import org.elDom.entity.Building;
import org.elDom.entity.Company;
import org.elDom.entity.Employee;
import org.elDom.service.BuildingService;
import org.elDom.service.impl.BuildingServiceImpl;
import org.elDom.validation.ValidationException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.junit.jupiter.api.*;
import testutil.TestDb;
import testutil.TestSessionFactoryUtil;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BuildingServiceImplTest {

    private static SessionFactory sf;

    private BuildingService buildingService;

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
        buildingService = new BuildingServiceImpl(sf, buildingDao);
    }

    // createBuilding

    @Test
    void createBuilding_success_trimsAddress_setsCompany_andAssignsEmployeeWithMinBuildings_tieBreakById() {
        long companyId;
        long e1Id, e2Id;

        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();

            Company c = new Company();
            c.setName("FirmA");
            s.persist(c);
            companyId = c.getId();

            // Two active employees
            Employee e1 = new Employee();
            e1.setFirstName("A");
            e1.setLastName("A");
            e1.setCompany(c);
            e1.setActive(true);
            s.persist(e1);
            e1Id = e1.getId();

            Employee e2 = new Employee();
            e2.setFirstName("B");
            e2.setLastName("B");
            e2.setCompany(c);
            e2.setActive(true);
            s.persist(e2);
            e2Id = e2.getId();

            tx.commit();
        }

        Building b = new Building();
        b.setAddress("  Sofia, Test 1  ");

        Building created = buildingService.createBuilding(companyId, b);

        assertTrue(created.getId() > 0);
        assertEquals("Sofia, Test 1", created.getAddress());

        try (Session s = sf.openSession()) {
            Building fromDb = s.find(Building.class, created.getId());
            assertNotNull(fromDb);
            assertEquals(companyId, fromDb.getCompany().getId());
            assertEquals(e1Id, fromDb.getEmployee().getId(), "tie-break by min id should pick e1");
        }
    }

    @Test
    void createBuilding_assignsEmployeeWithMinBuildings_notTieCase() {
        long companyId;
        long e1Id, e2Id;

        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();

            Company c = new Company();
            c.setName("FirmA");
            s.persist(c);
            companyId = c.getId();

            Employee e1 = new Employee();
            e1.setFirstName("A");
            e1.setLastName("A");
            e1.setCompany(c);
            e1.setActive(true);
            s.persist(e1);
            e1Id = e1.getId();

            Employee e2 = new Employee();
            e2.setFirstName("B");
            e2.setLastName("B");
            e2.setCompany(c);
            e2.setActive(true);
            s.persist(e2);
            e2Id = e2.getId();

            // Give e1 one building => min-load should pick e2
            Building existing = new Building();
            existing.setCompany(c);
            existing.setEmployee(e1);
            existing.setAddress("Existing");
            s.persist(existing);

            tx.commit();
        }

        Building b = new Building();
        b.setAddress("New Address");

        Building created = buildingService.createBuilding(companyId, b);

        try (Session s = sf.openSession()) {
            Building fromDb = s.find(Building.class, created.getId());
            assertEquals(e2Id, fromDb.getEmployee().getId(), "employee with fewer buildings should be chosen");
        }
    }

    @Test
    void createBuilding_nullBuilding_throws() {
        long companyId = seedCompanyWithOneEmployee();
        assertThrows(ValidationException.class, () -> buildingService.createBuilding(companyId, null));
    }

    @Test
    void createBuilding_emptyAddress_throws() {
        long companyId = seedCompanyWithOneEmployee();
        Building b = new Building();
        b.setAddress("   ");
        assertThrows(ValidationException.class, () -> buildingService.createBuilding(companyId, b));
    }

    @Test
    void createBuilding_noActiveEmployees_throws() {
        long companyId;

        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();
            Company c = new Company(); c.setName("FirmA"); s.persist(c);
            companyId = c.getId();
            tx.commit();
        }

        Building b = new Building();
        b.setAddress("Addr");

        assertThrows(ValidationException.class, () -> buildingService.createBuilding(companyId, b));
    }

    @Test
    void createBuilding_companyNotFound_throws() {
        Building b = new Building();
        b.setAddress("Addr");
        assertThrows(ValidationException.class, () -> buildingService.createBuilding(99999L, b));
    }


    // updateBuilding

    @Test
    void updateBuilding_success_updatesOnlyProvidedFields_andTrimsAddress() {
        long buildingId;
        long companyId = seedCompanyWithOneEmployee();

        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();

            Company c = s.find(Company.class, companyId);
            Employee e = s.createQuery("select e from Employee e where e.company.id = :cId", Employee.class)
                    .setParameter("cId", companyId)
                    .setMaxResults(1)
                    .uniqueResult();

            Building b = new Building();
            b.setCompany(c);
            b.setEmployee(e);
            b.setAddress("Old");
            b.setFloors(5L);
            b.setApartmentsCount(10L);
            b.setTotalArea(100.0);
            b.setCommonArea(20.0);
            s.persist(b);

            tx.commit();
            buildingId = b.getId();
        }

        Building patch = new Building();
        patch.setAddress("  New Addr  ");
        patch.setFloors(7L);
        // leave others null => must not change

        Building updated = buildingService.updateBuilding(buildingId, patch);

        assertEquals("New Addr", updated.getAddress());
        assertEquals(7L, updated.getFloors());

        try (Session s = sf.openSession()) {
            Building fromDb = s.find(Building.class, buildingId);
            assertEquals("New Addr", fromDb.getAddress());
            assertEquals(7L, fromDb.getFloors());

            // unchanged fields
            assertEquals(10L, fromDb.getApartmentsCount());
            assertEquals(100.0, fromDb.getTotalArea());
            assertEquals(20.0, fromDb.getCommonArea());
        }
    }

    @Test
    void updateBuilding_nullPatch_throws() {
        long companyId = seedCompanyWithOneEmployee();
        long buildingId = seedBuilding(companyId, "Addr");

        assertThrows(ValidationException.class, () -> buildingService.updateBuilding(buildingId, null));
    }

    @Test
    void updateBuilding_addressProvidedButEmpty_throws() {
        long companyId = seedCompanyWithOneEmployee();
        long buildingId = seedBuilding(companyId, "Addr");

        Building patch = new Building();
        patch.setAddress("   ");

        assertThrows(ValidationException.class, () -> buildingService.updateBuilding(buildingId, patch));
    }

    @Test
    void updateBuilding_invalidFloors_throws() {
        long companyId = seedCompanyWithOneEmployee();
        long buildingId = seedBuilding(companyId, "Addr");

        Building patch = new Building();
        patch.setFloors(0L);

        assertThrows(ValidationException.class, () -> buildingService.updateBuilding(buildingId, patch));
    }

    @Test
    void updateBuilding_invalidApartmentsCount_throws() {
        long companyId = seedCompanyWithOneEmployee();
        long buildingId = seedBuilding(companyId, "Addr");

        Building patch = new Building();
        patch.setApartmentsCount(-1L);

        assertThrows(ValidationException.class, () -> buildingService.updateBuilding(buildingId, patch));
    }

    @Test
    void updateBuilding_invalidTotalArea_throws() {
        long companyId = seedCompanyWithOneEmployee();
        long buildingId = seedBuilding(companyId, "Addr");

        Building patch = new Building();
        patch.setTotalArea(0.0);

        assertThrows(ValidationException.class, () -> buildingService.updateBuilding(buildingId, patch));
    }

    @Test
    void updateBuilding_invalidCommonArea_throws() {
        long companyId = seedCompanyWithOneEmployee();
        long buildingId = seedBuilding(companyId, "Addr");

        Building patch = new Building();
        patch.setCommonArea(-0.1);

        assertThrows(ValidationException.class, () -> buildingService.updateBuilding(buildingId, patch));
    }

    @Test
    void updateBuilding_buildingNotFound_throws() {
        Building patch = new Building();
        patch.setAddress("X");
        assertThrows(ValidationException.class, () -> buildingService.updateBuilding(99999L, patch));
    }

    // deleteBuilding

    @Test
    void deleteBuilding_success_removesBuilding() {
        long companyId = seedCompanyWithOneEmployee();
        long buildingId = seedBuilding(companyId, "Addr");

        buildingService.deleteBuilding(buildingId);

        try (Session s = sf.openSession()) {
            Building b = s.find(Building.class, buildingId);
            assertNull(b);
        }
    }

    @Test
    void deleteBuilding_notFound_throws() {
        assertThrows(ValidationException.class, () -> buildingService.deleteBuilding(99999L));
    }

    // listByCompany / listByEmployee

    @Test
    void listByCompany_returnsBuildingsOrderedByAddress() {
        long companyId = seedCompanyWithTwoEmployees();
        long e1 = getAnyEmployeeId(companyId);

        seedBuildingForEmployee(companyId, e1, "B Addr");
        seedBuildingForEmployee(companyId, e1, "A Addr");
        seedBuildingForEmployee(companyId, e1, "C Addr");

        List<Building> list = buildingService.listByCompany(companyId);

        assertEquals(3, list.size());
        assertEquals("A Addr", list.get(0).getAddress());
        assertEquals("B Addr", list.get(1).getAddress());
        assertEquals("C Addr", list.get(2).getAddress());
    }

    @Test
    void listByEmployee_returnsBuildingsFromDaoOrderedByAddress() {
        long companyId = seedCompanyWithTwoEmployees();
        long e1 = getAnyEmployeeId(companyId);

        seedBuildingForEmployee(companyId, e1, "B Addr");
        seedBuildingForEmployee(companyId, e1, "A Addr");

        List<Building> list = buildingService.listByEmployee(e1);

        assertEquals(2, list.size());
        assertEquals("A Addr", list.get(0).getAddress());
        assertEquals("B Addr", list.get(1).getAddress());
    }

    // helper seeds

    private long seedCompanyWithOneEmployee() {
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

            tx.commit();
            return c.getId();
        }
    }

    private long seedCompanyWithTwoEmployees() {
        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();

            Company c = new Company();
            c.setName("FirmA");
            s.persist(c);

            Employee e1 = new Employee();
            e1.setFirstName("A");
            e1.setLastName("A");
            e1.setCompany(c);
            e1.setActive(true);
            s.persist(e1);

            Employee e2 = new Employee();
            e2.setFirstName("B");
            e2.setLastName("B");
            e2.setCompany(c);
            e2.setActive(true);
            s.persist(e2);

            tx.commit();
            return c.getId();
        }
    }

    private long getAnyEmployeeId(long companyId) {
        try (Session s = sf.openSession()) {
            Employee e = s.createQuery(
                            "select e from Employee e where e.company.id = :cId order by e.id asc",
                            Employee.class
                    ).setParameter("cId", companyId)
                    .setMaxResults(1)
                    .uniqueResult();
            return e.getId();
        }
    }

    private long seedBuilding(long companyId, String address) {
        long eId = getAnyEmployeeId(companyId);
        return seedBuildingForEmployee(companyId, eId, address);
    }

    private long seedBuildingForEmployee(long companyId, long employeeId, String address) {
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
