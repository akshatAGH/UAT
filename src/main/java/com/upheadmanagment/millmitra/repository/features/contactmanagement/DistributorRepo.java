package com.upheadmanagment.millmitra.repository.features.contactmanagement;

import org.springframework.data.domain.Page;
import com.upheadmanagment.millmitra.entity.contactmanagement.Party;
import com.upheadmanagment.millmitra.entity.features.contactmanagement.Distributor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface DistributorRepo extends JpaRepository<Distributor, Long> {

    @Query("""
        select d.party
        from Distributor d
        where d.deleted = false
    """)
    Page<Party> findAllActiveDistributorParties(Pageable pageable);
}
