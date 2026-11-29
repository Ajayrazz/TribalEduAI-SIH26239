package in.tribaleduai.api.notification.internal;

import in.tribaleduai.api.notification.EmailMessage;

/** Transport for emails (SMTP in all environments; Mailpit captures mail locally). Replaceable in tests. */
public interface EmailSender {
    void send(EmailMessage message);
}
