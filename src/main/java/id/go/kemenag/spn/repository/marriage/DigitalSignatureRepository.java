package id.go.kemenag.spn.repository.marriage;

import id.go.kemenag.spn.entity.marriage.DigitalSignature;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DigitalSignatureRepository extends JpaRepository<DigitalSignature, UUID> {

    List<DigitalSignature> findAllByApplicationIdAndDeletedFalseOrderBySignedAtAsc(UUID applicationId);
}
