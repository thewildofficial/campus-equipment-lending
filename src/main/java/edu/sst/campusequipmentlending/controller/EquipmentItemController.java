package edu.sst.campusequipmentlending.controller;

import edu.sst.campusequipmentlending.dto.EquipmentItemCreateRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemPatchRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemReplaceRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemResponse;
import edu.sst.campusequipmentlending.service.EquipmentItemService;
import edu.sst.campusequipmentlending.validation.ReadableText;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/listings")
public class EquipmentItemController {

    private final EquipmentItemService service;

    public EquipmentItemController(EquipmentItemService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<EquipmentItemResponse> create(@Valid @RequestBody EquipmentItemCreateRequest request) {
        EquipmentItemResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/listings/" + created.id())).body(created);
    }

    @GetMapping
    public List<EquipmentItemResponse> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public EquipmentItemResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    public EquipmentItemResponse replace(@PathVariable Long id,
                                 @Valid @RequestBody EquipmentItemReplaceRequest request) {
        return service.replace(id, request);
    }

    @PatchMapping("/{id}")
    public EquipmentItemResponse patch(@PathVariable Long id,
                               @Valid @RequestBody EquipmentItemPatchRequest request) {
        return service.patch(id, request);
    }

    @GetMapping("/search")
    public List<EquipmentItemResponse> searchByTag(@RequestParam @ReadableText String tag) {
        return service.searchByTag(tag);
    }

    @GetMapping("/by-owner/{ownerId}")
    public List<EquipmentItemResponse> findByOwnerId(@PathVariable Long ownerId) {
        return service.findByOwnerId(ownerId);
    }
}
