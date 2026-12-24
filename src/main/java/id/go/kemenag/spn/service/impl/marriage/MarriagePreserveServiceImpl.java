package id.go.kemenag.spn.service.impl.marriage;

import id.go.kemenag.spn.constant.ApplicationConstant;
import id.go.kemenag.spn.constant.MarriageConstant;
import id.go.kemenag.spn.dto.base.PageResponse;
import id.go.kemenag.spn.dto.preserve.*;
import id.go.kemenag.spn.entity.marriage.MarriagePreserve;
import id.go.kemenag.spn.exception.BusinessErrorException;
import id.go.kemenag.spn.repository.marriage.MarriagePreserveRepository;
import id.go.kemenag.spn.service.AuthService;
import id.go.kemenag.spn.service.TelegramService;
import id.go.kemenag.spn.service.marriage.MarriagePreserveService;
import id.go.kemenag.spn.service.master.MasterService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class MarriagePreserveServiceImpl implements MarriagePreserveService {

    private static final int MAX_PRESERVE_PER_5_MIN = 2;
    private static final int CREDENTIAL_VALID_DAYS = 7;
    private static final String PASSWORD_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    @Autowired
    private MarriagePreserveRepository preserveRepository;

    @Autowired
    private MasterService masterService;

    @Autowired
    private AuthService authService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TelegramService telegramService;

    @Value("${telegram.frontend-base-url:http://localhost:15173}")
    private String frontendBaseUrl;

    @Override
    public PreserveCreateResponse createPreserve(PreserveCreateRequest request) {
        String firstVillageCode = resolveFirstVillageCode(request);

        ZonedDateTime fiveMinutesAgo = ZonedDateTime.now().minusMinutes(5);
        long recentCount = this.preserveRepository.countByFirstVillageCodeAndCreatedAtAfterAndDeletedFalse(
            firstVillageCode,
            fiveMinutesAgo
        );
        if (recentCount >= MAX_PRESERVE_PER_5_MIN) {
            throw new BusinessErrorException(
                HttpStatus.TOO_MANY_REQUESTS,
                "Batas antrean pre-entry desa ini tercapai (maksimal 2 pengajuan per 5 menit). Silakan coba lagi beberapa menit lagi."
            );
        }

        String preserveCode = "PRV-" + generateRandomPassword(6);

        MarriagePreserve preserve = MarriagePreserve.builder()
            .preserveCode(preserveCode)
            .brideName(request.getBrideName())
            .brideIdentityId(request.getBrideIdentityId())
            .groomName(request.getGroomName())
            .groomIdentityId(request.getGroomIdentityId())
            .brideSubDistrictCode(request.getBrideSubDistrictCode())
            .groomSubDistrictCode(request.getGroomSubDistrictCode())
            .firstVillageCode(firstVillageCode)
            .locationType(request.getLocationType())
            .telegramContact(request.getTelegramContact())
            .status(MarriagePreserve.Status.PENDING_VISIT)
            .build();

        MarriagePreserve saved = this.preserveRepository.save(preserve);

        var village = this.masterService.findByGroupNameAndCode("WILAYAH", firstVillageCode);
        String villageName = village != null ? village.getName() : firstVillageCode;
        String villageAddress = village != null && village.getAddress() != null
            ? village.getAddress()
            : "Balai Desa " + villageName;
        Double lat = village != null ? village.getLatitude() : null;
        Double lng = village != null ? village.getLongitude() : null;

        return PreserveCreateResponse.builder()
            .preserveId(saved.getId())
            .preserveCode(saved.getPreserveCode())
            .status(saved.getStatus().name())
            .firstVillageCode(firstVillageCode)
            .villageName(villageName)
            .villageAddress(villageAddress)
            .latitude(lat)
            .longitude(lng)
            .message("Pre-entry berhasil! Silakan datang langsung ke Balai Desa berikut untuk verifikasi & persetujuan petugas.")
            .build();
    }

    @Override
    public PageResponse<PreserveItemResponse> listPreservesForCurrentHandler(int page, int size) {
        var user = this.authService.getCurrentUser();
        if (user == null) {
            throw new BusinessErrorException(HttpStatus.FORBIDDEN, "Anda tidak memiliki akses.");
        }

        Page<MarriagePreserve> result = this.preserveRepository
            .findAllByFirstVillageCodeAndDeletedFalseOrderByCreatedAtDesc(
                user.getWorkplaceCode(),
                PageRequest.of(Math.max(0, page), Math.max(1, size))
            );

        List<PreserveItemResponse> content = result.getContent().stream()
            .map(p -> PreserveItemResponse.builder()
                .preserveId(p.getId())
                .preserveCode(p.getPreserveCode())
                .brideName(p.getBrideName())
                .brideIdentityId(p.getBrideIdentityId())
                .groomName(p.getGroomName())
                .groomIdentityId(p.getGroomIdentityId())
                .firstVillageCode(p.getFirstVillageCode())
                .locationType(p.getLocationType().name())
                .telegramContact(p.getTelegramContact())
                .status(p.getStatus().name())
                .processMode(p.getProcessMode())
                .tempUsername(p.getTempUsername())
                .credentialsExpiresAt(p.getCredentialsExpiresAt())
                .createdAt(p.getCreatedAt())
                .build())
            .toList();

        return PageResponse.<PreserveItemResponse>builder()
            .content(content)
            .page(result.getNumber())
            .size(result.getSize())
            .totalElements(result.getTotalElements())
            .totalPages(result.getTotalPages())
            .build();
    }

    @Override
    public PreserveApproveResponse approvePreserve(UUID preserveId, PreserveApproveRequest request) {
        var user = this.authService.getCurrentUser();
        if (user == null) {
            throw new BusinessErrorException(HttpStatus.FORBIDDEN, "Anda tidak memiliki akses.");
        }

        MarriagePreserve preserve = this.preserveRepository.findByIdAndDeletedFalse(preserveId)
            .orElseThrow(() -> new BusinessErrorException(HttpStatus.NOT_FOUND, "Data pre-entry tidak ditemukan."));

        if (!preserve.getFirstVillageCode().equals(user.getWorkplaceCode())) {
            throw new BusinessErrorException(HttpStatus.FORBIDDEN, "Anda bukan petugas desa tujuan verifikasi awal.");
        }

        if (!request.isApprove()) {
            preserve.setStatus(MarriagePreserve.Status.REJECTED);
            preserve.setApprovedBy(user.getUsername());
            preserve.setApprovedAt(ZonedDateTime.now());
            this.preserveRepository.save(preserve);
            return PreserveApproveResponse.builder()
                .preserveId(preserve.getId())
                .status(preserve.getStatus().name())
                .build();
        }

        ApplicationConstant.ProcessMode mode = request.getProcessMode() != null
            ? request.getProcessMode()
            : ApplicationConstant.ProcessMode.WORKFLOW;

        String tempUsername = "catin-" + preserve.getId().toString().substring(0, 6);
        String rawPassword = generateRandomPassword(8);
        ZonedDateTime expiresAt = ZonedDateTime.now().plusDays(CREDENTIAL_VALID_DAYS);

        preserve.setStatus(MarriagePreserve.Status.APPROVED);
        preserve.setProcessMode(mode);
        preserve.setTempUsername(tempUsername);
        preserve.setTempPasswordHash(this.passwordEncoder.encode(rawPassword));
        preserve.setCredentialsExpiresAt(expiresAt);
        preserve.setApprovedBy(user.getUsername());
        preserve.setApprovedAt(ZonedDateTime.now());
        this.preserveRepository.save(preserve);

        String registrationUrl = frontendBaseUrl + "/daftar?preserveId=" + preserve.getId();
        String expiresText = expiresAt.format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"));
        boolean telegramSent = this.telegramService.sendRegistrationCredentials(
            preserve.getTelegramContact(),
            preserve.getBrideName(),
            preserve.getGroomName(),
            registrationUrl,
            tempUsername,
            rawPassword,
            expiresText
        );

        return PreserveApproveResponse.builder()
            .preserveId(preserve.getId())
            .status(preserve.getStatus().name())
            .processMode(mode)
            .tempUsername(tempUsername)
            .tempPassword(rawPassword)
            .credentialsExpiresAt(expiresAt)
            .registrationUrl(registrationUrl)
            .telegramSent(telegramSent)
            .build();
    }

    @Override
    public PreserveLoginResponse loginPreserve(PreserveLoginRequest request) {
        MarriagePreserve preserve = this.preserveRepository
            .findFirstByTempUsernameAndDeletedFalseOrderByCreatedAtDesc(request.getUsername().trim())
            .orElseThrow(() -> new BusinessErrorException(HttpStatus.UNAUTHORIZED, "Username atau password pendaftaran tidak valid."));

        if (preserve.getTempPasswordHash() == null || !this.passwordEncoder.matches(request.getPassword(), preserve.getTempPasswordHash())) {
            throw new BusinessErrorException(HttpStatus.UNAUTHORIZED, "Username atau password pendaftaran tidak valid.");
        }

        if (MarriagePreserve.Status.COMPLETED.equals(preserve.getStatus())) {
            throw new BusinessErrorException(HttpStatus.BAD_REQUEST, "Pre-entry ini sudah digunakan untuk pendaftaran nikah.");
        }

        if (!MarriagePreserve.Status.APPROVED.equals(preserve.getStatus())) {
            throw new BusinessErrorException(HttpStatus.FORBIDDEN, "Pre-entry belum disetujui atau sudah kadaluarsa.");
        }

        if (preserve.getCredentialsExpiresAt() == null || ZonedDateTime.now().isAfter(preserve.getCredentialsExpiresAt())) {
            preserve.setStatus(MarriagePreserve.Status.EXPIRED);
            this.preserveRepository.save(preserve);
            throw new BusinessErrorException(
                HttpStatus.UNAUTHORIZED,
                "Kredensial pendaftaran sudah kadaluarsa (> 7 hari). Silakan lakukan pre-entry (preserve) ulang."
            );
        }

        return PreserveLoginResponse.builder()
            .preserveId(preserve.getId())
            .preserveCode(preserve.getPreserveCode())
            .processMode(preserve.getProcessMode())
            .brideName(preserve.getBrideName())
            .brideIdentityId(preserve.getBrideIdentityId())
            .groomName(preserve.getGroomName())
            .groomIdentityId(preserve.getGroomIdentityId())
            .brideSubDistrictCode(preserve.getBrideSubDistrictCode())
            .groomSubDistrictCode(preserve.getGroomSubDistrictCode())
            .locationType(preserve.getLocationType().name())
            .expiresAt(preserve.getCredentialsExpiresAt())
            .build();
    }

    @Override
    public String validateAndMarkCompleted(UUID preserveId, UUID applicationId) {
        if (preserveId == null) {
            return null;
        }

        MarriagePreserve preserve = this.preserveRepository.findByIdAndDeletedFalse(preserveId)
            .orElseThrow(() -> new BusinessErrorException(HttpStatus.NOT_FOUND, "Data pre-entry tidak ditemukan."));

        if (preserve.getCredentialsExpiresAt() != null && ZonedDateTime.now().isAfter(preserve.getCredentialsExpiresAt())) {
            preserve.setStatus(MarriagePreserve.Status.EXPIRED);
            this.preserveRepository.save(preserve);
            throw new BusinessErrorException(
                HttpStatus.UNAUTHORIZED,
                "Kredensial pendaftaran sudah kadaluarsa (> 7 hari). Silakan lakukan pre-entry (preserve) ulang."
            );
        }

        preserve.setStatus(MarriagePreserve.Status.COMPLETED);
        preserve.setApplicationId(applicationId);
        this.preserveRepository.save(preserve);
        return preserve.getTelegramContact();
    }

    @Override
    public String findPreserveCodeById(UUID preserveId) {
        if (preserveId == null) return null;
        return this.preserveRepository.findByIdAndDeletedFalse(preserveId)
            .map(MarriagePreserve::getPreserveCode)
            .orElse(null);
    }

    private String resolveFirstVillageCode(PreserveCreateRequest request) {
        if (List.of(MarriageConstant.LocationType.BRIDE_HOME, MarriageConstant.LocationType.BRIDE_KUA)
            .contains(request.getLocationType())) {
            return request.getGroomSubDistrictCode();
        }
        return request.getBrideSubDistrictCode();
    }

    private String generateRandomPassword(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(PASSWORD_CHARS.charAt(RANDOM.nextInt(PASSWORD_CHARS.length())));
        }
        return sb.toString();
    }
}
