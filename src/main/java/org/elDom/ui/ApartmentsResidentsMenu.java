package org.elDom.ui;

public class ApartmentsResidentsMenu {

    private final ApartmentMenu apartmentMenu;
    private final ResidentMenu residentMenu;

    public ApartmentsResidentsMenu(ApartmentMenu apartmentMenu, ResidentMenu residentMenu) {
        this.apartmentMenu = apartmentMenu;
        this.residentMenu = residentMenu;
    }

    public void show(InputReader in, MenuPrinter printer, UiRunner runner) {
        while (true) {
            printer.printApartmentsResidents();
            int choice = in.readInt("Selection: ", 0, 2);

            switch (choice) {
                case 1 -> apartmentMenu.show(in, printer, runner);
                case 2 -> residentMenu.show(in, printer, runner);
                case 0 -> { return; }
            }
        }
    }
}
