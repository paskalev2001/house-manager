package testutil;

import org.elDom.entity.*;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

import java.util.Properties;

public final class TestSessionFactoryUtil {
    private static SessionFactory sessionFactory;

    private TestSessionFactoryUtil() {}

    public static SessionFactory getSessionFactory() {
        if (sessionFactory == null) {
            Configuration cfg = new Configuration();

            Properties p = new Properties();
            p.put("hibernate.connection.driver_class", "org.h2.Driver");
            p.put("hibernate.connection.url", "jdbc:h2:mem:eldom_test;DB_CLOSE_DELAY=-1;MODE=MySQL");
            p.put("hibernate.connection.username", "sa");
            p.put("hibernate.connection.password", "");
            p.put("hibernate.dialect", "org.hibernate.dialect.H2Dialect");

            p.put("hibernate.hbm2ddl.auto", "create-drop");
            p.put("hibernate.show_sql", "false");
            p.put("hibernate.format_sql", "true");
            p.put("hibernate.current_session_context_class", "thread");

            cfg.setProperties(p);

            cfg.addAnnotatedClass(Company.class);
            cfg.addAnnotatedClass(Tax.class);
            cfg.addAnnotatedClass(Employee.class);
            cfg.addAnnotatedClass(Building.class);
            cfg.addAnnotatedClass(Apartment.class);
            cfg.addAnnotatedClass(Resident.class);
            cfg.addAnnotatedClass(Payment.class);

            sessionFactory = cfg.buildSessionFactory();
        }
        return sessionFactory;
    }

    public static void shutdown() {
        if (sessionFactory != null) {
            sessionFactory.close();
            sessionFactory = null;
        }
    }
}
