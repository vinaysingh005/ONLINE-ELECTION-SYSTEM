package com.election.system.service;

import com.election.system.dto.CandidateDtos.*;
import com.election.system.entity.Candidate;
import com.election.system.entity.ElectionCandidate;
import com.election.system.entity.User;
import com.election.system.entity.enums.CandidateStatus;
import com.election.system.exception.BadRequestException;
import com.election.system.exception.ResourceNotFoundException;
import com.election.system.repository.CandidateRepository;
import com.election.system.repository.ElectionCandidateRepository;
import com.election.system.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class CandidateService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/png", "image/jpeg", "image/jpg", "image/webp"
    );

    private final CandidateRepository candidateRepository;
    private final ElectionCandidateRepository electionCandidateRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final Path uploadRoot;

    public CandidateService(
            CandidateRepository candidateRepository,
            ElectionCandidateRepository electionCandidateRepository,
            UserRepository userRepository,
            AuditLogService auditLogService,
            @Value("${app.upload.dir:./uploads}") String uploadDir
    ) {
        this.candidateRepository = candidateRepository;
        this.electionCandidateRepository = electionCandidateRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @Transactional
    public CandidateDto createCandidate(CandidateRequest request, Long adminUserId) {
        Candidate candidate = new Candidate();
        applyFields(candidate, request);
        candidate = candidateRepository.save(candidate);

        User admin = userRepository.findById(adminUserId).orElse(null);
        auditLogService.log(admin, "CANDIDATE_CREATED", "CANDIDATE", String.valueOf(candidate.getId()),
                "Created candidate '" + candidate.getFullName() + "' (" + candidate.getPartyName() + ")");

        return toDto(candidate);
    }

    @Transactional
    public CandidateDto updateCandidate(Long candidateId, CandidateRequest request, Long adminUserId) {
        Candidate candidate = candidateRepository.findById(candidateId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found with ID " + candidateId));
        applyFields(candidate, request);
        candidate = candidateRepository.save(candidate);

        User admin = userRepository.findById(adminUserId).orElse(null);
        auditLogService.log(admin, "CANDIDATE_UPDATED", "CANDIDATE", String.valueOf(candidate.getId()),
                "Updated candidate '" + candidate.getFullName() + "'");

        return toDto(candidate);
    }

    @Transactional
    public CandidateDto uploadPhoto(Long candidateId, MultipartFile file, Long adminUserId) {
        Candidate candidate = candidateRepository.findById(candidateId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found with ID " + candidateId));

        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please select an image file to upload.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new BadRequestException("Only PNG, JPG, and WebP images are allowed.");
        }

        String ext = switch (contentType.toLowerCase()) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> ".jpg";
        };

        try {
            Path candidatesDir = uploadRoot.resolve("candidates").normalize();
            Files.createDirectories(candidatesDir);
            String filename = "candidate-" + candidateId + "-" + UUID.randomUUID() + ext;
            Path destination = candidatesDir.resolve(filename).normalize();
            if (!destination.startsWith(candidatesDir)) {
                throw new BadRequestException("Invalid upload file path.");
            }
            Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);

            candidate.setPhotoUrl("/uploads/candidates/" + filename);
            candidate = candidateRepository.save(candidate);

            User admin = userRepository.findById(adminUserId).orElse(null);
            auditLogService.log(admin, "CANDIDATE_PHOTO_UPLOADED", "CANDIDATE", String.valueOf(candidateId),
                    "Uploaded profile photo for candidate '" + candidate.getFullName() + "'");

            return toDto(candidate);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded candidate photo.", ex);
        }
    }

    @Transactional
    public void deleteCandidate(Long candidateId, Long adminUserId) {
        Candidate candidate = candidateRepository.findById(candidateId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found with ID " + candidateId));

        List<ElectionCandidate> assignments = electionCandidateRepository.findByCandidateId(candidateId);
        if (!assignments.isEmpty()) {
            throw new BadRequestException("Candidate is assigned to one or more elections. Remove assignments or deactivate the candidate instead.");
        }

        String name = candidate.getFullName();
        candidateRepository.delete(candidate);

        User admin = userRepository.findById(adminUserId).orElse(null);
        auditLogService.log(admin, "CANDIDATE_DELETED", "CANDIDATE", String.valueOf(candidateId),
                "Deleted candidate '" + name + "'");
    }

    @Transactional(readOnly = true)
    public List<CandidateDto> listCandidates() {
        return candidateRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public CandidateDto getCandidate(Long id) {
        Candidate candidate = candidateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found with ID " + id));
        return toDto(candidate);
    }

    private void applyFields(Candidate candidate, CandidateRequest request) {
        candidate.setFullName(request.fullName().trim());
        candidate.setPartyName(request.partyName().trim());
        candidate.setBiography(request.biography() != null ? request.biography().trim() : null);
        candidate.setManifesto(request.manifesto() != null ? request.manifesto().trim() : null);
        if (request.photoUrl() != null && !request.photoUrl().isBlank()) {
            candidate.setPhotoUrl(request.photoUrl().trim());
        }
        candidate.setStatus(request.status() != null ? request.status() : CandidateStatus.ACTIVE);
    }

    public CandidateDto toDto(Candidate candidate) {
        List<CandidateAssignmentSummary> elections = electionCandidateRepository
                .findByCandidateId(candidate.getId())
                .stream()
                .map(ec -> new CandidateAssignmentSummary(
                        ec.getElection().getId(),
                        ec.getElection().getTitle(),
                        ec.getBallotNumber(),
                        ec.getPositionTitle()
                ))
                .toList();

        return new CandidateDto(
                candidate.getId(),
                candidate.getFullName(),
                candidate.getPartyName(),
                candidate.getBiography(),
                candidate.getManifesto(),
                candidate.getPhotoUrl(),
                candidate.getStatus(),
                candidate.getCreatedAt(),
                candidate.getUpdatedAt(),
                elections
        );
    }
}
