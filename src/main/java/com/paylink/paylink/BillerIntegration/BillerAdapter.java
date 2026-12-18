package com.paylink.paylink.BillerIntegration;

import com.paylink.paylink.BillerIntegration.SubmissionResult.Status;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public abstract class BillerAdapter {

  public abstract String getBillerCode();

  // Anything that is not a clear COMPLETED or FAILED answer stays UNKNOWN (never refund by
  // guessing).
  protected SubmissionResult sendStatusQuery(HttpClient client, HttpRequest request) {
    try {
      HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
      String body = response.body() == null ? "" : response.body().toUpperCase();
      if (response.statusCode() == 200) {
        if (body.contains("COMPLETED")) {
          return new SubmissionResult(Status.COMPLETED, response.body());
        }
        if (body.contains("FAILED")) {
          return new SubmissionResult(Status.FAILED, response.body());
        }
      }
      return new SubmissionResult(Status.UNKNOWN, null);
    } catch (IOException | InterruptedException e) {
      if (e instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      return new SubmissionResult(Status.UNKNOWN, null);
    }
  }
}
