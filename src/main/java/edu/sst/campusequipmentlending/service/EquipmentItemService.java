package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.EquipmentItemCreateRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemPageResponse;
import edu.sst.campusequipmentlending.dto.EquipmentItemPatchRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemReplaceRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemResponse;
import edu.sst.campusequipmentlending.entity.EquipmentItem;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.exception.ConflictException;
import edu.sst.campusequipmentlending.exception.EquipmentItemNotFoundException;
import edu.sst.campusequipmentlending.exception.LendingDeskProfileNotFoundException;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EquipmentItemService {

    private final EquipmentItemRepository items;
    private final LendingDeskProfileRepository profiles;

    public EquipmentItemService(EquipmentItemRepository items, LendingDeskProfileRepository profiles) {
        this.items = items;
        this.profiles = profiles;
    }

    @Transactional
    public EquipmentItemResponse create(EquipmentItemCreateRequest request) {
        EquipmentItem item = new EquipmentItem();
        item.setOwner(getOwner(request.ownerId()));
        item.setName(request.name().strip());
        item.setDescription(request.description().strip());
        item.setTags(Tags.normalize(request.tags()));
        return save(item);
    }

    public EquipmentItemPageResponse findAll(int page, int size) {
        return toPage(Requests.page(page, size, paging -> items.findAll(paging)));
    }

    public EquipmentItemResponse findById(Long id) {
        return toResponse(get(id));
    }

    @Transactional
    public EquipmentItemResponse replace(Long id, EquipmentItemReplaceRequest request) {
        EquipmentItem item = get(id);
        item.setOwner(getOwner(request.ownerId()));
        item.setName(request.name().strip());
        item.setDescription(request.description().strip());
        item.setTags(Tags.normalize(request.tags()));
        return save(item);
    }

    /** Changes only the supplied (non-null) fields. */
    @Transactional
    public EquipmentItemResponse patch(Long id, EquipmentItemPatchRequest request) {
        EquipmentItem item = get(id);
        if (request.getOwnerId() != null) {
            item.setOwner(getOwner(request.getOwnerId()));
        }
        if (request.getName() != null) {
            item.setName(request.getName().strip());
        }
        if (request.getDescription() != null) {
            item.setDescription(request.getDescription().strip());
        }
        if (request.getTags() != null) {
            item.setTags(Tags.normalize(request.getTags()));
        }
        return save(item);
    }

    public EquipmentItemPageResponse searchByTag(String tag, int page, int size) {
        return toPage(Requests.page(page, size, paging -> items.findDistinctByTag(Tags.normalize(tag), paging)));
    }

    public EquipmentItemPageResponse findByOwnerId(Long ownerId, int page, int size) {
        getOwner(ownerId);
        return toPage(Requests.page(page, size, paging -> items.findByOwner_Id(ownerId, paging)));
    }

    private EquipmentItemPageResponse toPage(Page<EquipmentItem> result) {
        return new EquipmentItemPageResponse(result.map(this::toResponse));
    }

    private EquipmentItem get(Long id) {
        Requests.checkId(id);
        return items.findById(id)
                .orElseThrow(() -> new EquipmentItemNotFoundException(id));
    }

    private LendingDeskProfile getOwner(Long ownerId) {
        Requests.checkId(ownerId);
        return profiles.findById(ownerId)
                .orElseThrow(() -> new LendingDeskProfileNotFoundException(ownerId));
    }

    /** Flushes now, so that a concurrent change to the same item is reported as a 409. */
    private EquipmentItemResponse save(EquipmentItem item) {
        try {
            return toResponse(items.saveAndFlush(item));
        } catch (OptimisticLockingFailureException e) {
            throw new ConflictException("Equipment item was changed by another request, please retry");
        }
    }

    private EquipmentItemResponse toResponse(EquipmentItem item) {
        return new EquipmentItemResponse(item.getId(), item.getName(), item.getDescription(),
                Tags.sorted(item.getTags()), item.getOwner().getId());
    }
}
