package com.approval.dto;

public class ApprovalRequest {
    private String processId;
    private String approverId;
    private String approverName;
    private String comment;

    public String getProcessId() { return processId; }
    public void setProcessId(String processId) { this.processId = processId; }
    public String getApproverId() { return approverId; }
    public void setApproverId(String approverId) { this.approverId = approverId; }
    public String getApproverName() { return approverName; }
    public void setApproverName(String approverName) { this.approverName = approverName; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
}
