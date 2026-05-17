package com.approval.service;

import com.approval.enums.ApprovalStatus;
import com.approval.model.ApprovalNode;
import com.approval.model.ApprovalProcess;
import com.approval.model.ApprovalTrajectory;
import com.approval.store.InMemoryStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class TimeoutScanService {

    @Autowired
    private InMemoryStore inMemoryStore;

    private final List<Map<String, Object>> timeoutHistory = new ArrayList<>();

    @Scheduled(fixedRate = 10000)
    public void scanTimeoutApprovals() {
        Map<String, ApprovalProcess> allProcesses = inMemoryStore.getAllProcesses();
        LocalDateTime now = LocalDateTime.now();

        for (ApprovalProcess process : allProcesses.values()) {
            if (process.getStatus() != ApprovalStatus.PENDING) {
                continue;
            }

            ApprovalNode currentNode = process.getNodes().get(process.getCurrentNodeIndex());
            if (currentNode.getTimeoutAt() != null && now.isAfter(currentNode.getTimeoutAt())) {
                if (currentNode.getStatus() == ApprovalStatus.PENDING) {
                    handleTimeout(process, currentNode);
                }
            }
        }
    }

    private void handleTimeout(ApprovalProcess process, ApprovalNode node) {
        List<String> approverIds = node.getApproverIds();
        String actionType;
        String actionDesc;

        if (approverIds.size() > 1) {
            node.setStatus(ApprovalStatus.TRANSFERRED);
            actionType = "TRANSFERRED";
            actionDesc = "审批超时自动转办，已转交给其他审批人";
            System.out.println("审批超时自动转办: 流程ID=" + process.getProcessId() + ", 节点=" + node.getNodeName());
        } else {
            node.setStatus(ApprovalStatus.ESCALATED);
            actionType = "ESCALATED";
            actionDesc = "审批超时自动升级，已上报给上级领导";
            System.out.println("审批超时自动升级: 流程ID=" + process.getProcessId() + ", 节点=" + node.getNodeName());
        }

        ApprovalTrajectory trajectory = new ApprovalTrajectory();
        trajectory.setTrajectoryId(UUID.randomUUID().toString());
        trajectory.setProcessId(process.getProcessId());
        trajectory.setNodeId(node.getNodeId());
        trajectory.setNodeName(node.getNodeName());
        trajectory.setApproverId("SYSTEM");
        trajectory.setApproverName("系统");
        trajectory.setAction(ApprovalStatus.valueOf(actionType));
        trajectory.setComment(actionDesc);
        trajectory.setActionTime(LocalDateTime.now());
        trajectory.setFormDataSnapshot(new HashMap<>(process.getFormData()));
        process.getTrajectories().add(trajectory);

        process.setUpdatedAt(LocalDateTime.now());
        inMemoryStore.saveProcess(process);

        Map<String, Object> history = new HashMap<>();
        history.put("processId", process.getProcessId());
        history.put("processName", process.getProcessName());
        history.put("nodeName", node.getNodeName());
        history.put("nodeType", node.getNodeType().name());
        history.put("approverIds", node.getApproverIds());
        history.put("actionType", actionType);
        history.put("actionDesc", actionDesc);
        history.put("timeoutAt", node.getTimeoutAt().toString());
        history.put("handledAt", LocalDateTime.now().toString());
        timeoutHistory.add(history);
    }

    public List<Map<String, Object>> getTimeoutHistory() {
        return timeoutHistory;
    }

    public List<Map<String, Object>> getTimeoutProcesses() {
        List<Map<String, Object>> result = new ArrayList<>();
        Map<String, ApprovalProcess> allProcesses = inMemoryStore.getAllProcesses();
        LocalDateTime now = LocalDateTime.now();

        for (ApprovalProcess process : allProcesses.values()) {
            if (process.getStatus() != ApprovalStatus.PENDING) {
                continue;
            }

            ApprovalNode currentNode = process.getNodes().get(process.getCurrentNodeIndex());
            if (currentNode.getTimeoutAt() != null) {
                Map<String, Object> info = new HashMap<>();
                info.put("processId", process.getProcessId());
                info.put("processName", process.getProcessName());
                info.put("initiatorName", process.getInitiatorName());
                info.put("currentNodeName", currentNode.getNodeName());
                info.put("currentNodeType", currentNode.getNodeType().name());
                info.put("approverIds", currentNode.getApproverIds());
                info.put("approvedApproverIds", currentNode.getApprovedApproverIds());
                info.put("timeoutMinutes", currentNode.getTimeoutMinutes());
                info.put("timeoutAt", currentNode.getTimeoutAt().toString());
                info.put("isTimeout", now.isAfter(currentNode.getTimeoutAt()));
                info.put("nodeStatus", currentNode.getStatus().name());
                info.put("formData", process.getFormData());
                result.add(info);
            }
        }
        return result;
    }

    public Map<String, Object> getTimeoutStatistics() {
        Map<String, Object> stats = new HashMap<>();
        int totalTimeout = 0;
        int transferred = 0;
        int escalated = 0;

        for (Map<String, Object> history : timeoutHistory) {
            totalTimeout++;
            if ("TRANSFERRED".equals(history.get("actionType"))) {
                transferred++;
            } else if ("ESCALATED".equals(history.get("actionType"))) {
                escalated++;
            }
        }

        stats.put("totalTimeout", totalTimeout);
        stats.put("transferred", transferred);
        stats.put("escalated", escalated);
        stats.put("pendingTimeout", getTimeoutProcesses().stream().filter(p -> (Boolean) p.get("isTimeout")).count());

        return stats;
    }
}
