package org.elDom.ui;

import org.elDom.entity.Apartment;
import org.elDom.service.ApartmentService;

import java.math.BigDecimal;
import java.util.List;

public class ApartmentMenu {

    private final ApartmentService apartmentService;

    public ApartmentMenu(ApartmentService apartmentService) {
        this.apartmentService = apartmentService;
    }

    public void show(InputReader in, MenuPrinter printer, UiRunner runner) {
        while (true) {
            printer.printApartments();
            int choice = in.readInt("Selection: ", 0, 4);

            switch (choice) {
                case 1 -> runner.runSafe(() -> createApartment(in));
                case 2 -> runner.runSafe(() -> listByBuilding(in));
                case 3 -> runner.runSafe(() -> editApartment(in));
                case 4 -> runner.runSafe(() -> deleteApartment(in));
                case 0 -> { return; }
            }
        }
    }

    private void createApartment(InputReader in) {
        long buildingId = in.readLong("Building ID: ", 1);

        String number = in.readNonEmpty("Apartment number: ");
        long floor = in.readLong("Floor (>=0): ", 0);

        BigDecimal area = new BigDecimal(in.readNonEmpty("Area (sq.m): "));

        Apartment a = new Apartment();
        a.setNumber(number);
        a.setFloor(floor);
        a.setArea(area);

        Apartment saved = apartmentService.create(buildingId, a);
        System.out.println("Apartment created. ID=" + saved.getId());
    }

    private void listByBuilding(InputReader in) {
        long buildingId = in.readLong("Building ID: ", 1);

        List<Apartment> list = apartmentService.listByBuilding(buildingId);
        if (list.isEmpty()) {
            System.out.println("(no apartments)");
            return;
        }

        for (Apartment a : list) {
            System.out.printf("ID=%d | number=%s | floor=%d | area=%s%n",
                    a.getId(), a.getNumber(), a.getFloor(), a.getArea());
        }
    }

    private void deleteApartment(InputReader in) {
        long apartmentId = in.readLong("Apartment ID to delete: ", 1);
        apartmentService.delete(apartmentId);
        System.out.println("Deleted.");
    }

    private void editApartment(InputReader in) {
        long apartmentId = in.readLong("Apartment ID to edit: ", 1);

        String number = in.readNonEmpty("New apartment number: ");
        long floor = in.readLong("New floor (>=0): ", 0);
        BigDecimal area = new BigDecimal(in.readNonEmpty("New area (sq.m): "));

        Apartment patch = new Apartment();
        patch.setNumber(number);
        patch.setFloor(floor);
        patch.setArea(area);

        apartmentService.update(apartmentId, patch);

        System.out.println("Apartment updated.");
    }

}
