package in.tribaleduai.api.notification;

/** A rendered email. Bodies must not contain secrets other than the one-time code they exist to deliver, nor unnecessary PII. */
public record EmailMessage(String to, String subject, String body, String templateCode) {}
