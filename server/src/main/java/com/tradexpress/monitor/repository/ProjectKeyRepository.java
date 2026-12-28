package com.tradexpress.monitor.repository;

import com.tradexpress.monitor.model.ProjectKey;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProjectKeyRepository extends JpaRepository<ProjectKey, Long> {
  List<ProjectKey> findByProjectIdOrderById(long projectId);

  @Query("select k.project.id from ProjectKey k where k.publicKey = :key and k.active = true")
  Optional<Long> findProjectIdByActiveKey(String key);
}
