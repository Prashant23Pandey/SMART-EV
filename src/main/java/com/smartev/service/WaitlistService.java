package com.smartev.service;

import com.smartev.model.WaitlistEntry;
import com.smartev.repository.WaitlistRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WaitlistService {

    private final WaitlistRepository waitlistRepository;

    public WaitlistService(WaitlistRepository waitlistRepository) {
        this.waitlistRepository = waitlistRepository;
    }

    public List<WaitlistEntry> findByUser(int userId) {
        return waitlistRepository.findByUser(userId);
    }

    public WaitlistEntry joinQueue(int stationId, int userId, Integer vehicleId) {
        int nextPos = waitlistRepository.nextPosition(stationId);
        WaitlistEntry entry = new WaitlistEntry(stationId, userId, vehicleId, nextPos, "WAITING");
        waitlistRepository.save(entry);
        return entry;
    }

    public void cancel(int waitlistId) {
        waitlistRepository.updateStatus(waitlistId, "CANCELLED");
    }
}
