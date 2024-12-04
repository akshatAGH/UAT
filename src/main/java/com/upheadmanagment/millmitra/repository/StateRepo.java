package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.State;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StateRepo extends JpaRepository<State,Long> {
    Optional<State> findBystateName(String stateName);
}
