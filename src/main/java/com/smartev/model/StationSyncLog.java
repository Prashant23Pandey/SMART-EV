package com.smartev.model;

import java.time.LocalDateTime;

/**
 * Audit record of an automated or manual external station data synchronization.
 */
public class StationSyncLog {

    private int logId;
    private String syncSource;
    private String status;
    private int recordsFetched;
    private int recordsImported;
    private int duplicatesSkipped;
    private String details;
    private LocalDateTime createdAt = LocalDateTime.now();

    public StationSyncLog() {
    }

    public StationSyncLog(String syncSource, String status, int recordsFetched, int recordsImported, int duplicatesSkipped, String details) {
        this.syncSource = syncSource;
        this.status = status;
        this.recordsFetched = recordsFetched;
        this.recordsImported = recordsImported;
        this.duplicatesSkipped = duplicatesSkipped;
        this.details = details;
        this.createdAt = LocalDateTime.now();
    }

    public int getLogId() { return logId; }
    public void setLogId(int logId) { this.logId = logId; }

    public String getSyncSource() { return syncSource; }
    public void setSyncSource(String syncSource) { this.syncSource = syncSource; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public int getRecordsFetched() { return recordsFetched; }
    public void setRecordsFetched(int recordsFetched) { this.recordsFetched = recordsFetched; }

    public int getRecordsImported() { return recordsImported; }
    public void setRecordsImported(int recordsImported) { this.recordsImported = recordsImported; }

    public int getDuplicatesSkipped() { return duplicatesSkipped; }
    public void setDuplicatesSkipped(int duplicatesSkipped) { this.duplicatesSkipped = duplicatesSkipped; }

    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
