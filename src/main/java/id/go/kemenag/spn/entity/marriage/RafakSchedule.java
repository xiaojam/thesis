package id.go.kemenag.spn.entity.marriage;

import id.go.kemenag.spn.constant.MarriageConstant;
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
@Table(name = "rafak_schedule")
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RafakSchedule extends BaseEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.AUTO)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id", nullable = false, unique = true)
    private Application application;

    @Column(nullable = false)
    private ZonedDateTime rafakDatetime;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String rafakLocation;

    @Column(columnDefinition = "TEXT")
    private String rafakNotes;

    @Column(columnDefinition = "TEXT")
    private String scheduledBy;

    @Column(columnDefinition = "TEXT")
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private MarriageConstant.EventProgressStatus status = MarriageConstant.EventProgressStatus.SCHEDULED;
}
