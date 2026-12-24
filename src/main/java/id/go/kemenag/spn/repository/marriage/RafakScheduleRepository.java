package id.go.kemenag.spn.repository.marriage;

import id.go.kemenag.spn.constant.MarriageConstant;
import id.go.kemenag.spn.entity.marriage.RafakSchedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RafakScheduleRepository extends JpaRepository<RafakSchedule, UUID> {

    Optional<RafakSchedule> findFirstByApplicationIdAndDeletedFalse(UUID applicationId);

    List<RafakSchedule> findAllByDeletedFalseAndStatusIn(List<MarriageConstant.EventProgressStatus> statuses);
}
