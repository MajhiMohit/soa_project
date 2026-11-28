
package com.klu.subscription.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.klu.subscription.dto.AttendanceResponse;

@FeignClient(name = "attendance-service")
public interface AttendanceClient {

    // Fetch attendance history from Attendance Service
    @GetMapping("/attendance/history/{memberId}")
    List<AttendanceResponse> getAttendanceHistory(
            @PathVariable("memberId") Long memberId);
}
