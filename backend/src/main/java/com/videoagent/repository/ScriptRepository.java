package com.videoagent.repository;

import com.videoagent.model.Script;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ScriptRepository extends JpaRepository<Script, Long> {
    Optional<Script> findTopByProjectIdOrderByVersionDesc(Long projectId);
}
