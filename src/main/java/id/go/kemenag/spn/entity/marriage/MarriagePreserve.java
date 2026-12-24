package id.go.kemenag.spn.entity.marriage;

import id.go.kemenag.spn.constant.ApplicationConstant;
import id.go.kemenag.spn.constant.MarriageConstant;
import id.go.kemenag.spn.entity.base.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.ZonedDateTime;
import java.util.UUID;

@Data
@EqualsAndHashCode(callSuper = false)
@Entity
@Table(name = "marriage_preserve")
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MarriagePreserve extends BaseEntity {

    public enum Status {
        PENDING_VISIT,
        APPROVED,
        COMPLETED,
        EXPIRED,
        REJECTED
    }

    @Id
    @UuidGenerator(style = UuidGenerator.Style.AUTO)
    private UUID id;

    @Column(unique = true, columnDefinition = "TEXT")
    private String preserveCode;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String brideName;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String brideIdentityId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String groomName;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String groomIdentityId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String brideSubDistrictCode;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String groomSubDistrictCode;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String firstVillageCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "TEXT")
    private MarriageConstant.LocationType locationType;

    @Column(columnDefinition = "TEXT")
    private String telegramContact;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private Status status = Status.PENDING_VISIT;

    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "TEXT")
    @Builder.Default
    private ApplicationConstant.ProcessMode processMode = ApplicationConstant.ProcessMode.WORKFLOW;

    @Column(columnDefinition = "TEXT")
    private String tempUsername;

    @Column(columnDefinition = "TEXT")
    private String tempPasswordHash;

    @Column
    private ZonedDateTime credentialsExpiresAt;

    @Column(columnDefinition = "TEXT")
    private String approvedBy;

    @Column
    private ZonedDateTime approvedAt;

    @Column
    private UUID applicationId;
}
