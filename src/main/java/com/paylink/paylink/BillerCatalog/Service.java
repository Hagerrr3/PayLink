package com.paylink.paylink.BillerCatalog;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.List;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

@Entity
@Table(name = "services")
public class Service {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "service_id")
  private Long id;

  @Column(name = "service_name")
  private String name;

  @Column(name = "min_amount")
  private BigDecimal minAmount;

  @Column(name = "max_amount")
  private BigDecimal maxAmount;

  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(name = "service_input_fields", joinColumns = @JoinColumn(name = "service_id"))
  @Column(name = "field_name")
  @Fetch(FetchMode.SUBSELECT)
  private List<String> requiredFields;

  private String status;

  @ManyToOne
  @JoinColumn(name = "biller_id")
  private Biller biller;

  protected Service() {}

  public Service(
      Long id,
      String name,
      BigDecimal minAmount,
      BigDecimal maxAmount,
      List<String> requiredFields,
      boolean active) {
    this.id = id;
    this.name = name;
    this.minAmount = minAmount;
    this.maxAmount = maxAmount;
    this.requiredFields = requiredFields;
    this.status = active ? "ACTIVE" : "DISABLED";
  }

  public Biller getBiller() {
    return biller;
  }

  public void setBiller(Biller biller) {
    this.biller = biller;
  }

  public Long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public BigDecimal getMinAmount() {
    return minAmount;
  }

  public BigDecimal getMaxAmount() {
    return maxAmount;
  }

  public List<String> getRequiredFields() {
    return requiredFields;
  }

  public boolean isActive() {
    return "ACTIVE".equals(status);
  }

  public void setActive(boolean active) {
    this.status = active ? "ACTIVE" : "DISABLED";
  }
}
