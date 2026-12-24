package edu.sst.campusequipmentlending.dto;

import edu.sst.campusequipmentlending.validation.ReadableText;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Body of PUT /api/profiles/{id}: the full editable state, so every field is required. */
public record LendingDeskProfileReplaceRequest(
        @NotNull @ReadableText @Size(max = 100) String name,
        @NotNull @Email @ReadableText @Size(max = 254) String email,
        @NotNull @ReadableText @Size(max = 2000) String description,
        @NotNull @Size(min = 1, max = 20)
        List<@NotNull @ReadableText @Size(max = 50) String> tags
) {
}
