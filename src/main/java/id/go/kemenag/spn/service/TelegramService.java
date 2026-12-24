package id.go.kemenag.spn.service;

public interface TelegramService {

    boolean sendRegistrationCredentials(
        String chatIdOrContact,
        String brideName,
        String groomName,
        String registrationUrl,
        String username,
        String password,
        String expiresAtText
    );

    boolean sendRafakSchedule(
        String chatIdOrContact,
        String brideName,
        String groomName,
        String rafakDatetimeText,
        String rafakLocation,
        String rafakNotes
    );
}
