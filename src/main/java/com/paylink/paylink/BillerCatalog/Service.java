package com.paylink.paylink.BillerCatalog;

import java.math.BigDecimal;
import java.util.List;

public class Service {
  private Long id;
  private String name;
  private BigDecimal minAmount;
  private BigDecimal maxAmount;
  private List<String> requiredFields;
  private boolean active;
  private Biller biller;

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
    this.active = active;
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
    return active;
  }
}
