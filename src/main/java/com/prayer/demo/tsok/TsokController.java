package com.prayer.demo.tsok;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/tsoks")
public class TsokController {
    private final TsokService tsokService;

    public TsokController(TsokService tsokService) {
        this.tsokService = tsokService;
    }

    @PostMapping
    public ResponseEntity<TsokCreatedResponse> create(@Valid @RequestBody TsokRequest request) {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        TsokCreatedResponse created = tsokService.create(request, baseUrl);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{shareToken}")
    public TsokResponse getShared(@PathVariable String shareToken) {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        return tsokService.getShared(shareToken, baseUrl);
    }

    @PutMapping("/{shareToken}")
    public TsokResponse update(
            @PathVariable String shareToken,
            @RequestHeader(name = "X-Tsok-Manage-Token", required = false) String manageToken,
            @Valid @RequestBody TsokRequest request) {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        return tsokService.update(shareToken, manageToken, request, baseUrl);
    }

    @DeleteMapping("/{shareToken}")
    public ResponseEntity<Void> delete(
            @PathVariable String shareToken,
            @RequestHeader(name = "X-Tsok-Manage-Token", required = false) String manageToken) {
        tsokService.delete(shareToken, manageToken);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{shareToken}/participants")
    public ResponseEntity<TsokParticipantResponse> createParticipant(@PathVariable String shareToken) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(tsokService.createParticipant(shareToken));
    }

    @GetMapping("/{shareToken}/progress")
    public TsokProgressResponse getProgress(
            @PathVariable String shareToken,
            @RequestHeader(name = "X-Tsok-Participant-Token", required = false) String participantToken) {
        return tsokService.getProgress(shareToken, participantToken);
    }

    @PutMapping("/{shareToken}/progress")
    public TsokProgressResponse updateProgress(
            @PathVariable String shareToken,
            @RequestHeader(name = "X-Tsok-Participant-Token", required = false) String participantToken,
            @Valid @RequestBody TsokProgressRequest request) {
        return tsokService.updateProgress(shareToken, participantToken, request);
    }

    @PostMapping("/{shareToken}/likes/{prayerId}")
    public ResponseEntity<Void> likePrayer(
            @PathVariable String shareToken,
            @PathVariable Long prayerId,
            @RequestHeader(name = "X-Tsok-Participant-Token", required = false) String participantToken) {
        boolean created = tsokService.likePrayer(shareToken, participantToken, prayerId);
        return ResponseEntity.status(created ? HttpStatus.CREATED : HttpStatus.OK).build();
    }
}
