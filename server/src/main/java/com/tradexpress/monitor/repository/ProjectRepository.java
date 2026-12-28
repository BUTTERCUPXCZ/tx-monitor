package com.tradexpress.monitor.repository;

import com.tradexpress.monitor.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProjectRepository extends JpaRepository<Project, Long> {
  boolean existsByName(String name);

  /** The database deletes the keys, issues and events of the project itself. */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query("DELETE FROM Project p WHERE p.id = :id")
  void deleteWithContents(@Param("id") long id);
}
