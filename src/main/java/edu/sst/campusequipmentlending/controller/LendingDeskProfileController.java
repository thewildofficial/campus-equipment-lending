package edu.sst.campusequipmentlending.controller;

import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePageResponse;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileReplaceRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.service.LendingDeskProfileService;
import edu.sst.campusequipmentlending.validation.ReadableText;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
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

@RestController
@RequestMapping("/api/profiles")
public class LendingDeskProfileController {

    private final LendingDeskProfileService service;

    public LendingDeskProfileController(LendingDeskProfileService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<LendingDeskProfileResponse> create(@Valid @RequestBody LendingDeskProfileCreateRequest request) {
        LendingDeskProfileResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/profiles/" + created.id())).body(created);
    }

    @GetMapping
    public LendingDeskProfilePageResponse findAll(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return service.findAll(page, size);
    }

    @GetMapping("/{id}")
    public LendingDeskProfileResponse findById(@PathVariable @Positive Long id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    public LendingDeskProfileResponse replace(@PathVariable @Positive Long id,
                                 @Valid @RequestBody LendingDeskProfileReplaceRequest request) {
        return service.replace(id, request);
    }

    @PatchMapping("/{id}")
    public LendingDeskProfileResponse patch(@PathVariable @Positive Long id,
                               @Valid @RequestBody LendingDeskProfilePatchRequest request) {
        return service.patch(id, request);
    }

    @GetMapping("/search")
    public LendingDeskProfilePageResponse searchByTag(
            @RequestParam @ReadableText(max = 40) String tag,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return service.searchByTag(tag, page, size);
    }
}
