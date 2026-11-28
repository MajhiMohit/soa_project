package com.klu.attendance.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.klu.attendance.client.MemberClient;
import com.klu.attendance.dto.MemberResponse;
import com.klu.attendance.entity.Attendance;
import com.klu.attendance.repository.AttendanceRepository;

@Service
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final MemberClient memberClient;

    public AttendanceService(
            AttendanceRepository attendanceRepository,
            MemberClient memberClient) {
        this.attendanceRepository = attendanceRepository;
        this.memberClient = memberClient;
    }

    @Transactional(readOnly = true)
    public List<Attendance> getAllAttendance() {
        return attendanceRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Attendance getAttendanceById(Long id) {
        validateId(id);
        return attendanceRepository.findById(id).orElse(null);
    }

    @Transactional(readOnly = true)
    public List<Attendance> getAttendanceByMemberId(Long memberId) {
        validateMemberId(memberId);
        return attendanceRepository.findByMemberId(memberId);
    }

    @Transactional(readOnly = true)
    public List<Attendance> getAttendanceByDate(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("Date is required");
        }
        return attendanceRepository.findByDate(date);
    }

    @Transactional
    public Attendance createAttendance(Attendance attendance) {
        validateAttendance(attendance);
        verifyMemberExists(attendance.getMemberId());

        if (attendance.getDate() == null) {
            attendance.setDate(LocalDate.now());
        }

        if (attendance.getStatus() == null
                || attendance.getStatus().isBlank()) {
            attendance.setStatus("PRESENT");
        } else {
            attendance.setStatus(normalizeStatus(attendance.getStatus()));
        }

        return attendanceRepository.save(attendance);
    }

    @Transactional
    public Attendance updateAttendance(Long id, Attendance attendance) {
        validateId(id);

        if (attendance == null) {
            throw new IllegalArgumentException(
                    "Attendance details are required");
        }

        Attendance existing =
                attendanceRepository.findById(id).orElse(null);

        if (existing == null) {
            return null;
        }

        if (attendance.getMemberId() != null) {
            validateMemberId(attendance.getMemberId());
            verifyMemberExists(attendance.getMemberId());
            existing.setMemberId(attendance.getMemberId());
        }

        if (attendance.getDate() != null) {
            existing.setDate(attendance.getDate());
        }

        if (attendance.getCheckInTime() != null) {
            existing.setCheckInTime(attendance.getCheckInTime());
        }

        if (attendance.getCheckOutTime() != null) {
            existing.setCheckOutTime(attendance.getCheckOutTime());
        }

        if (existing.getCheckInTime() != null
                && existing.getCheckOutTime() != null
                && existing.getCheckOutTime()
                        .isBefore(existing.getCheckInTime())) {
            throw new IllegalArgumentException(
                    "Check-out time cannot be before check-in time");
        }

        if (attendance.getStatus() != null
                && !attendance.getStatus().isBlank()) {
            existing.setStatus(normalizeStatus(attendance.getStatus()));
        }

        return attendanceRepository.save(existing);
    }

    @Transactional
    public void deleteAttendance(Long id) {
        validateId(id);

        if (attendanceRepository.existsById(id)) {
            attendanceRepository.deleteById(id);
        }
    }

    @Transactional(readOnly = true)
    public MemberResponse getMemberDetails(Long memberId) {
        validateMemberId(memberId);
        return memberClient.getMemberById(memberId);
    }

    private void validateAttendance(Attendance attendance) {
        if (attendance == null) {
            throw new IllegalArgumentException(
                    "Attendance details are required");
        }

        validateMemberId(attendance.getMemberId());

        if (attendance.getCheckInTime() != null
                && attendance.getCheckOutTime() != null
                && attendance.getCheckOutTime()
                        .isBefore(attendance.getCheckInTime())) {
            throw new IllegalArgumentException(
                    "Check-out time cannot be before check-in time");
        }
    }

    private void verifyMemberExists(Long memberId) {
        validateMemberId(memberId);

        MemberResponse member = memberClient.getMemberById(memberId);

        if (member == null || member.getId() == null) {
            throw new IllegalArgumentException("Member does not exist");
        }
    }

    private void validateMemberId(Long memberId) {
        if (memberId == null || memberId <= 0) {
            throw new IllegalArgumentException(
                    "Valid member ID is required");
        }
    }

    private void validateId(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Valid attendance ID is required");
        }
    }

    private String normalizeStatus(String status) {
        String normalized = status.trim().toUpperCase();

        if (!List.of("PRESENT", "ABSENT", "LATE").contains(normalized)) {
            throw new IllegalArgumentException(
                    "Status must be PRESENT, ABSENT or LATE");
        }

        return normalized;
    }
}
