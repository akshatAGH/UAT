package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.State;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface StateRepo extends JpaRepository<State,Long> {
    @Query("SELECT s.id FROM State s WHERE LOWER(s.stateName) = LOWER(:stateName)")
    Optional<Long> findIdByStateNameIgnoreCase(@Param("stateName") String stateName);

    @Query("SELECT CASE WHEN COUNT(s) > 0 THEN TRUE ELSE FALSE END FROM State s WHERE LOWER(s.stateName) = LOWER(:stateName)")
    boolean existsByStateNameIgnoreCase(@Param("stateName") String stateName);

}
