package org.elDom.ui;

import org.elDom.entity.Payment;
import org.elDom.service.PaymentService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

public class PaymentMenu {

    private final PaymentService paymentService;

    public PaymentMenu(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    public void show(InputReader in, MenuPrinter printer, UiRunner runner) {
        while (true) {
            printer.printPayments();
            int choice = in.readInt("Selection: ", 0, 2);

            switch (choice) {
                case 1 -> runner.runSafe(() -> createPayment(in));
                case 2 -> runner.runSafe(() -> findPayment(in));
                case 0 -> { return; }
            }
        }
    }

    private void createPayment(InputReader in) {

        long companyId = in.readLong("Company ID: ", 1);
        long employeeId = in.readLong("Employee ID: ", 1);
        long buildingId = in.readLong("Building ID: ", 1);
        long apartmentId = in.readLong("Apartment ID: ", 1);

        int year = in.readInt("Year: ", 1800, 2200);
        int month = in.readInt("Month (1-12): ", 1, 12);

        String amountStr = in.readNonEmpty("Amount: ");
        BigDecimal amount = new BigDecimal(amountStr);

        LocalDate date = LocalDate.now();

        Payment p = paymentService.pay(companyId, employeeId, buildingId, apartmentId, amount, date, year, month);
        System.out.println("Payment added with ID=" + p.getId());

    }

    private void findPayment(InputReader in) {
        long apartmentId = in.readLong("Apartment ID: ", 1);
        int year = in.readInt("Year: ", 1800, 2200);
        int month = in.readInt("Month (1-12): ", 1, 12);

        Optional<Payment> p = paymentService.findByApartmentAndPeriod(apartmentId, year, month);
        if (p.isEmpty()) {
            System.out.println("No payment found.");
            return;
        }
        System.out.printf("Payment ID=%d | amount=%s | date=%s%n",
                p.get().getId(), p.get().getAmount(), p.get().getPaymentDate());
    }
}
