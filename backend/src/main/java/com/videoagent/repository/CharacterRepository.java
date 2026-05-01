package com.videoagent.repository;

import com.videoagent.model.Character;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CharacterRepository extends JpaRepository<Character, Long> {
    List<Character> findByProjectId(Long projectId);
}
