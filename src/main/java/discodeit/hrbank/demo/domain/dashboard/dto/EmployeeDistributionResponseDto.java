package discodeit.hrbank.demo.domain.dashboard.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "직원 분포 정보")
public record EmployeeDistributionResponseDto(

        @Schema(description = "분류명 (부서명 또는 직무명)",
                example = "개발팀")
        String groupKey,

        @Schema(description = "직원 수", example = "25")
        Long count,

        @Schema(description = "비율 (%)", example = "16.7")
        Double percentage
) {
}