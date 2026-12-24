package id.go.kemenag.spn.repository.marriage;

import id.go.kemenag.spn.entity.marriage.MarriageAttachment;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MarriageAttachmentRepository extends CrudRepository<MarriageAttachment, UUID> {

    List<MarriageAttachment> findAllByApplicationIdAndDeletedFalseOrderByCreatedAtAsc(UUID applicationId);

    Optional<MarriageAttachment> findByIdAndDeletedFalse(UUID id);
}
