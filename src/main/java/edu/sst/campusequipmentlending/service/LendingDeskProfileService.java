package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePageResponse;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileReplaceRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.exception.ConflictException;
import edu.sst.campusequipmentlending.exception.DuplicateLendingDeskProfileEmailException;
import edu.sst.campusequipmentlending.exception.LendingDeskProfileNotFoundException;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class LendingDeskProfileService {

    private final LendingDeskProfileRepository profiles;

    public LendingDeskProfileService(LendingDeskProfileRepository profiles) {
        this.profiles = profiles;
    }

    @Transactional
    public LendingDeskProfileResponse create(LendingDeskProfileCreateRequest request) {
        LendingDeskProfile profile = new LendingDeskProfile();
        profile.setName(request.name().strip());
        profile.setEmail(availableEmail(request.email(), null));
        profile.setDescription(request.description().strip());
        profile.setTags(Tags.normalize(request.tags()));
        return save(profile);
    }

    public LendingDeskProfilePageResponse findAll(int page, int size) {
        return toPage(Requests.page(page, size, paging -> profiles.findAll(paging)));
    }

    public LendingDeskProfileResponse findById(Long id) {
        return toResponse(get(id));
    }

    @Transactional
    public LendingDeskProfileResponse replace(Long id, LendingDeskProfileReplaceRequest request) {
        LendingDeskProfile profile = get(id);
        profile.setEmail(availableEmail(request.email(), id));
        profile.setName(request.name().strip());
        profile.setDescription(request.description().strip());
        profile.setTags(Tags.normalize(request.tags()));
        return save(profile);
    }

    /** Changes only the supplied (non-null) fields. */
    @Transactional
    public LendingDeskProfileResponse patch(Long id, LendingDeskProfilePatchRequest request) {
        LendingDeskProfile profile = get(id);
        if (request.getEmail() != null) {
            profile.setEmail(availableEmail(request.getEmail(), id));
        }
        if (request.getName() != null) {
            profile.setName(request.getName().strip());
        }
        if (request.getDescription() != null) {
            profile.setDescription(request.getDescription().strip());
        }
        if (request.getTags() != null) {
            profile.setTags(Tags.normalize(request.getTags()));
        }
        return save(profile);
    }

    public LendingDeskProfilePageResponse searchByTag(String tag, int page, int size) {
        return toPage(Requests.page(page, size, paging -> profiles.findDistinctByTag(Tags.normalize(tag), paging)));
    }

    private LendingDeskProfilePageResponse toPage(Page<LendingDeskProfile> result) {
        return new LendingDeskProfilePageResponse(result.map(this::toResponse));
    }

    private LendingDeskProfile get(Long id) {
        Requests.checkId(id);
        return profiles.findById(id)
                .orElseThrow(() -> new LendingDeskProfileNotFoundException(id));
    }

    /** Returns the email in stored form, or fails if a profile other than {@code ownId} uses it. */
    private String availableEmail(String email, Long ownId) {
        String normalized = email.toLowerCase(Locale.ROOT);
        profiles.findByEmailIgnoreCase(normalized)
                .filter(existing -> !existing.getId().equals(ownId))
                .ifPresent(existing -> {
                    throw new DuplicateLendingDeskProfileEmailException();
                });
        return normalized;
    }

    /**
     * Flushes now, so that a race lost to a concurrent request is reported as a 409:
     * the check in availableEmail cannot see a profile that is still being committed.
     */
    private LendingDeskProfileResponse save(LendingDeskProfile profile) {
        try {
            return toResponse(profiles.saveAndFlush(profile));
        } catch (OptimisticLockingFailureException e) {
            throw new ConflictException("Lending desk profile was changed by another request, please retry");
        } catch (DataIntegrityViolationException e) {
            if (e.getCause() instanceof ConstraintViolationException violation
                    && violation.getConstraintName() != null
                    && violation.getConstraintName().toLowerCase(Locale.ROOT)
                            .contains(LendingDeskProfile.EMAIL_CONSTRAINT)) {
                throw new DuplicateLendingDeskProfileEmailException();
            }
            throw e;
        }
    }

    private LendingDeskProfileResponse toResponse(LendingDeskProfile profile) {
        return new LendingDeskProfileResponse(profile.getId(), profile.getName(), profile.getEmail(),
                profile.getDescription(), Tags.sorted(profile.getTags()));
    }
}
