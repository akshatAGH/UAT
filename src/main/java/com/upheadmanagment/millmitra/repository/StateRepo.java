package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.State;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface StateRepo extends JpaRepository<State,Long> {
    Optional<State> findByStateName(String stateName);

    boolean existsByStateName(String stateName);
}
