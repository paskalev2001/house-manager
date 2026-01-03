package testutil;

import org.elDom.entity.*;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class TestDb {

    private TestDb() {}

    public static void clearAll(SessionFactory sf) {
        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();
            s.createMutationQuery("delete from Payment").executeUpdate();
            s.createMutationQuery("delete from Resident").executeUpdate();
            s.createMutationQuery("delete from Apartment").executeUpdate();
            s.createMutationQuery("delete from Building").executeUpdate();
            s.createMutationQuery("delete from Employee").executeUpdate();
            s.createMutationQuery("delete from Tax").executeUpdate();
            s.createMutationQuery("delete from Company").executeUpdate();
            tx.commit();
        }
    }

    public record Seed(long companyId, long employeeId, long buildingId, long apartmentId) {}

    public static Seed seedMinimalGraph(SessionFactory sf) {
        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();

            Company c = new Company();
            c.setName("FirmA");
            s.persist(c);

            Employee e = new Employee();
            e.setFirstName("Ivan");
            e.setLastName("Petrov");
            e.setCompany(c);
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

    public static void seedTax(SessionFactory sf, long companyId, double base, double perElevator, double perPet, LocalDate validFrom) {
        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();
            Company c = s.find(Company.class, companyId);

            Tax t = new Tax();
            t.setCompany(c);
            t.setBaseRatePerSqM(base);
            t.setExtraPerPersonElevator(perElevator);
            t.setExtraPerPet(perPet);
            t.setValidFrom(validFrom);
            s.persist(t);

            tx.commit();
        }
    }

    public static void addResident(SessionFactory sf, long apartmentId, String first, String last, LocalDate birth, boolean elevator, ResidentRole role) {
        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();
            Apartment ap = s.find(Apartment.class, apartmentId);

            Resident r = new Resident();
            r.setApartment(ap);
            r.setFirstName(first);
            r.setLastName(last);
            r.setBirthDate(birth);
            r.setUsesElevator(elevator);
            r.setRole(role);

            s.persist(r);
            tx.commit();
        }
    }
}
