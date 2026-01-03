package org.elDom.ui;
import java.util.Scanner;

public class ConsoleApp {

    private final InputReader in;
    private final MenuPrinter menuPrinter;
    private final UiRunner uiRunner;
    private final BuildingMenu buildingMenu;
    private final CompanyMenu companyMenu;
    private final PaymentMenu paymentMenu;
    private final EmployeeMenu employeeMenu;
    private final ApartmentsResidentsMenu apartmentsResidentsMenu;
    private final ReportsMenu reportsMenu;
    private final TaxMenu taxMenu;
    private final AccountingMenu accountingMenu;

    public ConsoleApp(CompanyMenu companyMenu,
                      PaymentMenu paymentMenu,
                      BuildingMenu buildingMenu,
                      EmployeeMenu employeeMenu,
                      ApartmentsResidentsMenu apartmentsResidentsMenu,
                      ReportsMenu reportsMenu,
                      TaxMenu taxMenu,
                      AccountingMenu accountingMenu)
    {
        this.in = new InputReader(new Scanner(System.in));
        this.menuPrinter = new MenuPrinter();
        this.uiRunner = new UiRunner();
        this.companyMenu = companyMenu;
        this.buildingMenu = buildingMenu;
        this.paymentMenu = paymentMenu;
        this.employeeMenu = employeeMenu;
        this.apartmentsResidentsMenu = apartmentsResidentsMenu;
        this.reportsMenu = reportsMenu;
        this.taxMenu = taxMenu;
        this.accountingMenu = accountingMenu;
    }

    public void run() {
        while (true) {
            menuPrinter.printMain();
            int choice = in.readInt("Selection: ", 0, 8);

            switch (choice) {
                case 1 -> companyMenu.show(in, menuPrinter, uiRunner);
                case 2 -> employeeMenu.show(in, menuPrinter, uiRunner);
                case 3 -> buildingMenu.show(in, menuPrinter, uiRunner);
                case 4 -> apartmentsResidentsMenu.show(in, menuPrinter, uiRunner);
                case 5 -> paymentMenu.show(in, menuPrinter, uiRunner);
                case 6 -> reportsMenu.show(in, menuPrinter, uiRunner);
                case 7 -> taxMenu.show(in, menuPrinter, uiRunner);
                case 8 -> accountingMenu.show(in, menuPrinter, uiRunner);
                case 0 -> {
                    System.out.println("Exiting...");
                    return;
                }
                default -> System.out.println("WIP");
            }
        }
    }
}
