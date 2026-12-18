package com.paylink.paylink.BillerCatalog;

import com.paylink.paylink.BillerIntegration.BillerAdapter;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.util.List;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

@Entity
@Table(name = "billers")
public class Biller {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "biller_id")
  private Long id;

  @Column(name = "biller_name")
  private String name;

  private String category;

  @Column(name = "integration_type")
  private String integrationType;

  private String status;

  @OneToMany(mappedBy = "biller", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
  @Fetch(FetchMode.SUBSELECT)
  private List<Service> services;

  @Transient private BillerAdapter adapter;

  protected Biller() {}

  public Biller(
      Long id,
      String name,
      String category,
      boolean active,
      List<Service> services,
      BillerAdapter adapter) {
    this.id = id;
    this.name = name;
    this.category = category;
    this.status = active ? "ACTIVE" : "DISABLED";
    this.services = services;
    this.adapter = adapter;
    for (Service service : services) {
      service.setBiller(this);
    }
  }

  public Long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public String getCategory() {
    return category;
  }

  public String getIntegrationType() {
    return integrationType;
  }

  public boolean isActive() {
    return "ACTIVE".equals(status);
  }

  public void setActive(boolean active) {
    this.status = active ? "ACTIVE" : "DISABLED";
  }

  public List<Service> getServices() {
    return services;
  }

  public BillerAdapter getAdapter() {
    return adapter;
  }

  public void setAdapter(BillerAdapter adapter) {
    this.adapter = adapter;
  }
}
