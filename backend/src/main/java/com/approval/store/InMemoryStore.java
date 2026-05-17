package com.approval.store;

import com.approval.model.ApprovalProcess;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class InMemoryStore {
    private final Map<String, ApprovalProcess> processMap = new ConcurrentHashMap<>();

    public void saveProcess(ApprovalProcess process) {
        processMap.put(process.getProcessId(), process);
    }

    public ApprovalProcess getProcess(String processId) {
        return processMap.get(processId);
    }

    public Map<String, ApprovalProcess> getAllProcesses() {
        return processMap;
    }

    public void removeProcess(String processId) {
        processMap.remove(processId);
    }
}
