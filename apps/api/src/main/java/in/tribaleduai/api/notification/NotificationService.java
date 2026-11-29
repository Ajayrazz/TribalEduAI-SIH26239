package in.tribaleduai.api.notification;

import in.tribaleduai.api.notification.internal.EmailSender;
import in.tribaleduai.api.shared.config.AppProperties;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Public API of the notification module. Phase 2 sends transactional emails directly (after the surrounding DB transaction
 * commits, so no email is sent for a rolled-back action). The durable notification outbox with retries comes in Phase 10.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private final EmailSender sender;
    private final MessageSource messages;
    private final AppProperties props;

    NotificationService(EmailSender sender, MessageSource notificationMessages, AppProperties props) {
        this.sender = sender;
        this.messages = notificationMessages;
        this.props = props;
    }

    /** Renders and sends after commit (or immediately when no transaction is active). Failures are logged, never thrown to the caller. */
    public void sendEmail(String to, EmailTemplate template, String locale, Object... args) {
        Locale loc = "hi".equals(locale) ? Locale.forLanguageTag("hi") : Locale.ENGLISH;
        Object[] all = new Object[args.length + 1];
        System.arraycopy(args, 0, all, 0, args.length);
        all[args.length] = props.mail().webBaseUrl();
        EmailMessage msg = new EmailMessage(to,
                messages.getMessage(template.key() + ".subject", null, loc),
                messages.getMessage(template.key() + ".body", all, loc),
                template.name());
        Runnable send = () -> {
            try {
                sender.send(msg);
            } catch (RuntimeException e) {
                log.warn("Email {} could not be delivered ({})", template, e.getClass().getSimpleName());
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send.run();
                }
            });
        } else {
            send.run();
        }
    }
}
