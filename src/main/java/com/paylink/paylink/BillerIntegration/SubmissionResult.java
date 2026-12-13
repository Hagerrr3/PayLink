package com.paylink.paylink.BillerIntegration;

public class SubmissionResult {

  public enum Status {
    COMPLETED,
    FAILED,
    UNKNOWN,
    PENDING
  }

  private final Status status;
  private final String reference;

  public SubmissionResult(Status status, String reference) {
    this.status = status;
    this.reference = reference;
  }

  public Status getStatus() {
    return status;
  }

  public String getReference() {
    return reference;
  }
}
