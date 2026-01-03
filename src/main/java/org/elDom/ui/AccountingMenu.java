package org.elDom.ui;

import org.elDom.service.EmployeeService;
import org.elDom.service.ReportService;
import org.elDom.service.ResidentService;

import java.math.BigDecimal;
import java.util.List;

public class AccountingMenu {

    private final ReportService reportService;
    private final EmployeeService employeeService;
    private final ResidentService residentService;

    public AccountingMenu(ReportService reportService, EmployeeService employeeService, ResidentService residentService) {
        this.reportService = reportService;
        this.employeeService = employeeService;
        this.residentService = residentService;
    }

    public void show(InputReader in, MenuPrinter printer, UiRunner runner) {
        while (true) {
            printer.printAccounting();
            int choice = in.readInt("Selection: ", 0, 10);

            switch (choice) {
                case 1 -> runner.runSafe(() -> companiesByRevenue(in));
                case 2 -> runner.runSafe(() -> dueAmounts(in));
                case 3 -> runner.runSafe(() -> paidAmounts(in));
                case 4 -> runner.runSafe(() -> buildingsByEmployee(in));
                case 5 -> runner.runSafe(() -> apartmentsInBuilding(in));
                case 6 -> runner.runSafe(() -> residentsInBuilding(in));
                case 7 -> runner.runSafe(() -> employeesByName(in));
                case 8 -> runner.runSafe(() -> employeesByBuildingsCount(in));
                case 9 -> runner.runSafe(() -> residentsByName(in));
                case 10 -> runner.runSafe(() -> residentsByAge(in));
                case 0 -> { return; }
            }
        }
    }

    private void residentsByName(InputReader in) {
        long buildingId = in.readLong("Building ID: ", 1);
        residentService.listByBuildingOrderByName(buildingId)
                .forEach(r -> System.out.printf("ID=%d | %s %s | birth=%s%n",
                        r.getId(), r.getFirstName(), r.getLastName(), r.getBirthDate()));
    }

    private void residentsByAge(InputReader in) {
        long buildingId = in.readLong("Building ID: ", 1);
        residentService.listByBuildingOrderByAge(buildingId)
                .forEach(r -> System.out.printf("ID=%d | %s %s | birth=%s%n",
                        r.getId(), r.getFirstName(), r.getLastName(), r.getBirthDate()));
    }

    private void employeesByName(InputReader in) {
        long companyId = in.readLong("Company ID: ", 1);
        employeeService.listByCompany(companyId)
                .forEach(e -> System.out.printf("ID=%d | %s %s%n", e.getId(), e.getFirstName(), e.getLastName()));
    }

    private void employeesByBuildingsCount(InputReader in) {
        long companyId = in.readLong("Company ID: ", 1);
        employeeService.listByCompanyOrderByBuildingsCountDescER(companyId)
                .forEach(r -> System.out.printf("ID=%d | %s %s | buildings=%d%n",
                        r.employeeId(), r.firstName(), r.lastName(), r.buildingsCount()));
    }

    private void companiesByRevenue(InputReader in) {
        int year = in.readInt("Year: ", 2000, 2100);
        int month = in.readInt("Month (1-12): ", 1, 12);

        List<ReportService.CompanyRevenueRow> rows = reportService.companiesByRevenue(year, month);
        if (rows.isEmpty()) {
            System.out.println("(no companies)");
            return;
        }

        System.out.println("Company revenue (paid) for " + year + "-" + month);
        for (var r : rows) {
            System.out.printf("ID=%d | %s | paid=%s%n", r.companyId(), r.companyName(), r.paid());
        }
    }

    private void dueAmounts(InputReader in) {
        int year = in.readInt("Year: ", 2000, 2100);
        int month = in.readInt("Month (1-12): ", 1, 12);

        int type = in.readInt("Type (1=company, 2=building, 3=employee): ", 1, 3);
        long id = in.readLong("ID: ", 1);

        BigDecimal sum = switch (type) {
            case 1 -> reportService.dueByCompany(id, year, month);
            case 2 -> reportService.dueByBuilding(id, year, month);
            case 3 -> reportService.dueByEmployee(id, year, month);
            default -> throw new IllegalStateException();
        };

        System.out.println("DUE = " + sum);
    }

    private void paidAmounts(InputReader in) {
        int year = in.readInt("Year: ", 2000, 2100);
        int month = in.readInt("Month (1-12): ", 1, 12);

        int type = in.readInt("Type (1=company, 2=building, 3=employee): ", 1, 3);
        long id = in.readLong("ID: ", 1);

        BigDecimal sum = switch (type) {
            case 1 -> reportService.paidByCompany(id, year, month);
            case 2 -> reportService.paidByBuilding(id, year, month);
            case 3 -> reportService.paidByEmployee(id, year, month);
            default -> throw new IllegalStateException();
        };

        System.out.println("PAID = " + sum);
    }

    private void buildingsByEmployee(InputReader in) {
        long companyId = in.readLong("Company ID: ", 1);
        reportService.buildingsByEmployee(companyId).forEach(System.out::println);
    }

    private void apartmentsInBuilding(InputReader in) {
        long buildingId = in.readLong("Building ID: ", 1);
        reportService.apartmentsInBuilding(buildingId).forEach(System.out::println);
    }

    private void residentsInBuilding(InputReader in) {
        long buildingId = in.readLong("Building ID: ", 1);
        reportService.residentsInBuilding(buildingId).forEach(System.out::println);
    }
}
