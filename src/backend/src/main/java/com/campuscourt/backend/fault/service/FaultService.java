package com.campuscourt.backend.fault.service;

import com.campuscourt.backend.fault.dto.FaultReportRequest;
import com.campuscourt.backend.fault.dto.InspectionRequest;
import com.campuscourt.backend.fault.dto.MaintenanceRequest;
import com.campuscourt.backend.fault.dto.RejectMaintenanceRequest;
import com.campuscourt.backend.fault.dto.ExtendMaintenanceRequest;
import com.campuscourt.backend.fault.entity.FaultReport;
import com.campuscourt.backend.fault.entity.InspectionRecord;
import com.campuscourt.backend.fault.entity.MaintenanceRecord;
import java.util.List;

public interface FaultService {
    FaultReport report(FaultReportRequest request);
    List<FaultReport> reports();
    InspectionRecord inspect(Long reportId, InspectionRequest request);
    List<InspectionRecord> inspections(Long reportId);
    MaintenanceRecord confirmMaintenance(MaintenanceRequest request);
    FaultReport rejectMaintenance(Long reportId, RejectMaintenanceRequest request);
    MaintenanceRecord completeMaintenance(Long id);
    MaintenanceRecord extendMaintenance(Long id, ExtendMaintenanceRequest request);
    List<MaintenanceRecord> maintenances();
}
