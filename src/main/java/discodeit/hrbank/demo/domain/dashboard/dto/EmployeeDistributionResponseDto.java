package discodeit.hrbank.demo.domain.dashboard.dto;

public record EmployeeDistributionResponseDto(
        String groupKey,
        Long count,
        Double percentage
) {
}
