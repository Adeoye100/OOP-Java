package app;

import java.util.Collections;
import java.util.List;
import model.Employee;
import model.Manager;
import model.Payslip;
import model.Person;
import service.PayrollService;
import service.TaxCalculator;

/**
 * Console checks for the model rules and the payroll acceptance cases.
 * Prints PASS or FAIL for each one and exits with code 1 if anything fails.
 */
public class SelfCheck {
    private static final double EPSILON = 1e-6;
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        runPhase1ModelChecks();
        runPhase2ServiceChecks();

        System.out.println("----------------------------------------");
        System.out.println("Summary: " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void runPhase1ModelChecks() {
        // Person validation
        Person person = new Person("P-01", "Ada Lovelace");
        check("Person getters return trimmed values",
            person.getId().equals("P-01") && person.getName().equals("Ada Lovelace"));

        assertThrows("Person rejects blank name", () -> new Person("P-02", "   "));
        assertThrows("Person rejects null ID", () -> new Person(null, "Ada"));
        assertThrows("Person setName rejects null", () -> person.setName(null));
        assertThrows("Person setId rejects blank", () -> person.setId(""));

        // Employee validation & inheritance
        Employee emp = new Employee("E-01", "Chidi Okafor", "Analyst", "Finance", 100000.0, 0.0);
        check("Employee status is Employee", emp.getStatus().equals("Employee"));
        check("Employee initial salary assigned", approxEqual(emp.getSalary(), 100000.0));

        assertThrows("Employee rejects negative salary on setSalary", () -> emp.setSalary(-1.0));
        check("Previous salary unchanged after rejected setSalary(-1)",
            approxEqual(emp.getSalary(), 100000.0));

        assertThrows("Employee rejects zero salary", () -> emp.setSalary(0.0));
        assertThrows("Employee rejects NaN salary", () -> emp.setSalary(Double.NaN));
        assertThrows("Employee rejects infinite salary", () -> emp.setSalary(Double.POSITIVE_INFINITY));

        assertThrows("Raising 100000.00 to 130000.00 (>25%) is rejected", () -> emp.setSalary(130000.0));
        check("Salary remains 100000.00 after rejected raise",
            approxEqual(emp.getSalary(), 100000.0));

        emp.setSalary(120000.0);
        check("Raising 100000.00 to 120000.00 (<=25%) succeeds",
            approxEqual(emp.getSalary(), 120000.0));

        assertThrows("Employee rejects negative bonus", () -> emp.setBonus(-0.01));
        assertThrows("Employee rejects NaN bonus", () -> emp.setBonus(Double.NaN));
        assertThrows("Employee rejects blank jobTitle", () -> emp.setJobTitle(" "));
        assertThrows("Employee rejects null department", () -> emp.setDepartment(null));

        // Manager validation & polymorphism
        Manager mgr = new Manager("M-01", "Ngozi Eze", "Engineering Lead", "Engineering", 100000.0, 5000.0, 6);
        check("Manager status overrides to Manager", mgr.getStatus().equals("Manager"));
        check("Manager inherits ID and name", mgr.getId().equals("M-01") && mgr.getName().equals("Ngozi Eze"));
        check("Manager stores teamSize", mgr.getTeamSize() == 6);
        assertThrows("Manager rejects negative teamSize", () -> mgr.setTeamSize(-1));
        check("Manager teamSize unchanged after rejection", mgr.getTeamSize() == 6);

        Manager mgrDefaultTeam = new Manager("M-02", "Bola Ade", "Ops Lead", "Operations", 100000.0, 0.0);
        check("Manager 6-arg constructor defaults teamSize to 0",
            mgrDefaultTeam.getStatus().equals("Manager") && mgrDefaultTeam.getTeamSize() == 0);

        // Payslip format check
        Payslip sample = new Payslip("Chidi Okafor", 100000.0, 20000.0, 80000.0);
        String expectedFormat = String.join(
            System.lineSeparator(),
            "OFFICIAL PAYSLIP",
            "NAME:  Chidi Okafor",
            "GROSS: 100000.00",
            "TAX:   20000.00",
            "NET:   80000.00"
        );
        check("Payslip format matches specification", sample.format().equals(expectedFormat));
    }

    private static void runPhase2ServiceChecks() {
        PayrollService payrollService = new PayrollService();

        // Acceptance Check 1: Employee, gross 40000.00 -> tax 2000.00, net 38000.00
        Employee emp40k = new Employee("E-101", "Amina Bello", "Clerk", "Operations", 40000.0, 0.0);
        Payslip p1 = payrollService.run(List.of(emp40k)).get(0);
        check("Acceptance 1: Employee gross 40000.00 -> tax 2000.00, net 38000.00",
            approxEqual(p1.gross(), 40000.0) && approxEqual(p1.tax(), 2000.0) && approxEqual(p1.net(), 38000.0));

        // Acceptance Check 2: Employee, gross 99999.00 -> tax 9999.90, net 89999.10
        Employee emp99k = new Employee("E-102", "Tunde Ade", "Technician", "Support", 99999.0, 0.0);
        Payslip p2 = payrollService.run(List.of(emp99k)).get(0);
        check("Acceptance 2: Employee gross 99999.00 -> tax 9999.90, net 89999.10",
            approxEqual(p2.gross(), 99999.0) && approxEqual(p2.tax(), 9999.90) && approxEqual(p2.net(), 89999.10));

        // Acceptance Check 3: Employee, gross 100000.00 -> 20% bracket, tax 20000.00, net 80000.00
        Employee emp100k = new Employee("E-103", "Sadiq Musa", "Developer", "Engineering", 100000.0, 0.0);
        Payslip p3 = payrollService.run(List.of(emp100k)).get(0);
        check("Acceptance 3: Employee gross 100000.00 -> tax 20000.00, net 80000.00",
            approxEqual(p3.gross(), 100000.0) && approxEqual(p3.tax(), 20000.0) && approxEqual(p3.net(), 80000.0));

        // Acceptance Check 4: Manager, gross 100000.00 -> 25% rate, tax 25000.00, net 75000.00
        Manager mgr100k = new Manager("M-104", "Kemi Balogun", "Lead", "Engineering", 100000.0, 0.0, 5);
        Payslip p4 = payrollService.run(List.of(mgr100k)).get(0);
        check("Acceptance 4: Manager gross 100000.00 -> tax 25000.00, net 75000.00",
            approxEqual(p4.gross(), 100000.0) && approxEqual(p4.tax(), 25000.0) && approxEqual(p4.net(), 75000.0));

        // Acceptance Check 5: Employee, base 80000.00 + bonus 20000.00 -> gross 100000.00, tax 20000.00
        Employee empBonus = new Employee("E-105", "Ifeoma Obi", "Designer", "Product", 80000.0, 20000.0);
        Payslip p5 = payrollService.run(List.of(empBonus)).get(0);
        check("Acceptance 5: Employee 80000 + 20000 bonus -> gross 100000.00, tax 20000.00, net 80000.00",
            approxEqual(p5.gross(), 100000.0) && approxEqual(p5.tax(), 20000.0) && approxEqual(p5.net(), 80000.0));

        // Bracket edges at 50000.00 and 300000.00
        check("TaxCalculator 50000.00 Employee rate is 0.10",
            approxEqual(TaxCalculator.rateFor(50000.0, "Employee"), 0.10));
        check("TaxCalculator 300000.00 Employee rate is 0.30",
            approxEqual(TaxCalculator.rateFor(300000.0, "Employee"), 0.30));
        check("TaxCalculator 300000.00 Manager rate is 0.35",
            approxEqual(TaxCalculator.rateFor(300000.0, "Manager"), 0.35));

        // Empty and null list checks
        assertThrows("PayrollService rejects empty list", () -> payrollService.run(Collections.emptyList()));
        assertThrows("PayrollService rejects null list", () -> payrollService.run(null));
        assertThrows("TaxCalculator rejects negative gross", () -> TaxCalculator.rateFor(-1.0, "Employee"));
        assertThrows("TaxCalculator rejects blank status", () -> TaxCalculator.rateFor(1000.0, " "));
    }

    private static boolean approxEqual(double actual, double expected) {
        return Math.abs(actual - expected) < EPSILON;
    }

    private static void check(String description, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("PASS: " + description);
        } else {
            failed++;
            System.out.println("FAIL: " + description);
        }
    }

    private static void assertThrows(String description, Runnable action) {
        try {
            action.run();
            failed++;
            System.out.println("FAIL: " + description + " (expected IllegalArgumentException, none thrown)");
        } catch (IllegalArgumentException ex) {
            passed++;
            System.out.println("PASS: " + description + " -> " + ex.getMessage());
        }
    }
}
