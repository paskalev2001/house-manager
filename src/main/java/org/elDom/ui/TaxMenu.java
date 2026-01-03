package org.elDom.ui;

import org.elDom.entity.Tax;
import org.elDom.service.TaxService;

import java.time.LocalDate;
import java.util.Optional;

public class TaxMenu {

    private final TaxService taxService;

    public TaxMenu(TaxService taxService) {
        this.taxService = taxService;
    }

    public void show(InputReader in, MenuPrinter printer, UiRunner runner) {
        while (true) {
            printer.printTaxes();
            int choice = in.readInt("Selection: ", 0, 3);

            switch (choice) {
                case 1 -> runner.runSafe(() -> showActiveTax(in));
                case 2 -> runner.runSafe(() -> addTax(in));
                case 3 -> runner.runSafe(() -> editTax(in));
                case 0 -> { return; }
            }
        }
    }

    private void showActiveTax(InputReader in) {
        long companyId = in.readLong("Company ID: ", 1);

        Optional<Tax> t = taxService.getActiveTax(companyId);
        if (t.isEmpty()) {
            System.out.println("(no tax found)");
            return;
        }

        Tax tax = t.get();
        System.out.printf("Tax ID=%d | baseRatePerSqM=%.2f | extraPerPersonElevator=%.2f | extraPerPet=%.2f | validFrom=%s%n",
                tax.getId(),
                tax.getBaseRatePerSqM(),
                tax.getExtraPerPersonElevator(),
                tax.getExtraPerPet(),
                tax.getValidFrom()
        );
    }

    private void addTax(InputReader in) {
        long companyId = in.readLong("Company ID: ", 1);

        double base = Double.parseDouble(in.readNonEmpty("baseRatePerSqM: "));
        double extraElev = Double.parseDouble(in.readNonEmpty("extraPerPersonElevator: "));
        double extraPet = Double.parseDouble(in.readNonEmpty("extraPerPet: "));
        LocalDate validFrom = LocalDate.parse(in.readNonEmpty("NEW validFrom (YYYY-MM-DD): "));

        Tax tax = new Tax();
        tax.setBaseRatePerSqM(base);
        tax.setExtraPerPersonElevator(extraElev);
        tax.setExtraPerPet(extraPet);
        tax.setValidFrom(validFrom);

        Tax saved = taxService.create(companyId, tax);
        System.out.println("Tax added. ID=" + saved.getId());
    }

    private void editTax(InputReader in) {
        long taxId = in.readLong("Tax ID: ", 1);

        Optional<Tax> existing = taxService.findById(taxId);
        if (existing.isEmpty()) {
            System.out.println("No tax with that ID.");
            return;
        }

        System.out.println("Current:");
        Tax cur = existing.get();
        System.out.printf("Tax ID=%d | baseRatePerSqM=%.2f | extraPerPersonElevator=%.2f | extraPerPet=%.2f | validFrom=%s%n",
                cur.getId(),
                cur.getBaseRatePerSqM(),
                cur.getExtraPerPersonElevator(),
                cur.getExtraPerPet(),
                cur.getValidFrom()
        );

        double base = Double.parseDouble(in.readNonEmpty("NEW baseRatePerSqM: "));
        double extraElev = Double.parseDouble(in.readNonEmpty("NEW extraPerPersonElevator: "));
        double extraPet = Double.parseDouble(in.readNonEmpty("NEW extraPerPet: "));
        LocalDate validFrom = LocalDate.parse(in.readNonEmpty("validFrom (YYYY-MM-DD): "));

        Tax patch = new Tax();
        patch.setBaseRatePerSqM(base);
        patch.setExtraPerPersonElevator(extraElev);
        patch.setExtraPerPet(extraPet);
        patch.setValidFrom(validFrom);

        Tax updated = taxService.update(taxId, patch);
        System.out.println("Tax updated. ID=" + updated.getId());
    }
}
