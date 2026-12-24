package edu.sst.campusequipmentlending.dto;

import java.util.List;

/** Tags are sorted alphabetically. The owner is exposed by ID only. */
public record EquipmentItemResponse(
        Long id,
        String name,
        String description,
        List<String> tags,
        Long ownerId
) {
}
