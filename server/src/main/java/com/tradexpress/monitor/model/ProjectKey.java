package com.tradexpress.monitor.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** A public key that lets an application send errors to one project. It cannot read anything. */
@Entity
@Table(name = "project_keys")
public class ProjectKey {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "project_id")
  private Project project;

  @Column(nullable = false)
  private String publicKey;

  @Column(nullable = false)
  private boolean active = true;

  protected ProjectKey() {}

  public ProjectKey(Project project, String publicKey) {
    this.project = project;
    this.publicKey = publicKey;
  }

  public Long getId() {
    return id;
  }

  public Project getProject() {
    return project;
  }

  public String getPublicKey() {
    return publicKey;
  }

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean active) {
    this.active = active;
  }
}
