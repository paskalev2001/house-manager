package org.elDom.ui;

import org.elDom.entity.Building;
import org.elDom.service.BuildingService;

import java.util.List;

public class BuildingMenu {

    private final BuildingService buildingService;

    public BuildingMenu(BuildingService buildingService) {
        this.buildingService = buildingService;
    }

    public void show(InputReader in, MenuPrinter printer, UiRunner runner) {
        while (true) {
            printer.printBuildings();
            int choice = in.readInt("Selection: ", 0, 4);

            switch (choice) {
                case 1 -> runner.runSafe(() -> createBuilding(in));
                case 2 -> runner.runSafe(() -> listBuildings(in));
                case 3 -> runner.runSafe(() -> editBuilding(in));
                case 4 -> runner.runSafe(() -> deleteBuilding(in));
                case 0 -> { return; }
            }
        }
    }

    private void createBuilding(InputReader in) {
        long companyId = in.readLong("Company ID: ", 1);

        String address = in.readNonEmpty("Address: ");
        long floors = in.readLong("Floors (>=1): ", 1);

        Building b = new Building();
        b.setAddress(address);
        b.setFloors(floors);

        Building saved = buildingService.createBuilding(companyId, b);
        System.out.println("Building created. ID=" + saved.getId() +
                " (assigned employee ID=" + saved.getEmployee().getId() + ")");
    }

    private void listBuildings(InputReader in) {
        long companyId = in.readLong("Company ID: ", 1);

        List<Building> list = buildingService.listByCompany(companyId);
        if (list.isEmpty()) {
            System.out.println("(no buildings)");
            return;
        }

        for (Building b : list) {
            System.out.printf("ID=%d | %s | employeeId=%d%n",
                    b.getId(),
                    b.getAddress(),
                    b.getEmployee() != null ? b.getEmployee().getId() : -1
            );
        }
    }

    private void deleteBuilding(InputReader in) {
        long buildingId = in.readLong("Building ID to delete: ", 1);
        buildingService.deleteBuilding(buildingId);
        System.out.println("Deleted.");
    }

    private void editBuilding(InputReader in) {
        long buildingId = in.readLong("Building ID to edit: ", 1);

        String address = in.readNonEmpty("New address: ");
        long floors = in.readLong("New floors (>=1): ", 1);

        long apartmentsCount = in.readLong("New apartmentsCount (>=0): ", 0);

        double totalArea = Double.parseDouble(in.readNonEmpty("New totalArea (>0): "));
        double commonArea = Double.parseDouble(in.readNonEmpty("New commonArea (>=0): "));

        Building patch = new Building();
        patch.setAddress(address);
        patch.setFloors(floors);
        patch.setApartmentsCount(apartmentsCount);
        patch.setTotalArea(totalArea);
        patch.setCommonArea(commonArea);

        buildingService.updateBuilding(buildingId, patch);

        System.out.println("Building updated.");
    }

}
