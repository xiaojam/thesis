package id.go.kemenag.spn.repository.marriage;

import id.go.kemenag.spn.entity.marriage.ParentConsent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ParentConsentRepository extends JpaRepository<ParentConsent, UUID> {

    Page<ParentConsent> findAllByVillageCodeAndDeletedFalseOrderByCreatedAtDesc(String villageCode, Pageable pageable);

    List<ParentConsent> findAllByApplicationIdAndDeletedFalseOrderByCreatedAtAsc(UUID applicationId);

    Optional<ParentConsent> findByIdAndDeletedFalse(UUID id);
}
