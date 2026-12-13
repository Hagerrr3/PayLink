package com.paylink.paylink.Payment;

public interface PaymentState {
  default void holdFunds(Payment p) {
    throw illegal("hold funds");
  }

  default void reject(Payment p) {
    throw illegal("reject");
  }

  default void submit(Payment p) {
    throw illegal("submit");
  }

  default void complete(Payment p) {
    throw illegal("complete");
  }

  default void fail(Payment p) {
    throw illegal("fail");
  }

  default void markUnknown(Payment p) {
    throw illegal("mark unknown");
  }

  default void refund(Payment p) {
    throw illegal("refund");
  }

  private IllegalStateException illegal(String action) {
    return new IllegalStateException("Cannot " + action + " in " + getClass().getSimpleName());
  }
}
