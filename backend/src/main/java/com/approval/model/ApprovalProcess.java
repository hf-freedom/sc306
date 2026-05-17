package com.approval.model;

import com.approval.enums.ApprovalStatus;
import com.approval.enums.RejectStrategy;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ApprovalProcess {
    private String processId;
    private String processName;
    private String initiatorId;
    private String initiatorName;
    private Map<String, Object> formData;
    private List<ApprovalNode> nodes;
    private Integer currentNodeIndex;
    private ApprovalStatus status;
    private RejectStrategy rejectStrategy;
    private List<ApprovalTrajectory> trajectories;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime completedAt;

    public ApprovalProcess() {
        this.processId = UUID.randomUUID().toString();
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.status = ApprovalStatus.PENDING;
        this.currentNodeIndex = 0;
        this.trajectories = new ArrayList<>();
        this.formData = new HashMap<>();
    }

    public String getProcessId() { return processId; }
    public void setProcessId(String processId) { this.processId = processId; }
    public String getProcessName() { return processName; }
    public void setProcessName(String processName) { this.processName = processName; }
    public String getInitiatorId() { return initiatorId; }
    public void setInitiatorId(String initiatorId) { this.initiatorId = initiatorId; }
    public String getInitiatorName() { return initiatorName; }
    public void setInitiatorName(String initiatorName) { this.initiatorName = initiatorName; }
    public Map<String, Object> getFormData() { return formData; }
    public void setFormData(Map<String, Object> formData) { this.formData = formData; }
    public List<ApprovalNode> getNodes() { return nodes; }
    public void setNodes(List<ApprovalNode> nodes) { this.nodes = nodes; }
    public Integer getCurrentNodeIndex() { return currentNodeIndex; }
    public void setCurrentNodeIndex(Integer currentNodeIndex) { this.currentNodeIndex = currentNodeIndex; }
    public ApprovalStatus getStatus() { return status; }
    public void setStatus(ApprovalStatus status) { this.status = status; }
    public RejectStrategy getRejectStrategy() { return rejectStrategy; }
    public void setRejectStrategy(RejectStrategy rejectStrategy) { this.rejectStrategy = rejectStrategy; }
    public List<ApprovalTrajectory> getTrajectories() { return trajectories; }
    public void setTrajectories(List<ApprovalTrajectory> trajectories) { this.trajectories = trajectories; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
}
