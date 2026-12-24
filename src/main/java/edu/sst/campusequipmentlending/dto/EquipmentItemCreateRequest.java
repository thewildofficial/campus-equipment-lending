package edu.sst.campusequipmentlending.dto;

import edu.sst.campusequipmentlending.validation.ReadableText;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Body of POST /api/listings. Every field is required; the ID is generated. */
public record EquipmentItemCreateRequest(
        @NotNull @ReadableText @Size(max = 100) String name,
        @NotNull @ReadableText @Size(max = 2000) String description,
        @NotNull @Size(min = 1, max = 20)
        List<@NotNull @ReadableText @Size(max = 50) String> tags,
        @NotNull Long ownerId
) {
}
