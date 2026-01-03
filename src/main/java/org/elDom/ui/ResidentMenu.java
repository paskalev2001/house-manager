package org.elDom.ui;

import org.elDom.entity.Resident;
import org.elDom.entity.ResidentRole;
import org.elDom.service.ResidentService;

import java.time.LocalDate;
import java.util.List;

public class ResidentMenu {

    private final ResidentService residentService;

    public ResidentMenu(ResidentService residentService) {
        this.residentService = residentService;
    }

    public void show(InputReader in, MenuPrinter printer, UiRunner runner) {
        while (true) {
            printer.printResidents();
            int choice = in.readInt("Selection: ", 0, 5);

            switch (choice) {
                case 1 -> runner.runSafe(() -> createResident(in));
                case 2 -> runner.runSafe(() -> listByBuildingName(in));
                case 3 -> runner.runSafe(() -> listByBuildingAge(in));
                case 4 -> runner.runSafe(() -> editResident(in));
                case 5 -> runner.runSafe(() -> deleteResident(in));
                case 0 -> { return; }
            }
        }
    }

    private void createResident(InputReader in) {
        long apartmentId = in.readLong("Apartment ID: ", 1);

        String firstName = in.readNonEmpty("First name: ");
        String lastName = in.readNonEmpty("Last name: ");

        String birth = in.readNonEmpty("Birth date (YYYY-MM-DD): ");
        LocalDate birthDate = LocalDate.parse(birth);

        int usesElevator = in.readInt("Uses elevator? (1=yes, 0=no): ", 0, 1);

        ResidentRole role = readRole(in);

        Resident r = new Resident();
        r.setFirstName(firstName);
        r.setLastName(lastName);
        r.setBirthDate(birthDate);
        r.setUsesElevator(usesElevator == 1);
        r.setRole(role);

        Resident saved = residentService.create(apartmentId, r);
        System.out.println("Resident created. ID=" + saved.getId());
    }

    private ResidentRole readRole(InputReader in) {
        while (true) {
            String s = in.readNonEmpty("Role (OWNER/RESIDENT/BOTH): ").toUpperCase();
            try {
                return ResidentRole.valueOf(s);
            } catch (IllegalArgumentException ex) {
                System.out.println("Invalid role. Allowed: OWNER, RESIDENT, BOTH.");
            }
        }
    }

    private void listByBuildingName(InputReader in) {
        long buildingId = in.readLong("Building ID: ", 1);

        List<Resident> list = residentService.listByBuildingOrderByName(buildingId);
        if (list.isEmpty()) {
            System.out.println("(no residents)");
            return;
        }

        for (Resident r : list) {
            System.out.printf("ID=%d | %s %s | birthDate=%s | elevator=%s | role=%s%n",
                    r.getId(), r.getFirstName(), r.getLastName(),
                    r.getBirthDate(), r.isUsesElevator(), r.getRole());
        }
    }

    private void listByBuildingAge(InputReader in) {
        long buildingId = in.readLong("Building ID: ", 1);

        List<Resident> list = residentService.listByBuildingOrderByAge(buildingId);
        if (list.isEmpty()) {
            System.out.println("(no residents)");
            return;
        }

        for (Resident r : list) {
            System.out.printf("ID=%d | %s %s | birthDate=%s | elevator=%s | role=%s%n",
                    r.getId(), r.getFirstName(), r.getLastName(),
                    r.getBirthDate(), r.isUsesElevator(), r.getRole());
        }
    }

    private void deleteResident(InputReader in) {
        long residentId = in.readLong("Resident ID to delete: ", 1);
        residentService.delete(residentId);
        System.out.println("Deleted.");
    }

    private void editResident(InputReader in) {
        long residentId = in.readLong("Resident ID to edit: ", 1);

        String firstName = in.readNonEmpty("New first name: ");
        String lastName = in.readNonEmpty("New last name: ");

        String birth = in.readNonEmpty("New birth date (YYYY-MM-DD): ");
        LocalDate birthDate = LocalDate.parse(birth);

        int usesElevator = in.readInt("Uses elevator? (1=yes, 0=no): ", 0, 1);
        ResidentRole role = readRole(in);

        String egn = in.readLine("New EGN (optional): ");

        Resident patch = new Resident();
        patch.setFirstName(firstName);
        patch.setLastName(lastName);
        patch.setBirthDate(birthDate);
        patch.setUsesElevator(usesElevator == 1);
        patch.setRole(role);
        patch.setEgn(egn.isBlank() ? null : egn);

        residentService.update(residentId, patch);

        System.out.println("Resident updated.");
    }

}
