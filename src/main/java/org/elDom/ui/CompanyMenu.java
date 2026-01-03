package org.elDom.ui;

import org.elDom.entity.Company;
import org.elDom.service.CompanyService;

import java.util.List;

public class CompanyMenu {

    private final CompanyService companyService;

    public CompanyMenu(CompanyService companyService) {
        this.companyService = companyService;
    }

    public void show(InputReader in, MenuPrinter printer, UiRunner runner) {
        while (true) {
            printer.printCompanies();
            int choice = in.readInt("Selection: ", 0, 4);

            switch (choice) {
                case 1 -> runner.runSafe(() -> createCompany(in));
                case 2 -> runner.runSafe(() -> listCompanies());
                case 3 -> runner.runSafe(() -> editCompany(in));
                case 4 -> runner.runSafe(() -> deleteCompany(in));
                case 0 -> { return; }
            }
        }
    }

    private void createCompany(InputReader in) {
        String name = in.readNonEmpty("Name: ");
        String eik = in.readLine("EIK (optional): ");
        String address = in.readLine("Address (optional): ");

        Company c = new Company();
        c.setName(name);
        c.setEik(eik.isBlank() ? null : eik);
        c.setAddress(address.isBlank() ? null : address);

        Company saved = companyService.create(c);
        System.out.println("Created Company with ID=" + saved.getId());
    }

    private void listCompanies() {
        List<Company> companies = companyService.listAll();
        if (companies.isEmpty()) {
            System.out.println("(no companies)");
            return;
        }
        for (Company c : companies) {
            System.out.printf("ID=%d | %s%n", c.getId(), c.getName());
        }
    }

    private void deleteCompany(InputReader in) {
        long id = in.readLong("ID for deletion: ", 1);
        companyService.delete(id);
        System.out.println("OK");
    }

    private void editCompany(InputReader in) {
        long id = in.readLong("Company ID to edit: ", 1);

        String name = in.readNonEmpty("New name: ");
        String eik = in.readLine("New EIK (optional): ");
        String address = in.readLine("New address (optional): ");
        String phone = in.readLine("New phone (optional): ");
        String email = in.readLine("New email (optional): ");

        Company patch = new Company();
        patch.setName(name);
        patch.setEik(eik.isBlank() ? null : eik);
        patch.setAddress(address.isBlank() ? null : address);
        patch.setPhone(phone.isBlank() ? null : phone);
        patch.setEmail(email.isBlank() ? null : email);

        companyService.update(id, patch);
        System.out.println("Updated.");
    }

}
