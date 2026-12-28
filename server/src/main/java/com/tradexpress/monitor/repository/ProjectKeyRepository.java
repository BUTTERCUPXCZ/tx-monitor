package com.tradexpress.monitor.repository;

import com.tradexpress.monitor.dto.KnownProject;
import com.tradexpress.monitor.model.ProjectKey;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProjectKeyRepository extends JpaRepository<ProjectKey, Long> {
  List<ProjectKey> findByProjectIdOrderById(long projectId);

  @Query(
      "select new com.tradexpress.monitor.dto.KnownProject(k.project.id, k.project.storeLogs)"
          + " from ProjectKey k where k.publicKey = :key and k.active = true")
  Optional<KnownProject> findProjectByActiveKey(String key);
}
