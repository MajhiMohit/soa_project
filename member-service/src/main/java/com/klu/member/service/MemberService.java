package com.klu.member.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.klu.member.entity.Member;
import com.klu.member.repository.MemberRepository;

@Service
public class MemberService {

    private final MemberRepository memberRepository;

    public MemberService(MemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    @Transactional(readOnly = true)
    public List<Member> getAllMembers() {
        return memberRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Member getMemberById(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Valid member ID is required");
        }
        return memberRepository.findById(id).orElse(null);
    }

    @Transactional(readOnly = true)
    public Member getMemberByEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required");
        }
        return memberRepository.findByEmail(email.trim()).orElse(null);
    }

    @Transactional(readOnly = true)
    public List<Member> getMembersByType(String type) {
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("Membership type is required");
        }
        return memberRepository.findByMembershipType(type.trim().toUpperCase());
    }

    @Transactional
    public Member createMember(Member member) {
        validateMember(member);
        return memberRepository.save(member);
    }

    @Transactional
    public Member updateMember(Long id, Member member) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Valid member ID is required");
        }
        if (member == null) {
            throw new IllegalArgumentException("Member details are required");
        }

        Member existing = memberRepository.findById(id).orElse(null);

        if (existing != null) {
            if (member.getName() != null && !member.getName().isBlank()) {
                existing.setName(member.getName().trim());
            }
            if (member.getEmail() != null && !member.getEmail().isBlank()) {
                existing.setEmail(member.getEmail().trim());
            }
            if (member.getPhone() != null && !member.getPhone().isBlank()) {
                existing.setPhone(member.getPhone().trim());
            }
            if (member.getMembershipType() != null && !member.getMembershipType().isBlank()) {
                existing.setMembershipType(member.getMembershipType().trim().toUpperCase());
            }
            if (member.getAge() != null) {
                if (member.getAge() <= 0) {
                    throw new IllegalArgumentException("Age must be positive");
                }
                existing.setAge(member.getAge());
            }
            return memberRepository.save(existing);
        }

        return null;
    }

    @Transactional
    public void deleteMember(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Valid member ID is required");
        }
        if (memberRepository.existsById(id)) {
            memberRepository.deleteById(id);
        }
    }

    private void validateMember(Member member) {
        if (member == null) {
            throw new IllegalArgumentException("Member details are required");
        }
        if (member.getName() == null || member.getName().isBlank()) {
            throw new IllegalArgumentException("Member name is required");
        }
        if (member.getEmail() == null || member.getEmail().isBlank()) {
            throw new IllegalArgumentException("Member email is required");
        }
        if (!member.getEmail().contains("@")) {
            throw new IllegalArgumentException("Invalid email format");
        }
        if (member.getPhone() == null || member.getPhone().isBlank()) {
            throw new IllegalArgumentException("Member phone is required");
        }
    }
}
