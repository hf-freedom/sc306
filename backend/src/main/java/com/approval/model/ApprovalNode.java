package com.approval.model;

import com.approval.enums.ApprovalStatus;
import com.approval.enums.NodeType;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ApprovalNode {
    private String nodeId;
    private String nodeName;
    private NodeType nodeType;
    private Integer nodeOrder;
    private List<String> approverIds;
    private List<String> approvedApproverIds = new ArrayList<>();
    private ApprovalStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime approvedAt;
    private Long timeoutMinutes;
    private LocalDateTime timeoutAt;
    private Boolean allowWithdraw;
    private String rejectTargetNodeId;

    public ApprovalNode() {
        this.nodeId = UUID.randomUUID().toString();
        this.createdAt = LocalDateTime.now();
        this.status = ApprovalStatus.PENDING;
        this.allowWithdraw = true;
    }

    public String getNodeId() { return nodeId; }
    public void setNodeId(String nodeId) { this.nodeId = nodeId; }
    public String getNodeName() { return nodeName; }
    public void setNodeName(String nodeName) { this.nodeName = nodeName; }
    public NodeType getNodeType() { return nodeType; }
    public void setNodeType(NodeType nodeType) { this.nodeType = nodeType; }
    public Integer getNodeOrder() { return nodeOrder; }
    public void setNodeOrder(Integer nodeOrder) { this.nodeOrder = nodeOrder; }
    public List<String> getApproverIds() { return approverIds; }
    public void setApproverIds(List<String> approverIds) { this.approverIds = approverIds; }
    public List<String> getApprovedApproverIds() { return approvedApproverIds; }
    public void setApprovedApproverIds(List<String> approvedApproverIds) { this.approvedApproverIds = approvedApproverIds; }
    public ApprovalStatus getStatus() { return status; }
    public void setStatus(ApprovalStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getApprovedAt() { return approvedAt; }
    public void setApprovedAt(LocalDateTime approvedAt) { this.approvedAt = approvedAt; }
    public Long getTimeoutMinutes() { return timeoutMinutes; }
    public void setTimeoutMinutes(Long timeoutMinutes) { this.timeoutMinutes = timeoutMinutes; }
    public LocalDateTime getTimeoutAt() { return timeoutAt; }
    public void setTimeoutAt(LocalDateTime timeoutAt) { this.timeoutAt = timeoutAt; }
    public Boolean getAllowWithdraw() { return allowWithdraw; }
    public void setAllowWithdraw(Boolean allowWithdraw) { this.allowWithdraw = allowWithdraw; }
    public String getRejectTargetNodeId() { return rejectTargetNodeId; }
    public void setRejectTargetNodeId(String rejectTargetNodeId) { this.rejectTargetNodeId = rejectTargetNodeId; }
}
