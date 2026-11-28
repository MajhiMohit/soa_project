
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

    // GET ALL ATTENDANCE RECORDS
    @Transactional(readOnly = true)
    public List<Attendance> getAllAttendance() {
        return attendanceRepository.findAll();
    }

    // GET ATTENDANCE BY ID
    @Transactional(readOnly = true)
    public Attendance getAttendanceById(Long id) {
        validateId(id);

        return attendanceRepository.findById(id).orElse(null);
    }

    // GET ATTENDANCE HISTORY BY MEMBER ID
    @Transactional(readOnly = true)
    public List<Attendance> getAttendanceHistory(Long memberId) {
        validateMemberId(memberId);

        return attendanceRepository.findByMemberId(memberId);
    }

    // KEEP EXISTING METHOD FOR CONTROLLER COMPATIBILITY
    @Transactional(readOnly = true)
    public List<Attendance> getAttendanceByMemberId(Long memberId) {
        return getAttendanceHistory(memberId);
    }

    // GET ATTENDANCE BY DATE
    @Transactional(readOnly = true)
    public List<Attendance> getAttendanceByDate(LocalDate date) {

        if (date == null) {
            throw new IllegalArgumentException("Date is required");
        }

        return attendanceRepository.findByDate(date);
    }

    // CREATE ATTENDANCE
    @Transactional
    public Attendance createAttendance(Attendance attendance) {

        validateAttendance(attendance);

        // Verify member through Member Service using OpenFeign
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

    // UPDATE ATTENDANCE
    @Transactional
    public Attendance updateAttendance(
            Long id,
            Attendance attendance) {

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

            existing.setStatus(
                    normalizeStatus(attendance.getStatus()));
        }

        return attendanceRepository.save(existing);
    }

    // DELETE ATTENDANCE
    @Transactional
    public void deleteAttendance(Long id) {

        validateId(id);

        if (attendanceRepository.existsById(id)) {
            attendanceRepository.deleteById(id);
        }
    }

    // GET MEMBER DETAILS FROM MEMBER SERVICE
    @Transactional(readOnly = true)
    public MemberResponse getMemberDetails(Long memberId) {

        validateMemberId(memberId);

        return memberClient.getMemberById(memberId);
    }

    // VERIFY MEMBER EXISTS THROUGH FEIGN CLIENT
    private void verifyMemberExists(Long memberId) {

        validateMemberId(memberId);

        MemberResponse member =
                memberClient.getMemberById(memberId);

        if (member == null || member.getId() == null) {
            throw new IllegalArgumentException(
                    "Member does not exist");
        }
    }

    // VALIDATE ATTENDANCE INPUT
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

    // VALIDATE MEMBER ID
    private void validateMemberId(Long memberId) {

        if (memberId == null || memberId <= 0) {
            throw new IllegalArgumentException(
                    "Valid member ID is required");
        }
    }

    // VALIDATE ATTENDANCE ID
    private void validateId(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Valid attendance ID is required");
        }
    }

    // VALIDATE ATTENDANCE STATUS
    private String normalizeStatus(String status) {

        String normalized = status.trim().toUpperCase();

        if (!List.of("PRESENT", "ABSENT", "LATE")
                .contains(normalized)) {

            throw new IllegalArgumentException(
                    "Status must be PRESENT, ABSENT or LATE");
        }

        return normalized;
    }
}
