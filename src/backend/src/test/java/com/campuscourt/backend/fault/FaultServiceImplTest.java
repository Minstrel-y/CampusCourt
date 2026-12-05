package com.campuscourt.backend.fault;

import com.campuscourt.backend.application.mapper.SpecialApplicationMapper;
import com.campuscourt.backend.application.entity.SpecialApplication;
import com.campuscourt.backend.auth.service.AuthService;
import com.campuscourt.backend.booking.entity.Booking;
import com.campuscourt.backend.booking.mapper.BookingMapper;
import com.campuscourt.backend.booking.mapper.OccupancyMapper;
import com.campuscourt.backend.court.mapper.CourtMapper;
import com.campuscourt.backend.court.entity.Court;
import com.campuscourt.backend.fault.dto.FaultReportRequest;
import com.campuscourt.backend.fault.dto.InspectionRequest;
import com.campuscourt.backend.fault.dto.MaintenanceRequest;
import com.campuscourt.backend.fault.dto.RejectMaintenanceRequest;
import com.campuscourt.backend.fault.dto.ExtendMaintenanceRequest;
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
    private CourtMapper courts;
    private NotificationMapper notifications;
    private SpecialApplicationMapper applications;
    private InspectionMapper inspections;
    private MaintenanceMapper maintenances;
    private BookingMapper bookings;
    private OccupancyMapper occupancies;
    private FaultServiceImpl service;

    @BeforeEach
    void setUp() {
        auth = mock(AuthService.class);
        reports = mock(FaultReportMapper.class);
        courts = mock(CourtMapper.class);
        notifications = mock(NotificationMapper.class);
        applications = mock(SpecialApplicationMapper.class);
        inspections = mock(InspectionMapper.class);
        maintenances = mock(MaintenanceMapper.class);
        bookings = mock(BookingMapper.class);
        occupancies = mock(OccupancyMapper.class);
        service = new FaultServiceImpl(auth, courts, reports, inspections,
                maintenances, bookings, occupancies, applications,
                notifications);
        when(auth.requireRole("INSPECTOR")).thenReturn(8L);
        when(auth.requireRole("ADMIN")).thenReturn(9L);
    }

    @Test
    void inspectionWaitsForAdminWindowWithoutClosingOtherSlots() {
        when(reports.selectById(3L)).thenReturn(report("PENDING_INSPECTION"));
        when(reports.lock(3L)).thenReturn(report("PENDING_INSPECTION"));
        when(reports.lockCourt(1L)).thenReturn(1L);
        when(reports.courtStatus(1L)).thenReturn("NORMAL");
        when(inspections.insert(any(InspectionRecord.class))).thenReturn(1);
        when(reports.transition(3L, "PENDING_INSPECTION", "PENDING_ADMIN")).thenReturn(1);
        var result = service.inspect(3L, new InspectionRequest("EMERGENCY_FAULT", "地面湿滑"));
        assertEquals("EMERGENCY", result.getSeverity());
        verify(bookings, never()).cancel(any());
        verify(occupancies, never()).releaseBooked(any());
    }

    @Test
    void repeatedInspectionIsRejected() {
        when(reports.selectById(3L)).thenReturn(report("PENDING_ADMIN"));
        when(reports.lock(3L)).thenReturn(report("PENDING_ADMIN"));
        when(reports.lockCourt(1L)).thenReturn(1L);
        assertThrows(ResponseStatusException.class,
                () -> service.inspect(3L, new InspectionRequest("GENERAL_FAULT", "设施松动")));
        verify(inspections, never()).insert(any(InspectionRecord.class));
    }

    @Test
    void inspectorCanSubmitOwnReportAndAlertInspectors() {
        when(auth.requireRole("USER", "INSPECTOR", "ADMIN")).thenReturn(8L);
        when(courts.selectById(1L)).thenReturn(new Court());
        when(reports.insert(any(FaultReport.class))).thenAnswer(invocation -> {
            FaultReport saved = invocation.getArgument(0);
            saved.setReportId(3L);
            return 1;
        });
        when(notifications.inspectorIds()).thenReturn(List.of(8L));
        FaultReport result = service.report(new FaultReportRequest(1L, "照明", "灯具松动"));
        assertEquals(8L, result.getReporterId());
        assertEquals("PENDING_INSPECTION", result.getStatus());
        verify(notifications).send(eq(8L), eq("场地故障待核查"), contains("#3"));
        verify(reports, never()).lockCourt(anyLong());
    }

    @Test
    void legacyTemporaryClosureDoesNotPreventNewInspection() {
        when(reports.selectById(3L)).thenReturn(report("PENDING_INSPECTION"));
        when(reports.lock(3L)).thenReturn(report("PENDING_INSPECTION"));
        when(reports.lockCourt(1L)).thenReturn(1L);
        when(reports.courtStatus(1L)).thenReturn("TEMP_CLOSED");
        when(inspections.insert(any(InspectionRecord.class))).thenReturn(1);
        when(reports.transition(3L, "PENDING_INSPECTION", "PENDING_ADMIN")).thenReturn(1);
        assertEquals("GENERAL", service.inspect(3L, new InspectionRequest("GENERAL_FAULT", "球网松动")).getSeverity());
        verify(reports).courtStatus(1L);
    }

    @Test
    void adminRejectsMaintenanceWithoutChangingCourtOrBookings() {
        FaultReport report = report("PENDING_ADMIN");
        report.setReporterId(5L);
        when(reports.selectById(3L)).thenReturn(report);
        when(reports.lockCourt(1L)).thenReturn(1L);
        when(reports.lock(3L)).thenReturn(report);
        when(reports.rejectMaintenance(3L, 9L, "无需正式维修")).thenReturn(1);
        assertEquals("CLOSED", service.rejectMaintenance(3L, new RejectMaintenanceRequest("无需正式维修")).getStatus());
        verify(maintenances, never()).restrict(anyLong(), anyLong(), any(), any(), anyString());
        verify(bookings, never()).cancel(anyLong());
        verify(notifications).send(eq(5L), eq("故障处理结果"), contains("无需正式维修"));
    }

    @Test
    void rejectingOneReportDoesNotChangeOtherReports() {
        when(reports.selectById(3L)).thenReturn(report("PENDING_ADMIN"));
        when(reports.lockCourt(1L)).thenReturn(1L);
        when(reports.lock(3L)).thenReturn(report("PENDING_ADMIN"));
        when(reports.rejectMaintenance(3L, 9L, "本次无需维修")).thenReturn(1);
        service.rejectMaintenance(3L, new RejectMaintenanceRequest("本次无需维修"));
        verify(reports, never()).rejectMaintenance(eq(4L), anyLong(), anyString());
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
        when(maintenances.insert(any(MaintenanceRecord.class))).thenAnswer(invocation -> {
            MaintenanceRecord record = invocation.getArgument(0);
            record.setMaintenanceId(12L);
            return 1;
        });
        when(maintenances.restrict(eq(1L), eq(12L), eq(start), eq(end), anyString())).thenReturn(1);
        when(reports.confirmMaintenance(3L, 9L)).thenReturn(1);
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
        verify(maintenances).restrict(1L, 12L, start, end, "正式维修");
    }

    @Test
    void onlyAdminCompletionReleasesThisMaintenanceWindow() {
        MaintenanceRecord record = new MaintenanceRecord();
        record.setMaintenanceId(12L);
        record.setCourtId(1L);
        record.setInspectionId(4L);
        record.setStatus("IN_PROGRESS");
        when(maintenances.selectById(12L)).thenReturn(record);
        when(reports.lockCourt(1L)).thenReturn(1L);
        when(maintenances.lock(12L)).thenReturn(record);
        when(maintenances.complete(12L)).thenReturn(1);
        when(maintenances.releaseRestriction(12L)).thenReturn(1);
        when(maintenances.resolveReport(4L)).thenReturn(1);
        assertEquals("COMPLETED", service.completeMaintenance(12L).getStatus());
        verify(maintenances).releaseRestriction(12L);
    }

    @Test
    void extensionUpdatesOnlyAddedWindowAndHandlesNewConflicts() {
        MaintenanceRecord maintenance = activeMaintenance();
        LocalDateTime oldEnd = maintenance.getEndTime();
        LocalDateTime newEnd = oldEnd.plusHours(2);
        when(maintenances.selectById(12L)).thenReturn(maintenance);
        when(reports.lockCourt(1L)).thenReturn(1L);
        when(maintenances.lock(12L)).thenReturn(maintenance);
        when(maintenances.extend(eq(12L), eq(oldEnd), eq(newEnd), contains("继续维修"))).thenReturn(1);
        when(maintenances.extendRestriction(12L, oldEnd, newEnd)).thenReturn(1);
        Booking newlyAffected = new Booking();
        newlyAffected.setBookingId(15L);
        newlyAffected.setUserId(5L);
        when(maintenances.overlappingBookings(1L, oldEnd, newEnd)).thenReturn(List.of(newlyAffected));
        when(bookings.cancel(15L)).thenReturn(1);
        when(occupancies.releaseBooked(15L)).thenReturn(1);
        when(maintenances.overlappingApplicationIds(1L, oldEnd, newEnd)).thenReturn(List.of(20L));
        SpecialApplication application = new SpecialApplication();
        application.setApplicationId(20L);
        application.setUserId(6L);
        application.setStatus("PENDING");
        when(applications.lock(20L)).thenReturn(application);
        when(applications.review(20L, "INVALIDATED", 9L, "维修延期")).thenReturn(1);

        MaintenanceRecord result = service.extendMaintenance(12L,
                new ExtendMaintenanceRequest(oldEnd, newEnd, "继续维修"));
        assertEquals(newEnd, result.getEndTime());
        assertTrue(result.getDescription().contains("继续维修"));
        verify(maintenances).overlappingBookings(1L, oldEnd, newEnd);
        verify(maintenances).overlappingApplicationIds(1L, oldEnd, newEnd);
        verify(bookings).cancel(15L);
        verify(occupancies).releaseBooked(15L);
        verify(occupancies).releaseApplication(20L);
    }

    @Test
    void extensionRejectsStaleOrCompletedMaintenance() {
        MaintenanceRecord maintenance = activeMaintenance();
        when(maintenances.selectById(12L)).thenReturn(maintenance);
        when(reports.lockCourt(1L)).thenReturn(1L);
        when(maintenances.lock(12L)).thenReturn(maintenance);
        LocalDateTime oldEnd = maintenance.getEndTime();
        assertThrows(ResponseStatusException.class, () -> service.extendMaintenance(12L,
                new ExtendMaintenanceRequest(oldEnd.minusMinutes(1), oldEnd.plusHours(1), "延期")));
        maintenance.setStatus("COMPLETED");
        assertThrows(ResponseStatusException.class, () -> service.extendMaintenance(12L,
                new ExtendMaintenanceRequest(oldEnd, oldEnd.plusHours(1), "延期")));
        verify(maintenances, never()).extend(anyLong(), any(), any(), anyString());
    }

    @Test
    void extensionCannotShortenWindow() {
        MaintenanceRecord maintenance = activeMaintenance();
        when(maintenances.selectById(12L)).thenReturn(maintenance);
        when(reports.lockCourt(1L)).thenReturn(1L);
        when(maintenances.lock(12L)).thenReturn(maintenance);
        LocalDateTime oldEnd = maintenance.getEndTime();
        assertEquals(org.springframework.http.HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> service.extendMaintenance(12L,
                        new ExtendMaintenanceRequest(oldEnd, oldEnd.minusMinutes(1), "提前结束"))).getStatusCode());
        verify(maintenances, never()).extend(anyLong(), any(), any(), anyString());
    }

    private MaintenanceRecord activeMaintenance() {
        MaintenanceRecord maintenance = new MaintenanceRecord();
        maintenance.setMaintenanceId(12L);
        maintenance.setCourtId(1L);
        maintenance.setInspectionId(4L);
        maintenance.setStatus("IN_PROGRESS");
        maintenance.setStartTime(LocalDateTime.now().plusHours(1));
        maintenance.setEndTime(maintenance.getStartTime().plusHours(2));
        maintenance.setDescription("更换地板");
        return maintenance;
    }

    private FaultReport report(String status) {
        FaultReport report = new FaultReport();
        report.setReportId(3L);
        report.setCourtId(1L);
        report.setStatus(status);
        return report;
    }
}
