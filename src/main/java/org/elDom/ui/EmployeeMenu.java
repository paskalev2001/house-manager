package org.elDom.ui;

import org.elDom.entity.Employee;
import org.elDom.service.EmployeeService;

import java.util.List;

public class EmployeeMenu {

    private final EmployeeService employeeService;

    public EmployeeMenu(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    public void show(InputReader in, MenuPrinter printer, UiRunner runner) {
        while (true) {
            printer.printEmployees();
            int choice = in.readInt("Selection: ", 0, 5);

            switch (choice) {
                case 1 -> runner.runSafe(() -> createEmployee(in));
                case 2 -> runner.runSafe(() -> listEmployeesByName(in));
                case 3 -> runner.runSafe(() -> listEmployeesByBuildingsDesc(in));
                case 4 -> runner.runSafe(() -> editEmployee(in));
                case 5 -> runner.runSafe(() -> deactivateEmployee(in));
                case 0 -> { return; }
            }
        }
    }

    private void createEmployee(InputReader in) {
        long companyId = in.readLong("Company ID: ", 1);

        String firstName = in.readNonEmpty("First name: ");
        String lastName = in.readNonEmpty("Last name: ");

        // optional fields
        String egn = in.readLine("EGN (optional): ");
        String phone = in.readLine("Phone (optional): ");
        String email = in.readLine("Email (optional): ");

        Employee e = new Employee();
        e.setFirstName(firstName);
        e.setLastName(lastName);
        e.setEgn(egn.isBlank() ? null : egn);
        e.setPhone(phone.isBlank() ? null : phone);
        e.setEmail(email.isBlank() ? null : email);
        e.setActive(true);

        Employee saved = employeeService.create(companyId, e);
        System.out.println("Employee created. ID=" + saved.getId());
    }

    private void listEmployeesByName(InputReader in) {
        long companyId = in.readLong("Company ID: ", 1);

        List<Employee> list = employeeService.listByCompany(companyId);
        if (list.isEmpty()) {
            System.out.println("(no employees)");
            return;
        }

        for (Employee e : list) {
            System.out.printf("ID=%d | %s %s | active=%s%n",
                    e.getId(), e.getFirstName(), e.getLastName(), e.getActive());
        }
    }

    private void listEmployeesByBuildingsDesc(InputReader in) {
        long companyId = in.readLong("Company ID: ", 1);

        List<Employee> list = employeeService.listByCompanyOrderByBuildingsDesc(companyId);

        if (list.isEmpty()) {
            System.out.println("(no employees)");
            return;
        }

        for (Employee e : list) {
            System.out.printf("ID=%d | %s %s | active=%s%n",
                    e.getId(), e.getFirstName(), e.getLastName(), e.getActive());
        }
    }

    private void deactivateEmployee(InputReader in) {
        long employeeId = in.readLong("Employee ID to deactivate: ", 1);

        employeeService.deactivateAndReassign(employeeId);
        System.out.println("Employee deactivated and buildings reassigned.");
    }

    private void editEmployee(InputReader in) {
        long employeeId = in.readLong("Employee ID to edit: ", 1);

        String firstName = in.readNonEmpty("New first name: ");
        String lastName = in.readNonEmpty("New last name: ");

        String egn = in.readLine("New EGN (optional): ");
        String phone = in.readLine("New phone (optional): ");
        String email = in.readLine("New email (optional): ");
        //int active = in.readInt("Active? (1=yes, 0=no): ", 0, 1);

        Employee patch = new Employee();
        patch.setFirstName(firstName);
        patch.setLastName(lastName);
        patch.setEgn(egn.isBlank() ? null : egn);
        patch.setPhone(phone.isBlank() ? null : phone);
        patch.setEmail(email.isBlank() ? null : email);
        // patch.setActive(active == 1);

        employeeService.update(employeeId, patch);

        System.out.println("Employee updated.");
    }

}
