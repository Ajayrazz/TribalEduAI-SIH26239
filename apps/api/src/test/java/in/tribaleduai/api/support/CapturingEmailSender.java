package in.tribaleduai.api.support;

import in.tribaleduai.api.notification.EmailMessage;
import in.tribaleduai.api.notification.internal.EmailSender;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Captures outgoing emails in tests so OTP codes can be read like a real user would. */
public class CapturingEmailSender implements EmailSender {

    private final List<EmailMessage> sent = new CopyOnWriteArrayList<>();
    private static final Pattern CODE = Pattern.compile("\\b(\\d{6})\\b");

    @Override
    public void send(EmailMessage message) {
        sent.add(message);
    }

    public List<EmailMessage> to(String email) {
        return sent.stream().filter(m -> m.to().equalsIgnoreCase(email)).toList();
    }

    public Optional<EmailMessage> last(String email) {
        List<EmailMessage> l = to(email);
        return l.isEmpty() ? Optional.empty() : Optional.of(l.get(l.size() - 1));
    }

    public String lastCode(String email) {
        EmailMessage m = last(email).orElseThrow(() -> new AssertionError("no email to " + email));
        Matcher matcher = CODE.matcher(m.body());
        if (!matcher.find()) {
            throw new AssertionError("no code in email " + m.templateCode());
        }
        return matcher.group(1);
    }

    @TestConfiguration(proxyBeanMethods = false)
    public static class Config {
        @Bean
        @Primary
        CapturingEmailSender capturingEmailSender() {
            return new CapturingEmailSender();
        }
    }
}
