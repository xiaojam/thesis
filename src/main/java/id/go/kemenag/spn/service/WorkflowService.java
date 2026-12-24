package id.go.kemenag.spn.service;

import id.go.kemenag.spn.constant.ApplicationConstant;
import id.go.kemenag.spn.entity.ApplicationHandler;
import id.go.kemenag.spn.entity.marriage.Marriage;

import java.util.UUID;

public interface WorkflowService {

    UUID invokeMarriageProcess(boolean cancelled, Marriage marriage, boolean isMuslim);

    void completeUserTask(UUID processId, ApplicationConstant.ApprovedStatus approvedStatus, ApplicationHandler handler);
}
