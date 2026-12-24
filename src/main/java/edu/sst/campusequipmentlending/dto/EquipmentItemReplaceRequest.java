package edu.sst.campusequipmentlending.dto;

import edu.sst.campusequipmentlending.validation.ReadableText;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Body of PUT /api/listings/{id}: the full editable state, so every field is required. */
public record EquipmentItemReplaceRequest(
        @NotNull @ReadableText @Size(max = 100) String name,
        @NotNull @ReadableText @Size(max = 2000) String description,
        @NotNull @Size(min = 1, max = 20)
        List<@NotNull @ReadableText @Size(max = 50) String> tags,
        @NotNull Long ownerId
) {
}
