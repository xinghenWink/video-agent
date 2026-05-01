package com.videoagent.repository;

import com.videoagent.model.StoryboardImage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface StoryboardImageRepository extends JpaRepository<StoryboardImage, Long> {
    Optional<StoryboardImage> findByStoryboardId(Long storyboardId);
}
