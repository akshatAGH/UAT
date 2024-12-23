package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.Segmentation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SegmentationRepo extends JpaRepository<Segmentation,Long> {


    boolean segmentationDataExist(Long id);
}
