package model;

/**
 * An employee who leads a team. Adds a team size and reports status "Manager".
 */
public class Manager extends Employee {
    private static final String MANAGER_STATUS = "Manager";

    private int teamSize;

    public Manager(String id, String name, String jobTitle, String department, double salary, double bonus) {
        this(id, name, jobTitle, department, salary, bonus, 0);
    }

    public Manager(String id, String name, String jobTitle, String department, double salary, double bonus, int teamSize) {
        super(id, name, jobTitle, department, salary, bonus);
        setTeamSize(teamSize);
    }

    public int getTeamSize() {
        return teamSize;
    }

    public void setTeamSize(int teamSize) {
        if (teamSize < 0) {
            throw new IllegalArgumentException("Team size must be 0 or greater.");
        }
        this.teamSize = teamSize;
    }

    @Override
    public String getStatus() {
        return MANAGER_STATUS;
    }
}
