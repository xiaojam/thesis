package id.go.kemenag.spn.service.marriage;

import id.go.kemenag.spn.dto.base.PageResponse;
import id.go.kemenag.spn.dto.preserve.*;

import java.util.UUID;

public interface MarriagePreserveService {

    PreserveCreateResponse createPreserve(PreserveCreateRequest request);

    PageResponse<PreserveItemResponse> listPreservesForCurrentHandler(int page, int size);

    PreserveApproveResponse approvePreserve(UUID preserveId, PreserveApproveRequest request);

    PreserveLoginResponse loginPreserve(PreserveLoginRequest request);

    String validateAndMarkCompleted(UUID preserveId, UUID applicationId);

    default String findPreserveCodeById(UUID preserveId) {
        return null;
    }
}
