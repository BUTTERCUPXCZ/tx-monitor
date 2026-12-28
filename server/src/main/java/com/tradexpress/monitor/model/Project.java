package com.tradexpress.monitor.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "projects")
public class Project {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String name;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Platform platform;

  @JdbcTypeCode(SqlTypes.ARRAY)
  @Column(nullable = false)
  private List<String> appPackages = List.of();

  @Column(nullable = false)
  private boolean storeLogs;

  protected Project() {}

  public Project(String name, Platform platform) {
    this.name = name;
    this.platform = platform;
  }

  public Long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public Platform getPlatform() {
    return platform;
  }

  public List<String> getAppPackages() {
    return List.copyOf(appPackages);
  }

  public boolean isStoreLogs() {
    return storeLogs;
  }

  public void setStoreLogs(boolean storeLogs) {
    this.storeLogs = storeLogs;
  }

  public void update(String name, List<String> appPackages) {
    this.name = name;
    this.appPackages = List.copyOf(appPackages);
  }
}
