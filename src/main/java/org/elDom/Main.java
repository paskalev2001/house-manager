package org.elDom;

import org.elDom.configuration.SessionFactoryUtil;
import org.elDom.dao.*;
import org.elDom.export.CsvPaymentExporter;
import org.elDom.export.PaymentExporter;
import org.elDom.service.*;
import org.elDom.service.impl.*;
import org.elDom.ui.*;
import org.hibernate.SessionFactory;

public class Main {

    public static void main(String[] args) {
        SessionFactory sessionFactory = SessionFactoryUtil.getSessionFactory();

        //DAO layer
        CompanyDao companyDao = new CompanyDaoHibernate(sessionFactory);
        PaymentDao paymentDao = new PaymentDaoHibernate(sessionFactory);
        EmployeeDao employeeDao = new EmployeeDaoHibernate(sessionFactory);
        BuildingDao buildingDao = new BuildingDaoHibernate(sessionFactory);

        //Export
        PaymentExporter exporter = new CsvPaymentExporter("data/payments.csv");

        // Service layer
        TaxService taxService = new TaxServiceImpl(sessionFactory);
        CompanyService companyService = new CompanyServiceImpl(sessionFactory, companyDao);
        PaymentService paymentService = new PaymentServiceImpl(sessionFactory, paymentDao, exporter);
        BuildingService buildingService = new BuildingServiceImpl(sessionFactory, buildingDao);
        EmployeeService employeeService = new EmployeeServiceImpl(sessionFactory, employeeDao, buildingDao);
        ApartmentService apartmentService = new ApartmentServiceImpl(sessionFactory, buildingDao);
        ResidentService residentService = new ResidentServiceImpl(sessionFactory);
        ReportService reportService = new ReportServiceImpl(sessionFactory, buildingDao, paymentDao, taxService);

        // UI layer (console menus)
        CompanyMenu companyMenu = new CompanyMenu(companyService);
        PaymentMenu paymentMenu = new PaymentMenu(paymentService);
        BuildingMenu buildingMenu = new BuildingMenu(buildingService);
        EmployeeMenu employeeMenu = new EmployeeMenu(employeeService);
        ApartmentMenu apartmentMenu = new ApartmentMenu(apartmentService);
        ResidentMenu residentMenu = new ResidentMenu(residentService);
        ApartmentsResidentsMenu arMenu = new ApartmentsResidentsMenu(apartmentMenu, residentMenu);
        ReportsMenu reportsMenu = new ReportsMenu(reportService);
        AccountingMenu accountingMenu = new AccountingMenu(reportService, employeeService, residentService);
        TaxMenu taxMenu = new TaxMenu(taxService);

        ConsoleApp app = new ConsoleApp(companyMenu, paymentMenu, buildingMenu, employeeMenu, arMenu, reportsMenu, taxMenu, accountingMenu);

        try {
            app.run();
        } finally {
            SessionFactoryUtil.shutdown();
        }
    }
}
