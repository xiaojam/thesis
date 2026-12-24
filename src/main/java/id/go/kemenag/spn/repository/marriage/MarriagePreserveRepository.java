package id.go.kemenag.spn.repository.marriage;

import id.go.kemenag.spn.entity.marriage.MarriagePreserve;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MarriagePreserveRepository extends CrudRepository<MarriagePreserve, UUID> {

    long countByFirstVillageCodeAndCreatedAtAfterAndDeletedFalse(String firstVillageCode, ZonedDateTime after);

    Page<MarriagePreserve> findAllByFirstVillageCodeAndDeletedFalseOrderByCreatedAtDesc(
        String firstVillageCode,
        Pageable pageable
    );

    Optional<MarriagePreserve> findByIdAndDeletedFalse(UUID id);

    Optional<MarriagePreserve> findFirstByTempUsernameAndDeletedFalseOrderByCreatedAtDesc(String tempUsername);

    List<MarriagePreserve> findAllByDeletedFalseAndStatusAndCredentialsExpiresAtBefore(
        MarriagePreserve.Status status,
        ZonedDateTime before
    );
}
