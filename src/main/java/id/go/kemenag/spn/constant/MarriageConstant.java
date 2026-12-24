package id.go.kemenag.spn.constant;

public class MarriageConstant {

    public MarriageConstant() throws Exception {
        throw new Exception("Utility");
    }

    public enum MaritalStatus {
        DIVORCE,
        MARRIED,
        SINGLE,
        WIDOWED,
    }

    public enum Gender {
        MALE,
        FEMALE
    }

    // Wali Nikah
    public enum GuardianStatus {
        NASAB,
        HAKIM,
    }

    // Alasan Jadi Wali
    public enum GuardianReason {
        DIED,
        UNKNOWN,
        NONE,
    }

    public enum Religion {
        ISLAM,
        CATHOLIC,
        CHRISTIAN,
        BUDDHA,
        HINDU,
        KONG_HU_CHU,
        BELIEVE,
    }

    public enum LocationType {
        BRIDE_HOME,
        GROOM_HOME,
        BRIDE_KUA,
        GROOM_KUA,
        OTHER
    }

    public enum PaymentStatus {
        NOT_REQUIRED,
        PENDING_UPLOAD,
        PENDING_VERIFICATION,
        APPROVED,
        REJECTED
    }

    public enum EventProgressStatus {
        NOT_SCHEDULED,
        SCHEDULED,
        ON_PROGRESS,
        DONE,
        CANCELLED
    }

    public enum GuardianType {
        FATHER,
        GRANDFATHER,
        BROTHER,
        UNCLE,
        JUDGE,
    }
}
