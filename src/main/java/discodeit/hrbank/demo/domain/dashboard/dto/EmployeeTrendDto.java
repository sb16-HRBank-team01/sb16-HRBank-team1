package discodeit.hrbank.demo.domain.dashboard.dto;

import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "직원 수 추이 정보")
public record EmployeeTrendDto(

        @Schema(description = "시점 (날짜)", example = "2023-01-01")
        LocalDate date,

        @Schema(description = "직원 수", example = "150")
        long count,

        @Schema(description = "증감 (이전 시점 대비)", example = "5")
        long change,

        @Schema(description = "증감률 (이전 시점 대비, %)", example = "3.5")
        double changeRate
) {
}