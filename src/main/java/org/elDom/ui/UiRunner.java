package org.elDom.ui;

public class UiRunner {
    public void runSafe(Runnable action) {
        try {
            action.run();
        } catch (org.elDom.validation.ValidationException ex) {
            System.out.println("Validation Error: " + ex.getMessage());
        } catch (Exception ex) {
            System.out.println("Unexpected error: " + ex.getMessage());
            // for debugging purposes:
            ex.printStackTrace();
        }
    }
}
