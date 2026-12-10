package discodeit.hrbank.demo.domain.employee.repository.projection;

public interface EmployeeDistributionProjection { // Entity 전체를 조회하지 않고 필요한 데이터만 가져오는 방식

    String getGroupKey();

    Long getEmployeeCount();
}
