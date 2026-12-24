package edu.sst.campusequipmentlending.dto;

import java.util.List;

/** Tags are sorted alphabetically. */
public record LendingDeskProfileResponse(
        Long id,
        String name,
        String email,
        String description,
        List<String> tags
) {
}
