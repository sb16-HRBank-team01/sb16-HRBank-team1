package discodeit.hrbank.demo.domain.dashboard.dto;

public record EmployeeStatistics(long totalEmployees, long activeEmployees,
                                 long resignedEmployees) {
    public long countableEmployees() {
        return totalEmployees - resignedEmployees;
    }
}
