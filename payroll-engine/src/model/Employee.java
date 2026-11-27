package model;

/**
 * Staff member extending Person with job, department, salary, and bonus.
 */
public class Employee extends Person {
    public static final double MAX_RAISE_RATE = 0.25;
    private static final String EMPLOYEE_STATUS = "Employee";

    private String jobTitle;
    private String department;
    private double salary;
    private double bonus;

    public Employee(String id, String name, String jobTitle, String department, double salary, double bonus) {
        super(id, name);
        setJobTitle(jobTitle);
        setDepartment(department);
        setSalary(salary);
        setBonus(bonus);
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public void setJobTitle(String jobTitle) {
        if (jobTitle == null || jobTitle.isBlank()) {
            throw new IllegalArgumentException("Job title must not be null or blank.");
        }
        this.jobTitle = jobTitle.trim();
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        if (department == null || department.isBlank()) {
            throw new IllegalArgumentException("Department must not be null or blank.");
        }
        this.department = department.trim();
    }

    public double getSalary() {
        return salary;
    }

    public void setSalary(double salary) {
        if (Double.isNaN(salary) || Double.isInfinite(salary) || salary <= 0.0) {
            throw new IllegalArgumentException("Salary must be a finite number greater than 0.");
        }
        // Initial assignment from 0.0 is exempt from the raise cap.
        if (this.salary > 0.0 && salary > this.salary * (1.0 + MAX_RAISE_RATE)) {
            throw new IllegalArgumentException(
                "Salary raise cannot exceed 25% of current salary."
            );
        }
        this.salary = salary;
    }

    public double getBonus() {
        return bonus;
    }

    public void setBonus(double bonus) {
        if (Double.isNaN(bonus) || Double.isInfinite(bonus) || bonus < 0.0) {
            throw new IllegalArgumentException("Bonus must be a finite number greater than or equal to 0.");
        }
        this.bonus = bonus;
    }

    public String getStatus() {
        return EMPLOYEE_STATUS;
    }
}
