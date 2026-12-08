package service;

/**
 * Illustrative tax rates by gross pay, plus a surcharge for managers.
 * The numbers are made up for this project and are not real tax law.
 */
public final class TaxCalculator {
    public static final double HIGH_BRACKET_THRESHOLD = 300000.0;
    public static final double HIGH_BRACKET_RATE = 0.30;

    public static final double MID_BRACKET_THRESHOLD = 100000.0;
    public static final double MID_BRACKET_RATE = 0.20;

    public static final double LOW_BRACKET_THRESHOLD = 50000.0;
    public static final double LOW_BRACKET_RATE = 0.10;

    public static final double BASE_BRACKET_RATE = 0.05;
    public static final double MANAGER_SURCHARGE_RATE = 0.05;
    private static final String MANAGER_STATUS = "Manager";

    private TaxCalculator() {
    }

    public static double rateFor(double gross, String status) {
        if (Double.isNaN(gross) || Double.isInfinite(gross) || gross < 0.0) {
            throw new IllegalArgumentException("Gross pay must be a finite number greater than or equal to 0.");
        }
        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException("Status must not be null or blank.");
        }

        double baseRate;
        if (gross >= HIGH_BRACKET_THRESHOLD) {
            baseRate = HIGH_BRACKET_RATE;
        } else if (gross >= MID_BRACKET_THRESHOLD) {
            baseRate = MID_BRACKET_RATE;
        } else if (gross >= LOW_BRACKET_THRESHOLD) {
            baseRate = LOW_BRACKET_RATE;
        } else {
            baseRate = BASE_BRACKET_RATE;
        }

        double surcharge = status.trim().equals(MANAGER_STATUS) ? MANAGER_SURCHARGE_RATE : 0.0;
        return baseRate + surcharge;
    }
}
