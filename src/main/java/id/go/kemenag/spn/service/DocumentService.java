package id.go.kemenag.spn.service;

import id.go.kemenag.spn.config.custom.CustomUserDetails;
import id.go.kemenag.spn.constant.DocumentConstant;
import id.go.kemenag.spn.entity.document.DocumentConfig;
import id.go.kemenag.spn.entity.marriage.Marriage;

public interface DocumentService {

    byte[] downloadMarriageDocument(
        Marriage marriage,
        CustomUserDetails user,
        DocumentConstant.BundleMarriageType bundleMarriageType
    );

    byte[] redownloadMarriageDocument(Marriage marriage);

    default String previewMarriageDocumentHtml(Marriage marriage) {
        return "<html><body><p>Preview tidak tersedia.</p></body></html>";
    }

    DocumentConfig findByWorkplaceIdAndServiceType(String workplaceId, DocumentConstant.ServiceType serviceType);
}
