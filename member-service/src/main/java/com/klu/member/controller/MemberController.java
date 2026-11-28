
package com.klu.member.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import com.klu.member.entity.Member;
import com.klu.member.service.MemberService;

@RestController
@RequestMapping("/members")
public class MemberController {

    private final MemberService memberService;

    @Value("${server.port}")
    private String serverPort;

    public MemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    private <T> ResponseEntity<T> withInstanceHeader(
            ResponseEntity<T> response) {

        return ResponseEntity.status(response.getStatusCode())
                .header("X-Served-By", "member-service:" + serverPort)
                .body(response.getBody());
    }

    @GetMapping
    public ResponseEntity<List<Member>> getAllMembers() {

        List<Member> members = memberService.getAllMembers();

        return ResponseEntity.ok()
                .header("X-Served-By", "member-service:" + serverPort)
                .body(members);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Member> getMemberById(
            @PathVariable Long id) {

        Member member = memberService.getMemberById(id);

        if (member == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok()
                .header("X-Served-By", "member-service:" + serverPort)
                .body(member);
    }

    @GetMapping("/search/email")
    public ResponseEntity<Member> getMemberByEmail(
            @RequestParam String email) {

        Member member = memberService.getMemberByEmail(email);

        if (member == null) {
            return ResponseEntity.notFound().build();
        }

        return withInstanceHeader(ResponseEntity.ok(member));
    }

    @GetMapping("/search/type")
    public ResponseEntity<List<Member>> getMembersByType(
            @RequestParam String type) {

        List<Member> members = memberService.getMembersByType(type);

        return withInstanceHeader(ResponseEntity.ok(members));
    }

    @PostMapping
    public ResponseEntity<Member> createMember(
            @Valid @RequestBody Member member) {

        Member created = memberService.createMember(member);

        return ResponseEntity.status(HttpStatus.CREATED)
                .header("X-Served-By", "member-service:" + serverPort)
                .body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Member> updateMember(
            @PathVariable Long id,
            @Valid @RequestBody Member member) {

        Member updated = memberService.updateMember(id, member);

        if (updated == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok()
                .header("X-Served-By", "member-service:" + serverPort)
                .body(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMember(
            @PathVariable Long id) {

        memberService.deleteMember(id);

        return ResponseEntity.noContent()
                .header("X-Served-By", "member-service:" + serverPort)
                .build();
    }
}
