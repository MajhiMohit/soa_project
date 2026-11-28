package com.klu.attendance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.klu.attendance.client.MemberClient;
import com.klu.attendance.dto.MemberResponse;
import com.klu.attendance.entity.Attendance;
import com.klu.attendance.repository.AttendanceRepository;
import com.klu.attendance.service.AttendanceService;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceTest {

    @Mock
    private AttendanceRepository attendanceRepository;

    @Mock
    private MemberClient memberClient;

    private AttendanceService attendanceService;

    @BeforeEach
    void setUp() {
        attendanceService = new AttendanceService(attendanceRepository, memberClient);
    }

    @Test
    @DisplayName("Should return all attendance records")
    void shouldReturnAllAttendance() {
        Attendance a1 = new Attendance(1L, LocalDate.now(), LocalTime.of(9, 0), LocalTime.of(10, 30), "PRESENT");
        Attendance a2 = new Attendance(2L, LocalDate.now(), LocalTime.of(10, 0), LocalTime.of(11, 30), "LATE");

        when(attendanceRepository.findAll()).thenReturn(List.of(a1, a2));

        List<Attendance> result = attendanceService.getAllAttendance();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getMemberId()).isEqualTo(1L);
        assertThat(result.get(1).getStatus()).isEqualTo("LATE");
        verify(attendanceRepository, times(1)).findAll();
    }

    @Test
    @DisplayName("Should return attendance by ID when found")
    void shouldReturnAttendanceById() {
        Attendance a = new Attendance(1L, LocalDate.now(), LocalTime.of(9, 0), LocalTime.of(10, 30), "PRESENT");
        a.setId(10L);

        when(attendanceRepository.findById(10L)).thenReturn(Optional.of(a));

        Attendance found = attendanceService.getAttendanceById(10L);

        assertThat(found).isNotNull();
        assertThat(found.getId()).isEqualTo(10L);
        assertThat(found.getMemberId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Should retrieve attendance records for a specific member ID")
    void shouldFindAttendanceByMemberId() {
        Attendance a = new Attendance(1L, LocalDate.now(), LocalTime.of(9, 0), LocalTime.of(10, 30), "PRESENT");
        when(attendanceRepository.findByMemberId(1L)).thenReturn(List.of(a));

        List<Attendance> list = attendanceService.getAttendanceByMemberId(1L);

        assertThat(list).hasSize(1);
        assertThat(list.get(0).getMemberId()).isEqualTo(1L);
        verify(attendanceRepository).findByMemberId(1L);
    }

    @Test
    @DisplayName("Should verify member existence via OpenFeign and create attendance")
    void shouldCreateAttendanceSuccessfully() {
        Attendance attendance = new Attendance(1L, null, LocalTime.of(9, 0), LocalTime.of(10, 0), null);

        MemberResponse mockMember = new MemberResponse();
        mockMember.setId(1L);
        mockMember.setName("Alex Mercer");

        when(memberClient.getMemberById(1L)).thenReturn(mockMember);
        when(attendanceRepository.save(any(Attendance.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Attendance created = attendanceService.createAttendance(attendance);

        assertThat(created).isNotNull();
        assertThat(created.getMemberId()).isEqualTo(1L);
        assertThat(created.getDate()).isEqualTo(LocalDate.now());
        assertThat(created.getStatus()).isEqualTo("PRESENT");
        verify(memberClient, times(1)).getMemberById(1L);
        verify(attendanceRepository, times(1)).save(attendance);
    }

    @Test
    @DisplayName("Should throw exception when creating attendance for non-existent member")
    void shouldThrowExceptionWhenMemberNotFound() {
        Attendance attendance = new Attendance(999L, LocalDate.now(), null, null, "PRESENT");

        when(memberClient.getMemberById(999L)).thenReturn(null);

        assertThatThrownBy(() -> attendanceService.createAttendance(attendance))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Member does not exist");

        verify(attendanceRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when check-out time is before check-in time")
    void shouldRejectInvalidTimes() {
        Attendance attendance = new Attendance(1L, LocalDate.now(), LocalTime.of(11, 0), LocalTime.of(9, 0), "PRESENT");

        assertThatThrownBy(() -> attendanceService.createAttendance(attendance))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Check-out time cannot be before check-in time");
    }

    @Test
    @DisplayName("Should delete attendance when record exists")
    void shouldDeleteAttendance() {
        when(attendanceRepository.existsById(5L)).thenReturn(true);
        doNothing().when(attendanceRepository).deleteById(5L);

        attendanceService.deleteAttendance(5L);

        verify(attendanceRepository, times(1)).deleteById(5L);
    }
}
