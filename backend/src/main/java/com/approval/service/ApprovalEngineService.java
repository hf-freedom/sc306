package com.approval.service;

import com.approval.dto.ApprovalRequest;
import com.approval.enums.ApprovalStatus;
import com.approval.enums.NodeType;
import com.approval.enums.RejectStrategy;
import com.approval.model.ApprovalNode;
import com.approval.model.ApprovalProcess;
import com.approval.model.ApprovalTrajectory;
import com.approval.store.InMemoryStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class ApprovalEngineService {

    @Autowired
    private InMemoryStore inMemoryStore;

    public ApprovalProcess createProcess(ApprovalProcess process) {
        List<ApprovalNode> generatedNodes = generateNodes(process);
        process.setNodes(generatedNodes);
        addTrajectory(process, null, process.getInitiatorId(), process.getInitiatorName(), ApprovalStatus.PENDING, "发起申请");
        inMemoryStore.saveProcess(process);
        return process;
    }

    public ApprovalProcess approve(ApprovalRequest request) {
        ApprovalProcess process = inMemoryStore.getProcess(request.getProcessId());
        if (process == null || process.getStatus() != ApprovalStatus.PENDING) {
            throw new RuntimeException("流程不存在或已结束");
        }

        ApprovalNode currentNode = process.getNodes().get(process.getCurrentNodeIndex());
        if (!currentNode.getApproverIds().contains(request.getApproverId())) {
            throw new RuntimeException("您不是当前审批人");
        }

        if (currentNode.getApprovedApproverIds().contains(request.getApproverId())) {
            throw new RuntimeException("您已审批过");
        }

        currentNode.getApprovedApproverIds().add(request.getApproverId());
        addTrajectory(process, currentNode, request.getApproverId(), request.getApproverName(), ApprovalStatus.APPROVED, request.getComment());

        boolean nodeCompleted = checkNodeCompleted(currentNode);

        if (nodeCompleted) {
            currentNode.setStatus(ApprovalStatus.APPROVED);
            currentNode.setApprovedAt(LocalDateTime.now());

            if (process.getCurrentNodeIndex() == process.getNodes().size() - 1) {
                process.setStatus(ApprovalStatus.COMPLETED);
                process.setCompletedAt(LocalDateTime.now());
                addTrajectory(process, null, "SYSTEM", "系统", ApprovalStatus.COMPLETED, "流程完成");
            } else {
                process.setCurrentNodeIndex(process.getCurrentNodeIndex() + 1);
                ApprovalNode nextNode = process.getNodes().get(process.getCurrentNodeIndex());
                nextNode.setStatus(ApprovalStatus.PENDING);
                if (nextNode.getTimeoutMinutes() != null) {
                    nextNode.setTimeoutAt(LocalDateTime.now().plusMinutes(nextNode.getTimeoutMinutes()));
                }
            }
        }

        process.setUpdatedAt(LocalDateTime.now());
        inMemoryStore.saveProcess(process);
        return process;
    }

    public ApprovalProcess reject(ApprovalRequest request) {
        ApprovalProcess process = inMemoryStore.getProcess(request.getProcessId());
        if (process == null || process.getStatus() != ApprovalStatus.PENDING) {
            throw new RuntimeException("流程不存在或已结束");
        }

        ApprovalNode currentNode = process.getNodes().get(process.getCurrentNodeIndex());
        currentNode.setStatus(ApprovalStatus.REJECTED);
        addTrajectory(process, currentNode, request.getApproverId(), request.getApproverName(), ApprovalStatus.REJECTED, request.getComment());

        int targetIndex = calculateRejectTarget(process, currentNode);

        if (targetIndex == -1) {
            process.setStatus(ApprovalStatus.REJECTED);
            process.setCompletedAt(LocalDateTime.now());
            process.setCurrentNodeIndex(-1);
            addTrajectory(process, null, "SYSTEM", "系统", ApprovalStatus.REJECTED, "流程已驳回，退回发起人，流程结束");
        } else {
            ApprovalNode targetNode = process.getNodes().get(targetIndex);
            targetNode.setStatus(ApprovalStatus.PENDING);
            targetNode.getApprovedApproverIds().clear();
            resetSubsequentNodes(process, targetIndex);
            process.setCurrentNodeIndex(targetIndex);
            addTrajectory(process, targetNode, "SYSTEM", "系统", ApprovalStatus.PENDING, 
                "流程已回退到「" + targetNode.getNodeName() + "」节点，重新开始审批");
        }

        process.setUpdatedAt(LocalDateTime.now());
        inMemoryStore.saveProcess(process);
        return process;
    }

    private int calculateRejectTarget(ApprovalProcess process, ApprovalNode currentNode) {
        RejectStrategy strategy = process.getRejectStrategy();
        if (strategy == null) {
            strategy = RejectStrategy.TO_START;
        }

        switch (strategy) {
            case TO_START:
                return -1;
            case TO_PREVIOUS:
                return Math.max(0, process.getCurrentNodeIndex() - 1);
            case TO_SPECIFIC:
                if (currentNode.getRejectTargetNodeId() != null) {
                    for (int i = 0; i < process.getNodes().size(); i++) {
                        if (currentNode.getRejectTargetNodeId().equals(process.getNodes().get(i).getNodeId())) {
                            return i;
                        }
                    }
                }
                return -1;
            default:
                return -1;
        }
    }

    private void resetSubsequentNodes(ApprovalProcess process, int startIndex) {
        for (int i = startIndex + 1; i < process.getNodes().size(); i++) {
            ApprovalNode node = process.getNodes().get(i);
            node.setStatus(ApprovalStatus.PENDING);
            node.getApprovedApproverIds().clear();
        }
    }

    private boolean checkNodeCompleted(ApprovalNode node) {
        NodeType type = node.getNodeType();
        int approvedCount = node.getApprovedApproverIds().size();
        int totalApprovers = node.getApproverIds().size();

        switch (type) {
            case SERIAL:
                return approvedCount >= 1;
            case PARALLEL:
                return approvedCount >= 1;
            case COUNTERSIGN:
                return approvedCount == totalApprovers;
            case OR_SIGN:
                return approvedCount >= 1;
            default:
                return false;
        }
    }

    public ApprovalProcess withdraw(String processId, String userId) {
        ApprovalProcess process = inMemoryStore.getProcess(processId);
        if (process == null) {
            throw new RuntimeException("流程不存在");
        }

        if (!process.getInitiatorId().equals(userId)) {
            throw new RuntimeException("只有发起人可以撤回");
        }

        ApprovalNode currentNode = process.getNodes().get(process.getCurrentNodeIndex());
        if (!currentNode.getAllowWithdraw()) {
            throw new RuntimeException("当前节点不允许撤回");
        }

        process.setStatus(ApprovalStatus.CANCELLED);
        process.setCompletedAt(LocalDateTime.now());
        addTrajectory(process, currentNode, userId, process.getInitiatorName(), ApprovalStatus.CANCELLED, "撤回申请");
        process.setUpdatedAt(LocalDateTime.now());
        inMemoryStore.saveProcess(process);
        return process;
    }

    public ApprovalProcess updateFormData(String processId, Map<String, Object> newFormData) {
        ApprovalProcess process = inMemoryStore.getProcess(processId);
        if (process == null || process.getStatus() != ApprovalStatus.PENDING) {
            throw new RuntimeException("流程不存在或已结束");
        }

        process.setFormData(newFormData);
        List<ApprovalNode> newNodes = generateNodes(process);
        process.setNodes(newNodes);
        process.setCurrentNodeIndex(0);
        newNodes.get(0).setStatus(ApprovalStatus.PENDING);

        addTrajectory(process, null, process.getInitiatorId(), process.getInitiatorName(), ApprovalStatus.PENDING, "修改表单后重新计算审批节点");
        process.setUpdatedAt(LocalDateTime.now());
        inMemoryStore.saveProcess(process);
        return process;
    }

    private void addTrajectory(ApprovalProcess process, ApprovalNode node, String approverId, String approverName, ApprovalStatus action, String comment) {
        ApprovalTrajectory trajectory = new ApprovalTrajectory();
        trajectory.setTrajectoryId(UUID.randomUUID().toString());
        trajectory.setProcessId(process.getProcessId());
        trajectory.setNodeId(node != null ? node.getNodeId() : null);
        trajectory.setNodeName(node != null ? node.getNodeName() : null);
        trajectory.setApproverId(approverId);
        trajectory.setApproverName(approverName);
        trajectory.setAction(action);
        trajectory.setComment(comment);
        trajectory.setActionTime(LocalDateTime.now());
        trajectory.setFormDataSnapshot(new HashMap<>(process.getFormData()));
        process.getTrajectories().add(trajectory);
    }

    public List<ApprovalTrajectory> getTrajectories(String processId) {
        ApprovalProcess process = inMemoryStore.getProcess(processId);
        if (process == null) {
            return Collections.emptyList();
        }
        return process.getTrajectories();
    }

    public ApprovalProcess getProcess(String processId) {
        return inMemoryStore.getProcess(processId);
    }

    public List<ApprovalProcess> getAllProcesses() {
        return new ArrayList<>(inMemoryStore.getAllProcesses().values());
    }

    public List<ApprovalNode> previewNodes(Map<String, Object> formData) {
        ApprovalProcess tempProcess = new ApprovalProcess();
        tempProcess.setFormData(formData);
        return generateNodes(tempProcess);
    }

    public List<ApprovalNode> generateNodes(ApprovalProcess process) {
        List<ApprovalNode> nodes = new ArrayList<>();
        Map<String, Object> formData = process.getFormData();
        Double amount = formData.get("amount") != null ? ((Number) formData.get("amount")).doubleValue() : 0;

        if (amount < 1000) {
            ApprovalNode node1 = new ApprovalNode();
            node1.setNodeName("部门主管审批");
            node1.setNodeType(NodeType.SERIAL);
            node1.setNodeOrder(1);
            node1.setApproverIds(Arrays.asList("manager1", "manager2"));
            node1.setTimeoutMinutes(60L);
            node1.setAllowWithdraw(true);
            nodes.add(node1);
        } else if (amount < 10000) {
            ApprovalNode node1 = new ApprovalNode();
            node1.setNodeName("部门主管审批");
            node1.setNodeType(NodeType.SERIAL);
            node1.setNodeOrder(1);
            node1.setApproverIds(Arrays.asList("manager1"));
            node1.setTimeoutMinutes(60L);
            node1.setAllowWithdraw(true);
            nodes.add(node1);

            ApprovalNode node2 = new ApprovalNode();
            node2.setNodeName("财务审批");
            node2.setNodeType(NodeType.PARALLEL);
            node2.setNodeOrder(2);
            node2.setApproverIds(Arrays.asList("finance1", "finance2"));
            node2.setTimeoutMinutes(120L);
            node2.setAllowWithdraw(true);
            nodes.add(node2);
        } else {
            ApprovalNode node1 = new ApprovalNode();
            node1.setNodeName("部门主管审批");
            node1.setNodeType(NodeType.SERIAL);
            node1.setNodeOrder(1);
            node1.setApproverIds(Arrays.asList("manager1"));
            node1.setTimeoutMinutes(60L);
            node1.setAllowWithdraw(true);
            nodes.add(node1);

            ApprovalNode node2 = new ApprovalNode();
            node2.setNodeName("财务会签");
            node2.setNodeType(NodeType.COUNTERSIGN);
            node2.setNodeOrder(2);
            node2.setApproverIds(Arrays.asList("finance1", "finance2", "finance3"));
            node2.setTimeoutMinutes(120L);
            node2.setAllowWithdraw(true);
            nodes.add(node2);

            ApprovalNode node3 = new ApprovalNode();
            node3.setNodeName("总经理审批");
            node3.setNodeType(NodeType.OR_SIGN);
            node3.setNodeOrder(3);
            node3.setApproverIds(Arrays.asList("ceo1", "ceo2"));
            node3.setTimeoutMinutes(180L);
            node3.setAllowWithdraw(false);
            nodes.add(node3);
        }

        return nodes;
    }
}
