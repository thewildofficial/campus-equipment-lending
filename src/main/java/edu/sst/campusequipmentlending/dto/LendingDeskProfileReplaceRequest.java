package edu.sst.campusequipmentlending.dto;

import edu.sst.campusequipmentlending.validation.ReadableText;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Body of PUT /api/profiles/{id}: the full editable state, so every field is required. */
public record LendingDeskProfileReplaceRequest(
        @NotNull @ReadableText(min = 2, max = 100) String name,
        @NotNull @Email @ReadableText(max = 254) String email,
        @NotNull @ReadableText(min = 5, max = 1000) String description,
        @NotNull @Size(max = 10)
        List<@NotNull @ReadableText(max = 40) String> tags
) {
}
