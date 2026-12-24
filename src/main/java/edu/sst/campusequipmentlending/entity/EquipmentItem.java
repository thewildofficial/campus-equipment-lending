package edu.sst.campusequipmentlending.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/** One physical equipment unit, managed by exactly one lending desk. */
@Entity
@Table(name = "equipment_items", indexes = @Index(name = "ix_equipment_items_owner", columnList = "owner_id"))
public class EquipmentItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Detects two requests changing the same record at once. */
    @Version
    private Long version;

    /** Asset name, for example "Camera CAM-014". */
    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 2000)
    private String description;

    /** Equipment categories, stored in lower case. */
    @ElementCollection
    @CollectionTable(name = "equipment_item_tags", joinColumns = @JoinColumn(name = "item_id"))
    @Column(name = "tag", nullable = false, length = 100)
    private Set<String> tags = new HashSet<>();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private LendingDeskProfile owner;

    public Long getId() {
        return id;
    }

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

    public Set<String> getTags() {
        return tags;
    }

    public void setTags(Collection<String> newTags) {
        tags.clear();
        tags.addAll(newTags);
    }

    public LendingDeskProfile getOwner() {
        return owner;
    }

    public void setOwner(LendingDeskProfile owner) {
        this.owner = owner;
    }
}
