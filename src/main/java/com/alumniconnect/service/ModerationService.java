package com.alumniconnect.service;

import com.alumniconnect.entity.Report;
import com.alumniconnect.entity.User;
import com.alumniconnect.entity.enums.NotificationType;
import com.alumniconnect.entity.enums.ReportStatus;
import com.alumniconnect.exception.BusinessException;
import com.alumniconnect.exception.ResourceNotFoundException;
import com.alumniconnect.repository.ReportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ModerationService {

    private final ReportRepository reportRepository;
    private final NotificationService notificationService;
    private final EngagementService engagementService;

    @Transactional(readOnly = true)
    public List<Report> allReports() {
        return reportRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<Report> openReports() {
        return reportRepository.findByStatusOrderByCreatedAtDesc(ReportStatus.OPEN);
    }

    @Transactional(readOnly = true)
    public long openReportCount() {
        return reportRepository.countByStatus(ReportStatus.OPEN);
    }

    @Transactional
    public void resolve(Long reportId, User admin, boolean contentRemoved) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Report not found."));
        if (report.getStatus() != ReportStatus.OPEN) {
            throw new BusinessException("This report has already been reviewed.");
        }
        report.setStatus(contentRemoved ? ReportStatus.RESOLVED : ReportStatus.DISMISSED);
        report.setResolvedAt(LocalDateTime.now());
        reportRepository.save(report);
        notificationService.notify(report.getReporter(),
                "Your report has been reviewed by the moderation team.",
                NotificationType.SYSTEM, "/notifications");
        engagementService.log(admin, "MODERATION",
                admin.getFullName() + (contentRemoved ? " resolved" : " dismissed") + " a content report");
    }
}
