package dev.sivalabs.jam.publishing;

import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.Range;

record CreateEditionForm(
        @NotNull(message = "Month is required") @Range(min = 1, max = 12, message = "Month must be between 1 and 12")
        Integer month,

        @NotNull(message = "Year is required") @Range(min = 1000, max = 9999, message = "Year must have four digits")
        Integer year) {
    static CreateEditionForm empty() {
        return new CreateEditionForm(null, null);
    }
}
