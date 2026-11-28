
package com.klu.subscription.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "attendance-service")
public interface AttendanceClient {

    @GetMapping("/attendance/member/{memberId}")
    Object getMemberDetails(@PathVariable("memberId") Long memberId);

}
