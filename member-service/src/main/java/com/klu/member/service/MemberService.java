
package com.klu.member.service;

import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.klu.member.entity.Member;
import com.klu.member.repository.MemberRepository;

@Service
public class MemberService {

    private final MemberRepository memberRepository;

    // Supported membership types
    private static final Set<String> VALID_MEMBERSHIP_TYPES =
            Set.of("BASIC", "SILVER", "GOLD", "PLATINUM", "PREMIUM");

    public MemberService(MemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    @Transactional(readOnly = true)
    public List<Member> getAllMembers() {
        return memberRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Member getMemberById(Long id) {
        validateId(id);
        return memberRepository.findById(id).orElse(null);
    }

    @Transactional(readOnly = true)
    public Member getMemberByEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required");
        }

        return memberRepository.findByEmail(email.trim().toLowerCase())
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public List<Member> getMembersByType(String type) {
        validateMembershipType(type);

        return memberRepository.findByMembershipType(
                type.trim().toUpperCase());
    }

    @Transactional
    public Member createMember(Member member) {

        validateMember(member);

        String email = member.getEmail().trim().toLowerCase();

        if (memberRepository.findByEmail(email).isPresent()) {
            throw new IllegalArgumentException(
                    "A member with this email already exists");
        }

        member.setName(member.getName().trim());
        member.setEmail(email);
        member.setPhone(member.getPhone().trim());

        // Membership type is optional during creation.
        if (member.getMembershipType() != null
                && !member.getMembershipType().isBlank()) {

            member.setMembershipType(
                    member.getMembershipType().trim().toUpperCase());
        } else {
            member.setMembershipType(null);
        }

        return memberRepository.save(member);
    }

    @Transactional
    public Member updateMember(Long id, Member member) {

        validateId(id);

        if (member == null) {
            throw new IllegalArgumentException(
                    "Member details are required");
        }

        Member existing = memberRepository.findById(id).orElse(null);

        if (existing == null) {
            return null;
        }

        // Update name
        if (member.getName() != null) {

            if (member.getName().isBlank()) {
                throw new IllegalArgumentException(
                        "Member name cannot be blank");
            }

            existing.setName(member.getName().trim());
        }

        // Update email
        if (member.getEmail() != null) {

            if (member.getEmail().isBlank()
                    || !member.getEmail().matches(
                            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {

                throw new IllegalArgumentException(
                        "Valid email is required");
            }

            String email = member.getEmail().trim().toLowerCase();

            boolean emailExists =
                    memberRepository.findByEmail(email)
                            .filter(found -> !found.getId().equals(id))
                            .isPresent();

            if (emailExists) {
                throw new IllegalArgumentException(
                        "Email is already used by another member");
            }

            existing.setEmail(email);
        }

        // Update phone
        if (member.getPhone() != null) {

            String phone = member.getPhone().trim();

            if (!phone.matches("^\\+?[0-9]{10,15}$")) {
                throw new IllegalArgumentException(
                        "Phone number must contain 10 to 15 digits");
            }

            existing.setPhone(phone);
        }

        // Update membership type
        if (member.getMembershipType() != null) {

            validateMembershipType(member.getMembershipType());

            existing.setMembershipType(
                    member.getMembershipType().trim().toUpperCase());
        }

        // Update age
        if (member.getAge() != null) {

            if (member.getAge() < 18 || member.getAge() > 100) {
                throw new IllegalArgumentException(
                        "Member age must be between 18 and 100");
            }

            existing.setAge(member.getAge());
        }

        return memberRepository.save(existing);
    }

    @Transactional
    public void deleteMember(Long id) {

        validateId(id);

        if (!memberRepository.existsById(id)) {
            throw new IllegalArgumentException(
                    "Member not found with ID: " + id);
        }

        memberRepository.deleteById(id);
    }

    private void validateId(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Valid member ID is required");
        }
    }

    private void validateMember(Member member) {

        if (member == null) {
            throw new IllegalArgumentException(
                    "Member details are required");
        }

        if (member.getName() == null
                || member.getName().isBlank()) {

            throw new IllegalArgumentException(
                    "Member name is required");
        }

        if (member.getEmail() == null
                || !member.getEmail().trim().matches(
                        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {

            throw new IllegalArgumentException(
                    "Valid email is required");
        }

        if (member.getPhone() == null
                || !member.getPhone().trim().matches(
                        "^\\+?[0-9]{10,15}$")) {

            throw new IllegalArgumentException(
                    "Phone number must contain 10 to 15 digits");
        }

        // Membership type is optional, but must be valid if supplied.
        if (member.getMembershipType() != null
                && !member.getMembershipType().isBlank()) {

            validateMembershipType(member.getMembershipType());
        }

        if (member.getAge() != null
                && (member.getAge() < 18 || member.getAge() > 100)) {

            throw new IllegalArgumentException(
                    "Member age must be between 18 and 100");
        }
    }

    private void validateMembershipType(String type) {

        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException(
                    "Membership type is required");
        }

        if (!VALID_MEMBERSHIP_TYPES.contains(
                type.trim().toUpperCase())) {

            throw new IllegalArgumentException(
                    "Invalid membership type. Allowed types: "
                            + VALID_MEMBERSHIP_TYPES);
        }
    }
}
