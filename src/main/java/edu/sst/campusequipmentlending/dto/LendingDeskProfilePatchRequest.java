package edu.sst.campusequipmentlending.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import edu.sst.campusequipmentlending.validation.ReadableText;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Body of PATCH /api/profiles/{id}. An omitted field arrives as null and keeps its stored value.
 * An explicit JSON null is rejected with 400, because no field may be empty.
 *
 * <p>A class with setters rather than a record: Jackson's null check would also reject omitted
 * fields if they were record components.
 */
public class LendingDeskProfilePatchRequest {

    @JsonSetter(nulls = Nulls.FAIL)
    @ReadableText @Size(max = 100)
    private String name;

    @JsonSetter(nulls = Nulls.FAIL)
    @Email @ReadableText @Size(max = 254)
    private String email;

    @JsonSetter(nulls = Nulls.FAIL)
    @ReadableText @Size(max = 2000)
    private String description;

    @JsonSetter(nulls = Nulls.FAIL)
    @Size(min = 1, max = 20)
    private List<@NotNull @ReadableText @Size(max = 50) String> tags;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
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
}
