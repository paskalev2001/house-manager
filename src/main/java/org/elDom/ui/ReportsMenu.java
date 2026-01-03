package org.elDom.ui;

import org.elDom.service.ReportService;

import java.math.BigDecimal;
import java.util.List;

public class ReportsMenu {

    private final ReportService reportService;

    public ReportsMenu(ReportService reportService) {
        this.reportService = reportService;
    }

    public void show(InputReader in, MenuPrinter printer, UiRunner runner) {
        while (true) {
            printReportsMenu();
            int choice = in.readInt("Selection: ", 0, 6);

            switch (choice) {
                case 1 -> runner.runSafe(() -> reportBuildingsByEmployee(in));
                case 2 -> runner.runSafe(() -> reportApartmentsInBuilding(in));
                case 3 -> runner.runSafe(() -> reportResidentsInBuilding(in));
                case 4 -> runner.runSafe(() -> reportDue(in));
                case 5 -> runner.runSafe(() -> reportPaid(in));
                case 0 -> { return; }
            }
        }
    }

    private void printReportsMenu() {
        System.out.println("\n REPORTS");
        System.out.println("1) Buildings by employee (company)");
        System.out.println("2) Apartments in building");
        System.out.println("3) Residents in building");
        System.out.println("4) Due amounts (company/building/employee)");
        System.out.println("5) Paid amounts (company/building/employee)");
        System.out.println("0) Back");
    }

    private void reportBuildingsByEmployee(InputReader in) {
        long companyId = in.readLong("Company ID: ", 1);
        List<String> lines = reportService.buildingsByEmployee(companyId);
        lines.forEach(System.out::println);
    }

    private void reportApartmentsInBuilding(InputReader in) {
        long buildingId = in.readLong("Building ID: ", 1);
        reportService.apartmentsInBuilding(buildingId).forEach(System.out::println);
    }

    private void reportResidentsInBuilding(InputReader in) {
        long buildingId = in.readLong("Building ID: ", 1);
        reportService.residentsInBuilding(buildingId).forEach(System.out::println);
    }

    private void reportDue(InputReader in) {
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

    private void reportPaid(InputReader in) {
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
}
