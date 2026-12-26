package edu.sst.campusequipmentlending.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import edu.sst.campusequipmentlending.validation.ReadableText;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Body of PATCH /api/listings/{id}. An omitted field arrives as null and keeps its stored value.
 * An explicit JSON null is rejected with 400, because all fields are required.
 *
 * <p>A class with setters rather than a record: Jackson's null check would also reject omitted
 * fields if they were record components.
 */
public class EquipmentItemPatchRequest {

    @JsonSetter(nulls = Nulls.FAIL)
    @ReadableText(min = 2, max = 100)
    private String name;

    @JsonSetter(nulls = Nulls.FAIL)
    @ReadableText(min = 5, max = 1000)
    private String description;

    @JsonSetter(nulls = Nulls.FAIL)
    @Size(max = 10)
    private List<@NotNull @ReadableText(max = 40) String> tags;

    @JsonSetter(nulls = Nulls.FAIL)
    @Positive
    private Long ownerId;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }
}
