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
@Table(name = "digital_signature")
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DigitalSignature extends BaseEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.AUTO)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id", nullable = false)
    private Application application;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String signerName;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String signerRole;

    @Column(columnDefinition = "TEXT")
    private String signerIdentifier;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String signatureData;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String consentText;

    @Column(columnDefinition = "TEXT")
    private String documentHash;

    @Column(nullable = false)
    @Builder.Default
    private ZonedDateTime signedAt = ZonedDateTime.now();
}
