package id.go.kemenag.spn.service.impl;

import id.go.kemenag.spn.service.TelegramService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Slf4j
@Service
public class TelegramServiceImpl implements TelegramService {

    @Value("${telegram.bot-token:}")
    private String botToken;

    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public boolean sendRegistrationCredentials(
        String chatIdOrContact,
        String brideName,
        String groomName,
        String registrationUrl,
        String username,
        String password,
        String expiresAtText
    ) {
        if (botToken == null || botToken.isBlank() || chatIdOrContact == null || chatIdOrContact.isBlank()) {
            log.info("Telegram bot-token or contact not configured; skipping Telegram send for {}", chatIdOrContact);
            return false;
        }

        String text = String.format(
            "Pendaftaran Awal Nikah Disetujui!%n" +
            "Pasangan: %s & %s%n%n" +
            "Link Pendaftaran: %s%n" +
            "Username: %s%n" +
            "Password: %s%n" +
            "Berlaku hingga: %s (7 hari)",
            brideName, groomName, registrationUrl, username, password, expiresAtText
        );

        try {
            String url = "https://api.telegram.org/bot" + botToken.trim() + "/sendMessage";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(
                Map.of("chat_id", chatIdOrContact.trim(), "text", text),
                headers
            );
            restTemplate.postForObject(url, entity, String.class);
            log.info("Sent Telegram notification to {}", chatIdOrContact);
            return true;
        } catch (Exception e) {
            log.warn("Failed to send Telegram message to {}: {}", chatIdOrContact, e.getMessage());
            return false;
        }
    }

    @Override
    public boolean sendRafakSchedule(
        String chatIdOrContact,
        String brideName,
        String groomName,
        String rafakDatetimeText,
        String rafakLocation,
        String rafakNotes
    ) {
        if (botToken == null || botToken.isBlank() || chatIdOrContact == null || chatIdOrContact.isBlank()) {
            log.info("Telegram bot-token or contact not configured; skipping Rafak notification for {}", chatIdOrContact);
            return false;
        }

        String text = String.format(
            "Jadwal Pemeriksaan Nikah (Rafak) Telah Ditetapkan!%n" +
            "Pasangan: %s & %s%n%n" +
            "Waktu Rafak: %s%n" +
            "Lokasi: %s%n" +
            "Catatan: %s",
            brideName,
            groomName,
            rafakDatetimeText,
            rafakLocation,
            (rafakNotes != null && !rafakNotes.isBlank()) ? rafakNotes : "-"
        );

        try {
            String url = "https://api.telegram.org/bot" + botToken.trim() + "/sendMessage";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(
                Map.of("chat_id", chatIdOrContact.trim(), "text", text),
                headers
            );
            restTemplate.postForObject(url, entity, String.class);
            log.info("Sent Rafak schedule Telegram notification to {}", chatIdOrContact);
            return true;
        } catch (Exception e) {
            log.warn("Failed to send Rafak Telegram message to {}: {}", chatIdOrContact, e.getMessage());
            return false;
        }
    }
}
