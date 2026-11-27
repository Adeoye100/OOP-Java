package service;

import java.util.ArrayList;
import java.util.List;
import model.Employee;
import model.Payslip;

/**
 * Executes the three-stage payroll calculation across a non-empty staff list.
 */
public class PayrollService {
    public List<Payslip> run(List<Employee> staff) {
        if (staff == null || staff.isEmpty()) {
            throw new IllegalArgumentException("Cannot run payroll on an empty staff list.");
        }

        List<Payslip> payslips = new ArrayList<>(staff.size());
        for (Employee employee : staff) {
            if (employee == null) {
                throw new IllegalArgumentException("Staff list must not contain null entries.");
            }

            // Stage (a): Read base salary and role.
            double gross = employee.getSalary();
            String status = employee.getStatus();

            // Stage (b): Add bonus with += for gross pay and query TaxCalculator.rateFor.
            gross += employee.getBonus();
            double taxRate = TaxCalculator.rateFor(gross, status);

            // Stage (c): Compute tax and subtract it with -=.
            double tax = gross * taxRate;
            double net = gross;
            net -= tax;

            payslips.add(new Payslip(employee.getName(), gross, tax, net));
        }
        return List.copyOf(payslips);
    }
}
