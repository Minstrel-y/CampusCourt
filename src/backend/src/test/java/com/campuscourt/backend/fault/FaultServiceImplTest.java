package com.campuscourt.backend.fault;

import com.campuscourt.backend.application.mapper.SpecialApplicationMapper;
import com.campuscourt.backend.auth.service.AuthService;
import com.campuscourt.backend.booking.entity.Booking;
import com.campuscourt.backend.booking.mapper.BookingMapper;
import com.campuscourt.backend.booking.mapper.OccupancyMapper;
import com.campuscourt.backend.court.mapper.CourtMapper;
import com.campuscourt.backend.fault.dto.InspectionRequest;
import com.campuscourt.backend.fault.dto.MaintenanceRequest;
import com.campuscourt.backend.fault.entity.FaultReport;
import com.campuscourt.backend.fault.entity.InspectionRecord;
import com.campuscourt.backend.fault.entity.MaintenanceRecord;
import com.campuscourt.backend.fault.mapper.FaultReportMapper;
import com.campuscourt.backend.fault.mapper.InspectionMapper;
import com.campuscourt.backend.fault.mapper.MaintenanceMapper;
import com.campuscourt.backend.fault.service.impl.FaultServiceImpl;
import com.campuscourt.backend.notification.mapper.NotificationMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class FaultServiceImplTest {
    private AuthService auth;
    private FaultReportMapper reports;
    private InspectionMapper inspections;
    private MaintenanceMapper maintenances;
    private BookingMapper bookings;
    private OccupancyMapper occupancies;
    private FaultServiceImpl service;

    @BeforeEach
    void setUp() {
        auth = mock(AuthService.class);
        reports = mock(FaultReportMapper.class);
        inspections = mock(InspectionMapper.class);
        maintenances = mock(MaintenanceMapper.class);
        bookings = mock(BookingMapper.class);
        occupancies = mock(OccupancyMapper.class);
        service = new FaultServiceImpl(auth, mock(CourtMapper.class), reports, inspections,
                maintenances, bookings, occupancies, mock(SpecialApplicationMapper.class),
                mock(NotificationMapper.class));
        when(auth.requireRole("INSPECTOR")).thenReturn(8L);
        when(auth.requireRole("ADMIN")).thenReturn(9L);
    }

    @Test
    void inspectorTemporarilyClosesWithoutCancellingBookings() {
        when(reports.lock(3L)).thenReturn(report("PENDING_INSPECTION"));
        when(reports.lockCourt(1L)).thenReturn(1L);
        when(reports.transition(3L, "PENDING_INSPECTION", "PENDING_ADMIN")).thenReturn(1);
        when(reports.transitionCourt(1L, "NORMAL", "TEMP_CLOSED")).thenReturn(1);
        var result = service.inspect(3L, new InspectionRequest("EMERGENCY_FAULT", "地面湿滑"));
        assertEquals("EMERGENCY", result.getSeverity());
        verify(bookings, never()).cancel(any());
        verify(occupancies, never()).releaseBooked(any());
    }

    @Test
    void repeatedInspectionIsRejected() {
        when(reports.lock(3L)).thenReturn(report("PENDING_ADMIN"));
        assertThrows(ResponseStatusException.class,
                () -> service.inspect(3L, new InspectionRequest("GENERAL_FAULT", "设施松动")));
        verify(inspections, never()).insert(any(InspectionRecord.class));
    }

    @Test
    void maintenanceCancelsOnlyMapperSelectedOverlaps() {
        LocalDateTime start = LocalDateTime.now().plusHours(1);
        LocalDateTime end = start.plusHours(2);
        InspectionRecord inspection = new InspectionRecord();
        inspection.setInspectionId(4L);
        inspection.setReportId(3L);
        inspection.setResult("GENERAL_FAULT");
        when(inspections.selectById(4L)).thenReturn(inspection);
        when(reports.selectById(3L)).thenReturn(report("PENDING_ADMIN"));
        when(reports.lockCourt(1L)).thenReturn(1L);
        when(reports.lock(3L)).thenReturn(report("PENDING_ADMIN"));
        when(reports.transitionCourt(1L, "TEMP_CLOSED", "MAINTENANCE")).thenReturn(1);
        when(maintenances.insert(any(MaintenanceRecord.class))).thenAnswer(invocation -> {
            MaintenanceRecord record = invocation.getArgument(0);
            record.setMaintenanceId(12L);
            return 1;
        });
        when(maintenances.restrict(eq(1L), eq(12L), eq(start), eq(end), anyString())).thenReturn(1);
        when(reports.transition(3L, "PENDING_ADMIN", "MAINTENANCE")).thenReturn(1);
        Booking affected = new Booking();
        affected.setBookingId(15L);
        affected.setUserId(5L);
        when(maintenances.overlappingBookings(1L, start, end)).thenReturn(List.of(affected));
        when(bookings.cancel(15L)).thenReturn(1);
        when(occupancies.releaseBooked(15L)).thenReturn(1);
        assertEquals("IN_PROGRESS", service.confirmMaintenance(new MaintenanceRequest(4L, start, end, "更换地板")).getStatus());
        verify(bookings).cancel(15L);
        verify(occupancies).releaseBooked(15L);
        verify(maintenances).overlappingBookings(1L, start, end);
    }

    @Test
    void onlyAdminCompletionRestoresCourt() {
        MaintenanceRecord record = new MaintenanceRecord();
        record.setMaintenanceId(12L);
        record.setCourtId(1L);
        record.setInspectionId(4L);
        record.setStatus("IN_PROGRESS");
        when(maintenances.selectById(12L)).thenReturn(record);
        when(reports.lockCourt(1L)).thenReturn(1L);
        when(maintenances.lock(12L)).thenReturn(record);
        when(maintenances.complete(12L)).thenReturn(1);
        when(reports.transitionCourt(1L, "MAINTENANCE", "NORMAL")).thenReturn(1);
        assertEquals("COMPLETED", service.completeMaintenance(12L).getStatus());
        verify(maintenances).releaseRestriction(12L);
    }

    private FaultReport report(String status) {
        FaultReport report = new FaultReport();
        report.setReportId(3L);
        report.setCourtId(1L);
        report.setStatus(status);
        return report;
    }
}
