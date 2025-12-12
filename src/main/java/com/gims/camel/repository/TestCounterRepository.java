package com.gims.camel.repository;

import com.gims.camel.entity.TestCounterEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TestCounterRepository extends JpaRepository<TestCounterEntity, String> {
}
