package com.approval.model;

import com.approval.enums.ApprovalStatus;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

public class ApprovalTrajectory {
    private String trajectoryId;
    private String processId;
    private String nodeId;
    private String nodeName;
    private String approverId;
    private String approverName;
    private ApprovalStatus action;
    private String comment;
    private LocalDateTime actionTime;
    private Map<String, Object> formDataSnapshot;

    public ApprovalTrajectory() {
        this.trajectoryId = UUID.randomUUID().toString();
    }

    public String getTrajectoryId() { return trajectoryId; }
    public void setTrajectoryId(String trajectoryId) { this.trajectoryId = trajectoryId; }
    public String getProcessId() { return processId; }
    public void setProcessId(String processId) { this.processId = processId; }
    public String getNodeId() { return nodeId; }
    public void setNodeId(String nodeId) { this.nodeId = nodeId; }
    public String getNodeName() { return nodeName; }
    public void setNodeName(String nodeName) { this.nodeName = nodeName; }
    public String getApproverId() { return approverId; }
    public void setApproverId(String approverId) { this.approverId = approverId; }
    public String getApproverName() { return approverName; }
    public void setApproverName(String approverName) { this.approverName = approverName; }
    public ApprovalStatus getAction() { return action; }
    public void setAction(ApprovalStatus action) { this.action = action; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public LocalDateTime getActionTime() { return actionTime; }
    public void setActionTime(LocalDateTime actionTime) { this.actionTime = actionTime; }
    public Map<String, Object> getFormDataSnapshot() { return formDataSnapshot; }
    public void setFormDataSnapshot(Map<String, Object> formDataSnapshot) { this.formDataSnapshot = formDataSnapshot; }
}
