package id.go.kemenag.spn.entity.marriage;

import id.go.kemenag.spn.entity.Application;
import id.go.kemenag.spn.entity.base.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.ZonedDateTime;
import java.util.UUID;

@Data
@EqualsAndHashCode(callSuper = false)
@Entity
@Table(name = "parent_consent")
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ParentConsent extends BaseEntity {

    public enum Status {
        PENDING_PARENT_VISIT,
        APPROVED,
        REJECTED
    }

    @Id
    @UuidGenerator(style = UuidGenerator.Style.AUTO)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id", nullable = false)
    private Application application;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String party;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String childName;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String childIdentityId;

    @Column(nullable = false)
    private Integer childAge;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String parentName;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String villageCode;

    @Column(columnDefinition = "TEXT")
    private String villageName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private Status status = Status.PENDING_PARENT_VISIT;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(columnDefinition = "TEXT")
    private String approvedBy;

    @Column
    private ZonedDateTime approvedAt;
}
