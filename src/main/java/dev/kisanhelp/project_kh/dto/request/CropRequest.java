package dev.kisanhelp.project_kh.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CropRequest(

        @NotBlank(message = "crop name required")
        String cropName,
        @NotBlank(message = "soil type required")
        String soilType,
        @NotNull(message = "acre required")
        @Positive(message = "acre must be greater than 0")
        double acre,
        @NotBlank(message = "water source required")
        String waterSource,
        @NotBlank(message = "month required")
        String monthToStart) {
}
