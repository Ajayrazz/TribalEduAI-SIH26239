package in.tribaleduai.api.notification.internal;

import in.tribaleduai.api.notification.EmailMessage;
import in.tribaleduai.api.shared.config.AppProperties;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

@Component
class SmtpEmailSender implements EmailSender {

    private final JavaMailSender mail;
    private final String from;

    SmtpEmailSender(JavaMailSender mail, AppProperties props) {
        this.mail = mail;
        this.from = props.mail().from();
    }

    @Override
    public void send(EmailMessage message) {
        try {
            MimeMessage mime = mail.createMimeMessage();
            MimeMessageHelper h = new MimeMessageHelper(mime, false, StandardCharsets.UTF_8.name());
            h.setFrom(from);
            h.setTo(message.to());
            h.setSubject(message.subject());
            h.setText(message.body(), false);
            mime.setHeader("X-TribalEduAI-Template", message.templateCode());
            mail.send(mime);
        } catch (MessagingException e) {
            throw new IllegalStateException("could not build email", e);
        }
    }
}
