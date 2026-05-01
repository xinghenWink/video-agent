package com.videoagent.repository;

import com.videoagent.model.Storyboard;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StoryboardRepository extends JpaRepository<Storyboard, Long> {
    List<Storyboard> findBySceneIdOrderByShotIndex(Long sceneId);
}
