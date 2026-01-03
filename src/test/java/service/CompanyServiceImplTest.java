package service;

import org.elDom.dao.CompanyDao;
import org.elDom.dao.CompanyDaoHibernate;
import org.elDom.entity.Company;
import org.elDom.service.CompanyService;
import org.elDom.service.impl.CompanyServiceImpl;
import org.elDom.validation.ValidationException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.junit.jupiter.api.*;
import testutil.TestDb;
import testutil.TestSessionFactoryUtil;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CompanyServiceImplTest {

    private static SessionFactory sf;

    private CompanyService companyService;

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
        CompanyDao companyDao = new CompanyDaoHibernate(sf);
        companyService = new CompanyServiceImpl(sf, companyDao);
    }

    // create

    @Test
    void create_success_trimsAndNormalizesOptionalFields_persists() {
        Company c = new Company();
        c.setName("  FirmA  ");
        c.setEik(" 123456789 "); // ok length 9
        c.setAddress("  Sofia  ");
        c.setPhone(" 0888 ");
        c.setEmail("  test@a.com  ");

        Company created = companyService.create(c);

        assertTrue(created.getId() > 0);
        assertEquals("FirmA", created.getName());
        assertEquals("123456789", created.getEik());
        assertEquals("Sofia", created.getAddress());
        assertEquals("0888", created.getPhone());
        assertEquals("test@a.com", created.getEmail());

        try (Session s = sf.openSession()) {
            Company fromDb = s.find(Company.class, created.getId());
            assertNotNull(fromDb);
            assertEquals("FirmA", fromDb.getName());
            assertEquals("123456789", fromDb.getEik());
            assertEquals("Sofia", fromDb.getAddress());
            assertEquals("0888", fromDb.getPhone());
            assertEquals("test@a.com", fromDb.getEmail());
        }
    }

    @Test
    void create_nullCompany_throws() {
        assertThrows(ValidationException.class, () -> companyService.create(null));
    }

    @Test
    void create_blankName_throws() {
        Company c = new Company();
        c.setName("   ");
        assertThrows(ValidationException.class, () -> companyService.create(c));
    }

    @Test
    void create_eikInvalidLength_throws() {
        Company c1 = new Company();
        c1.setName("FirmA");
        c1.setEik("12345678"); // 8 -> invalid
        assertThrows(ValidationException.class, () -> companyService.create(c1));

        Company c2 = new Company();
        c2.setName("FirmB");
        c2.setEik("12345678901234"); // 14 -> invalid
        assertThrows(ValidationException.class, () -> companyService.create(c2));
    }

    @Test
    void create_optionalFields_blank_areNormalizedToNull() {
        Company c = new Company();
        c.setName("FirmA");
        c.setEik("   ");     // -> null
        c.setAddress("   "); // -> null
        c.setPhone(" ");     // -> null
        c.setEmail("");      // -> null

        Company created = companyService.create(c);

        assertNull(created.getEik());
        assertNull(created.getAddress());
        assertNull(created.getPhone());
        assertNull(created.getEmail());
    }

    // update

    @Test
    void update_success_overwritesFields_andNormalizes() {
        long id = seedCompany("Old", "123456789", "OldAddr", "111", "old@a.com");

        Company patch = new Company();
        patch.setName("  NewName ");
        patch.setEik(" 987654321 ");
        patch.setAddress("   ");
        patch.setPhone("  222 ");
        patch.setEmail("   ");

        Company updated = companyService.update(id, patch);

        assertEquals("NewName", updated.getName());
        assertEquals("987654321", updated.getEik());
        assertNull(updated.getAddress());
        assertEquals("222", updated.getPhone());
        assertNull(updated.getEmail());

        try (Session s = sf.openSession()) {
            Company fromDb = s.find(Company.class, id);
            assertEquals("NewName", fromDb.getName());
            assertEquals("987654321", fromDb.getEik());
            assertNull(fromDb.getAddress());
            assertEquals("222", fromDb.getPhone());
            assertNull(fromDb.getEmail());
        }
    }

    @Test
    void update_companyNotFound_throws() {
        Company patch = new Company();
        patch.setName("X");
        assertThrows(ValidationException.class, () -> companyService.update(99999L, patch));
    }

    @Test
    void update_invalidPatch_throwsBeforeDbLookup() {
        // validateCompany(patch) is called first
        Company patch = new Company();
        patch.setName("  ");
        assertThrows(ValidationException.class, () -> companyService.update(99999L, patch));
    }

    // listAll

    @Test
    void listAll_returnsAllCompanies() {
        seedCompany("A", null, null, null, null);
        seedCompany("B", null, null, null, null);

        List<Company> list = companyService.listAll();

        assertEquals(2, list.size());
        assertTrue(list.stream().anyMatch(c -> c.getName().equals("A")));
        assertTrue(list.stream().anyMatch(c -> c.getName().equals("B")));
    }

    // delete

    @Test
    void delete_success_removesCompany() {
        long id = seedCompany("FirmA", "123456789", null, null, null);

        companyService.delete(id);

        try (Session s = sf.openSession()) {
            Company fromDb = s.find(Company.class, id);
            assertNull(fromDb);
        }
    }

    @Test
    void delete_notFound_throws() {
        assertThrows(ValidationException.class, () -> companyService.delete(99999L));
    }

    // helpers

    private long seedCompany(String name, String eik, String addr, String phone, String email) {
        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();

            Company c = new Company();
            c.setName(name);
            c.setEik(eik);
            c.setAddress(addr);
            c.setPhone(phone);
            c.setEmail(email);
            s.persist(c);

            tx.commit();
            return c.getId();
        }
    }
}
