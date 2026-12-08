package model;

import java.util.Locale;

/**
 * One person's payroll result: gross, tax and net pay. Cannot be changed once made.
 */
public record Payslip(String name, double gross, double tax, double net) {
    public Payslip {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Payslip name must not be null or blank.");
        }
        if (Double.isNaN(gross) || Double.isInfinite(gross)
                || Double.isNaN(tax) || Double.isInfinite(tax)
                || Double.isNaN(net) || Double.isInfinite(net)) {
            throw new IllegalArgumentException("Payslip amounts must be finite numbers.");
        }
    }

    public String format() {
        return String.format(
            Locale.US,
            "OFFICIAL PAYSLIP%nNAME:  %s%nGROSS: %.2f%nTAX:   %.2f%nNET:   %.2f",
            name,
            gross,
            tax,
            net
        );
    }
}
