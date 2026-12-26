package edu.sst.campusequipmentlending.dto;

import org.springframework.data.domain.Page;

import java.util.List;

public record EquipmentItemPageResponse(
        List<EquipmentItemResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
    public EquipmentItemPageResponse(Page<EquipmentItemResponse> result) {
        this(result.getContent(), result.getNumber(), result.getSize(), result.getTotalElements(),
                result.getTotalPages(), result.getTotalElements() == 0 || result.isFirst(), result.getNumber() >= result.getTotalPages() - 1);
    }
}
