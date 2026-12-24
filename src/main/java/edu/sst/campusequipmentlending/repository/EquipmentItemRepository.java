package edu.sst.campusequipmentlending.repository;

import edu.sst.campusequipmentlending.entity.EquipmentItem;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EquipmentItemRepository extends JpaRepository<EquipmentItem, Long> {

    @Query("select distinct i from EquipmentItem i join i.tags t where lower(t) = lower(:tag) order by i.id")
    List<EquipmentItem> findDistinctByTag(@Param("tag") String tag);

    List<EquipmentItem> findByOwner_Id(Long ownerId, Sort sort);
}
