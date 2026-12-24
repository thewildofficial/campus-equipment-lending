package edu.sst.campusequipmentlending.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/** A campus lending desk. It owns any number of {@link EquipmentItem}s. */
@Entity
@Table(name = "lending_desk_profiles",
        uniqueConstraints = @UniqueConstraint(name = LendingDeskProfile.EMAIL_CONSTRAINT, columnNames = "email"))
public class LendingDeskProfile {

    public static final String EMAIL_CONSTRAINT = "uk_lending_desk_profiles_email";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Detects two requests changing the same record at once. */
    @Version
    private Long version;

    @Column(nullable = false, length = 100)
    private String name;

    /** Always stored in lower case, so the unique constraint ignores case too. */
    @Column(nullable = false, length = 512)
    private String email;

    /** Summary of the equipment this desk lends. */
    @Column(nullable = false, length = 2000)
    private String description;

    /** Supported equipment categories, stored in lower case. */
    @ElementCollection
    @CollectionTable(name = "lending_desk_profile_tags", joinColumns = @JoinColumn(name = "profile_id"))
    @Column(name = "tag", nullable = false, length = 100)
    private Set<String> tags = new HashSet<>();

    public Long getId() {
        return id;
    }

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

    public Set<String> getTags() {
        return tags;
    }

    public void setTags(Collection<String> newTags) {
        tags.clear();
        tags.addAll(newTags);
    }
}
