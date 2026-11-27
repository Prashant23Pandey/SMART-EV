package com.smartev.service;

import com.smartev.model.Booking;
import com.smartev.model.ChargingSession;
import com.smartev.model.EnergyRecord;
import com.smartev.repository.EnergyRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * FILE HANDLING requirement.
 *
 * Generates real CSV report files on disk using java.io.File, FileWriter and
 * BufferedWriter. Three useful reports are supported: charging sessions,
 * bookings and energy consumption. The admin can download the generated file.
 */
@Service
public class ReportService {

    private final BookingService bookingService;
    private final SessionService sessionService;
    private final EnergyRepository energyRepository;

    @Value("${smartev.report.export-dir:./reports}")
    private String exportDir;

    public ReportService(BookingService bookingService,
                         SessionService sessionService,
                         EnergyRepository energyRepository) {
        this.bookingService = bookingService;
        this.sessionService = sessionService;
        this.energyRepository = energyRepository;
    }

    public File exportSessions() throws IOException {
        List<ChargingSession> sessions = sessionService.findAll();
        File file = newFile("charging_sessions");
        try (BufferedWriter w = new BufferedWriter(new FileWriter(file))) {
            w.write("SessionId,BookingId,User,Station,Charger,Start,End,EnergyKwh,DurationMin,Cost,Status");
            w.newLine();
            for (ChargingSession s : sessions) {
                w.write(String.join(",",
                        String.valueOf(s.getSessionId()),
                        String.valueOf(s.getBookingId()),
                        csv(s.getUserName()),
                        csv(s.getStationName()),
                        csv(s.getChargerNumber()),
                        csv(fmt(s.getStartTime())),
                        csv(fmt(s.getEndTime())),
                        String.valueOf(s.getEnergyConsumed()),
                        String.valueOf(s.getChargingDuration()),
                        String.valueOf(s.getTotalCost()),
                        s.getSessionStatus().name()));
                w.newLine();
            }
        }
        return file;
    }

    public File exportBookings() throws IOException {
        List<Booking> bookings = bookingService.findAll();
        File file = newFile("bookings");
        try (BufferedWriter w = new BufferedWriter(new FileWriter(file))) {
            w.write("BookingId,User,Vehicle,Station,Charger,Date,Start,End,Status");
            w.newLine();
            for (Booking b : bookings) {
                w.write(String.join(",",
                        String.valueOf(b.getBookingId()),
                        csv(b.getUserName()),
                        csv(b.getVehicleNumber()),
                        csv(b.getStationName()),
                        csv(b.getChargerNumber()),
                        String.valueOf(b.getBookingDate()),
                        String.valueOf(b.getStartTime()),
                        String.valueOf(b.getEndTime()),
                        b.getStatus().name()));
                w.newLine();
            }
        }
        return file;
    }

    public File exportEnergy() throws IOException {
        List<EnergyRecord> records = energyRepository.findAll();
        File file = newFile("energy_consumption");
        try (BufferedWriter w = new BufferedWriter(new FileWriter(file))) {
            w.write("RecordId,SessionId,Station,Charger,EnergyKwh,DurationMin,Cost,RecordedAt");
            w.newLine();
            for (EnergyRecord r : records) {
                w.write(String.join(",",
                        String.valueOf(r.getRecordId()),
                        String.valueOf(r.getSessionId()),
                        csv(r.getStationName()),
                        csv(r.getChargerNumber()),
                        String.valueOf(r.getEnergyConsumed()),
                        String.valueOf(r.getDurationMinutes()),
                        String.valueOf(r.getCost()),
                        csv(fmt(r.getRecordedAt()))));
                w.newLine();
            }
        }
        return file;
    }

    /** Build a timestamped file inside the export directory, creating it if needed. */
    private File newFile(String prefix) throws IOException {
        File dir = new File(exportDir);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Could not create report directory: " + dir.getAbsolutePath());
        }
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        return new File(dir, prefix + "_" + stamp + ".csv");
    }

    private String fmt(LocalDateTime dt) {
        return dt == null ? "" : dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }

    /** Escape a value for CSV (wrap in quotes, strip commas/newlines). */
    private String csv(String value) {
        if (value == null) return "";
        return "\"" + value.replace("\"", "'").replace(",", ";").replace("\n", " ") + "\"";
    }
}
