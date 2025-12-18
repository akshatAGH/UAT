package com.upheadmanagment.millmitra.repository.features.contactmanagement;

import org.springframework.data.domain.Page;
import com.upheadmanagment.millmitra.entity.contactmanagement.Party;
import com.upheadmanagment.millmitra.entity.features.contactmanagement.Retailer;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface RetailerRepo extends JpaRepository<Retailer, Long> {

    @Query("""
        select r.party
        from Retailer r
        where r.deleted = false
    """)
    Page<Party> findAllActiveRetailerParties(Pageable pageable);
}
