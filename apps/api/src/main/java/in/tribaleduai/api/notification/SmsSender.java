package in.tribaleduai.api.notification;

/**
 * Provider-independent SMS interface (team decision 2026-11-28). Only a DEMO stub exists until an authorised provider and
 * credentials are available; simulated delivery must never be presented as a real SMS.
 */
public interface SmsSender {

    /** @return true only if a real provider accepted the message; the DEMO stub always returns false. */
    boolean send(String mobileE164, String text);

    boolean isRealProvider();
}
