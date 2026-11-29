package in.tribaleduai.api.notification;

/** Localised email templates (resources/i18n/notifications_{en,hi}.properties). */
public enum EmailTemplate {
    EMAIL_VERIFICATION_OTP("otp.verify"),
    PASSWORD_RESET_OTP("otp.reset"),
    ACCOUNT_SETUP_OTP("account.setup"),
    ACCOUNT_ALREADY_EXISTS("account.exists");

    private final String key;

    EmailTemplate(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }
}
