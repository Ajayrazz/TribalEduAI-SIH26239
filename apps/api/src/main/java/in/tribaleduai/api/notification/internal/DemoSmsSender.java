package in.tribaleduai.api.notification.internal;

import in.tribaleduai.api.notification.SmsSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** DEMO stub: records that an SMS would have been sent. Nothing is delivered; the number is not logged. */
@Component
class DemoSmsSender implements SmsSender {

    private static final Logger log = LoggerFactory.getLogger(DemoSmsSender.class);

    @Override
    public boolean send(String mobileE164, String text) {
        log.info("[DEMO SMS - NOT DELIVERED] {} chars to a masked number", text == null ? 0 : text.length());
        return false;
    }

    @Override
    public boolean isRealProvider() {
        return false;
    }
}
