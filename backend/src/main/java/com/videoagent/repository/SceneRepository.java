package com.videoagent.repository;

import com.videoagent.model.Scene;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SceneRepository extends JpaRepository<Scene, Long> {
    List<Scene> findByScriptIdOrderBySceneIndex(Long scriptId);
}
