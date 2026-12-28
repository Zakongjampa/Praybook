package com.prayer.demo.tsok;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import java.security.Principal;
import java.util.List;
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
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/tsoks")
@Tag(name = "Tsoks", description = "Create and share ordered prayer or book collections.")
public class TsokController {
    private final TsokService tsokService;

    public TsokController(TsokService tsokService) {
        this.tsokService = tsokService;
    }

    @PostMapping
    @Operation(summary = "Create a Tsok", description =
            "Input JSON: {\"name\":\"Morning\",\"type\":\"PRAYER\",\"prayerIds\":[12,4,9]} "
                    + "or {\"name\":\"Books\",\"type\":\"BOOK\",\"bookIds\":[3,1]}. "
                    + "Omitting type preserves the legacy PRAYER request. Each Tsok has 1-100 unique entries of one type. "
                    + "Requires login; an account may own at most 3. Output: 201 with shareUrl, private manageToken, type, and ordered entries.")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<TsokCreatedResponse> create(
            @Valid @RequestBody TsokRequest request,
            Principal principal) {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        TsokCreatedResponse created = tsokService.create(request, baseUrl, principal.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/mine")
    @Operation(summary = "List my Tsoks", description =
            "Requires login. Returns the current user's Tsoks with reusable share tokens. "
                    + "Older Tsoks receive a new link; their original links continue to work.")
    @SecurityRequirement(name = "bearerAuth")
    public List<TsokSummaryResponse> listMine(Principal principal) {
        return tsokService.listMine(principal.getName());
    }

    @DeleteMapping("/mine/{id}")
    @Operation(summary = "Delete my Tsok", description =
            "Requires login and ownership. Permanently removes the Tsok and invalidates its shared links.")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Void> deleteMine(@PathVariable Long id, Principal principal) {
        tsokService.deleteMine(id, principal.getName());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{shareToken}")
    @Operation(summary = "View a shared Tsok", description =
            "Input: shareToken in the path. No login required. Output: name, shareUrl, type, and ordered prayers or books; management token is never returned.")
    public TsokResponse getShared(@PathVariable String shareToken) {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        return tsokService.getShared(shareToken, baseUrl);
    }

    @PutMapping("/{shareToken}")
    @Operation(summary = "Update a Tsok", description =
            "Input: shareToken, X-Tsok-Manage-Token header, and the same typed JSON as creation. "
                    + "Output: updated Tsok and ordered prayers or books.")
    public TsokResponse update(
            @PathVariable String shareToken,
            @Parameter(description = "Private management token returned when the Tsok was created.")
            @RequestHeader(name = "X-Tsok-Manage-Token", required = false) String manageToken,
            @Valid @RequestBody TsokRequest request) {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        return tsokService.update(shareToken, manageToken, request, baseUrl);
    }

    @DeleteMapping("/{shareToken}")
    @Operation(summary = "Delete a Tsok", description =
            "Input: shareToken and X-Tsok-Manage-Token header. Output: 204 No Content.")
    public ResponseEntity<Void> delete(
            @PathVariable String shareToken,
            @Parameter(description = "Private management token returned when the Tsok was created.")
            @RequestHeader(name = "X-Tsok-Manage-Token", required = false) String manageToken) {
        tsokService.delete(shareToken, manageToken);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{shareToken}/participants")
    @Operation(summary = "Start guest participation", description =
            "Input: shareToken in the path; no login or body. Output example: {\"participantToken\":\"<token>\",\"position\":0}.")
    public ResponseEntity<TsokParticipantResponse> createParticipant(@PathVariable String shareToken) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(tsokService.createParticipant(shareToken));
    }

    @GetMapping("/{shareToken}/progress")
    @Operation(summary = "Get guest progress", description =
            "Input: shareToken and X-Tsok-Participant-Token header. Output example: {\"position\":1}.")
    public TsokProgressResponse getProgress(
            @PathVariable String shareToken,
            @Parameter(description = "Participant token returned by the participants endpoint.")
            @RequestHeader(name = "X-Tsok-Participant-Token", required = false) String participantToken) {
        return tsokService.getProgress(shareToken, participantToken);
    }

    @PutMapping("/{shareToken}/progress")
    @Operation(summary = "Save guest progress", description =
            "Input: shareToken, participant token header, and JSON {\"position\":1}. "
                    + "Position is the next entry to read; entry count means complete. Output: saved position.")
    public TsokProgressResponse updateProgress(
            @PathVariable String shareToken,
            @Parameter(description = "Participant token returned by the participants endpoint.")
            @RequestHeader(name = "X-Tsok-Participant-Token", required = false) String participantToken,
            @Valid @RequestBody TsokProgressRequest request) {
        return tsokService.updateProgress(shareToken, participantToken, request);
    }

    @PostMapping("/{shareToken}/likes/{prayerId}")
    @Operation(summary = "Like a prayer in a Tsok", description =
            "Only PRAYER Tsoks support this endpoint. Input: shareToken, prayerId, and participant token header; no body. "
                    + "Output: 201 for a new like, 200 if already liked.")
    public ResponseEntity<Void> likePrayer(
            @PathVariable String shareToken,
            @PathVariable Long prayerId,
            @Parameter(description = "Participant token returned by the participants endpoint.")
            @RequestHeader(name = "X-Tsok-Participant-Token", required = false) String participantToken) {
        boolean created = tsokService.likePrayer(shareToken, participantToken, prayerId);
        return ResponseEntity.status(created ? HttpStatus.CREATED : HttpStatus.OK).build();
    }
}
