package com.fleetmanager.repository;

import com.fleetmanager.model.NodeAction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NodeActionRepository extends JpaRepository<NodeAction, Long> {
    List<NodeAction> findByNodeIdOrderByTimestampDesc(String nodeId);
}
