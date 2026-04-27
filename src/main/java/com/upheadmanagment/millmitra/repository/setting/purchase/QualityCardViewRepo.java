package com.upheadmanagment.millmitra.repository.setting.purchase;

import com.upheadmanagment.millmitra.entity.settings.Mill;
import com.upheadmanagment.millmitra.entity.settings.purchase.QualityCardView;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * QualityCardViewRepo
 *
 * @author SUNIT MAL
 * @since 15-04-26
 */
@Repository
public interface QualityCardViewRepo extends JpaRepository<QualityCardView, Long> {
    List<QualityCardView> findAllByDeletedFalse();
}
