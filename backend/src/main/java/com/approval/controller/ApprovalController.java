package com.approval.controller;

import com.approval.dto.ApprovalRequest;
import com.approval.model.ApprovalNode;
import com.approval.model.ApprovalProcess;
import com.approval.model.ApprovalTrajectory;
import com.approval.service.ApprovalEngineService;
import com.approval.service.TimeoutScanService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/approval")
@CrossOrigin(origins = "*")
public class ApprovalController {

    @Autowired
    private ApprovalEngineService approvalEngineService;

    @Autowired
    private TimeoutScanService timeoutScanService;

    @PostMapping("/process")
    public Map<String, Object> createProcess(@RequestBody ApprovalProcess process) {
        Map<String, Object> result = new HashMap<>();
        try {
            ApprovalProcess createdProcess = approvalEngineService.createProcess(process);
            result.put("success", true);
            result.put("data", createdProcess);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }
        return result;
    }

    @GetMapping("/process/{processId}")
    public Map<String, Object> getProcess(@PathVariable String processId) {
        Map<String, Object> result = new HashMap<>();
        try {
            ApprovalProcess process = approvalEngineService.getProcess(processId);
            result.put("success", true);
            result.put("data", process);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }
        return result;
    }

    @GetMapping("/processes")
    public Map<String, Object> getAllProcesses() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<ApprovalProcess> processes = approvalEngineService.getAllProcesses();
            result.put("success", true);
            result.put("data", processes);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }
        return result;
    }

    @PostMapping("/approve")
    public Map<String, Object> approve(@RequestBody ApprovalRequest request) {
        Map<String, Object> result = new HashMap<>();
        try {
            ApprovalProcess process = approvalEngineService.approve(request);
            result.put("success", true);
            result.put("data", process);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }
        return result;
    }

    @PostMapping("/reject")
    public Map<String, Object> reject(@RequestBody ApprovalRequest request) {
        Map<String, Object> result = new HashMap<>();
        try {
            ApprovalProcess process = approvalEngineService.reject(request);
            result.put("success", true);
            result.put("data", process);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }
        return result;
    }

    @PostMapping("/withdraw/{processId}/{userId}")
    public Map<String, Object> withdraw(@PathVariable String processId, @PathVariable String userId) {
        Map<String, Object> result = new HashMap<>();
        try {
            ApprovalProcess process = approvalEngineService.withdraw(processId, userId);
            result.put("success", true);
            result.put("data", process);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }
        return result;
    }

    @PostMapping("/update-form/{processId}")
    public Map<String, Object> updateFormData(@PathVariable String processId, @RequestBody Map<String, Object> formData) {
        Map<String, Object> result = new HashMap<>();
        try {
            ApprovalProcess process = approvalEngineService.updateFormData(processId, formData);
            result.put("success", true);
            result.put("data", process);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }
        return result;
    }

    @GetMapping("/trajectories/{processId}")
    public Map<String, Object> getTrajectories(@PathVariable String processId) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<ApprovalTrajectory> trajectories = approvalEngineService.getTrajectories(processId);
            result.put("success", true);
            result.put("data", trajectories);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }
        return result;
    }

    @PostMapping("/preview-nodes")
    public Map<String, Object> previewNodes(@RequestBody Map<String, Object> formData) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<ApprovalNode> nodes = approvalEngineService.previewNodes(formData);
            result.put("success", true);
            result.put("data", nodes);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }
        return result;
    }

    @GetMapping("/timeout/processes")
    public Map<String, Object> getTimeoutProcesses() {
        Map<String, Object> result = new HashMap<>();
        try {
            result.put("success", true);
            result.put("data", timeoutScanService.getTimeoutProcesses());
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }
        return result;
    }

    @GetMapping("/timeout/history")
    public Map<String, Object> getTimeoutHistory() {
        Map<String, Object> result = new HashMap<>();
        try {
            result.put("success", true);
            result.put("data", timeoutScanService.getTimeoutHistory());
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }
        return result;
    }

    @GetMapping("/timeout/statistics")
    public Map<String, Object> getTimeoutStatistics() {
        Map<String, Object> result = new HashMap<>();
        try {
            result.put("success", true);
            result.put("data", timeoutScanService.getTimeoutStatistics());
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }
        return result;
    }
}
