package model;

public class StaffMember implements Comparable<StaffMember> {
    private final String staffId;
    private final String name;
    private final Seniority seniority;
    private int caseLoad;
    private boolean available;

    public StaffMember(String staffId, String name, Seniority seniority) {
        this.staffId = staffId;
        this.name = name;
        this.seniority = seniority;
        this.caseLoad = 0;
        this.available = true;
    }

    public String getStaffId() {
        return staffId;
    }

    public String getName() {
        return name;
    }

    public Seniority getSeniority() {
        return seniority;
    }

    public int getCaseLoad() {
        return caseLoad;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    // Set to public for classes outside of package to have access
    public void setCaseLoad(int caseLoad) {
        this.caseLoad = caseLoad;
    }

    // TODO: Order by caseLoad (lowest first), then by staffId to break ties.
    @Override
    public int compareTo(StaffMember other) {
        if (other.getCaseLoad() > this.caseLoad) {
            return -1;
        }
        else if (other.getCaseLoad() < this.caseLoad) {
            return 1;
        }
        else {
            if (other.getStaffId().compareTo(staffId) > 0) {
                return -1;
            }
            else if (other.getStaffId().compareTo(staffId) < 0){
                return 1;
            }
            else {
                return 0;
            }
        }
    }

    @Override
    public String toString() {
        return name + " (" + staffId + ", " + seniority + ", load " + caseLoad + ")";
    }
}
