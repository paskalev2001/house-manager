package testutil;

import org.elDom.export.PaymentExportRow;
import org.elDom.export.PaymentExporter;

import java.util.ArrayList;
import java.util.List;

public class FakePaymentExporter implements PaymentExporter {

    private final List<PaymentExportRow> exported = new ArrayList<>();

    @Override
    public void export(PaymentExportRow row) {
        exported.add(row);
    }

    public List<PaymentExportRow> getExported() {
        return exported;
    }
}
