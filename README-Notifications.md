# PayLink Notifications module

## What it contains

- **Command pattern:** `SendNotificationCommand` encapsulates one delivery operation; `NotificationCommandInvoker` invokes it.
- **Observer pattern:** `PaymentNotificationObserver` listens for payment-completed and payment-failed Spring events.
- **Persistence:** `Notification` is stored in PostgreSQL through Spring Data JPA.
- **Retries:** delivery is attempted up to four times. The final state is `SENT` or `UNDELIVERED`.
- **REST API:** create a notification and retrieve it by ID.

## Package

All Java files use the required root package:

`com.paylink.paylink.Notifications`

The capital `N` is intentional and matches the existing project folder.

## Add to the project

Copy the contents of this ZIP into the PayLink project root, preserving the folder structure. The existing `package-info.java` can remain.

No `pom.xml` changes are required for the dependencies currently shown in the project.

## API examples

Create:

`POST /api/notifications`

```json
{
  "recipient": "customer@example.com",
  "message": "Your payment was completed",
  "channel": "EMAIL"
}
```

Retrieve:

`GET /api/notifications/{id}`

Supported channels: `EMAIL`, `SMS`, `PUSH`.

## Payment events

After the payment transaction commits, another module can publish either event using Spring's `ApplicationEventPublisher`:

- `PaymentCompletedEvent(paymentId, recipient, message, channel)`
- `PaymentFailedEvent(paymentId, recipient, message, channel)`

The payment module should publish the event inside its transaction. The notification observer handles it after commit.

## Important integration note

`LoggingNotificationProvider` is a development placeholder. It logs the notification; it does not send real SMS, email, or push messages. Replace it with a real provider integration when credentials and provider requirements are available.

The observer expects the payment module to publish the supplied event types. It does not modify the payment module automatically.
