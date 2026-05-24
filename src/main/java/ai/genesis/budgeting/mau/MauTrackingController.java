package ai.genesis.budgeting.mau;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;

/**
 * REST controller exposing the MAU tracking API defined in
 * {@code api-registry/budgeting-platform/mau-tracking-v1.yaml} (DES-001).
 *
 * <p>Endpoints:
 * <ul>
 *   <li>{@code POST /api/v1/mau/activity} — record a qualifying budget action</li>
 *   <li>{@code GET  /api/v1/mau/count}    — retrieve current MAU count</li>
 * </ul>
 *
 * <p>GEN-84 — MAU Tracking
 */
@RestController
@RequestMapping("/api/v1/mau")
public class MauTrackingController {

    private final MauTrackingService mauTrackingService;
    private final Clock clock;

    /**
     * Constructor injection (INV-003).
     *
     * @param mauTrackingService the MAU tracking service
     * @param clock              clock for response timestamps
     */
    public MauTrackingController(final MauTrackingService mauTrackingService,
                                  final Clock clock) {
        this.mauTrackingService = mauTrackingService;
        this.clock = clock;
    }

    /**
     * Record a qualifying budget activity.
     *
     * <p>The raw {@code userId} in the request body is hashed before storage — no PII
     * is persisted. Returns HTTP 201 with the persisted record details.
     *
     * @param request the activity request containing userId and eventType
     * @return 201 Created with the persisted activity record summary
     */
    @PostMapping("/activity")
    public ResponseEntity<Map<String, Object>> recordActivity(
            @RequestBody final RecordActivityRequest request) {

        final MauActivityRecord record = mauTrackingService.recordActivity(
                request.userId(),
                request.eventType()
        );

        final Map<String, Object> body = Map.of(
                "recordId",    record.recordId(),
                "userIdHash",  record.userIdHash(),
                "eventType",   record.eventType().name(),
                "recordedAt",  record.recordedAt().toString()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    /**
     * Get the current MAU count.
     *
     * <p>Returns the number of distinct pseudonymised user hashes that have at least
     * one activity record within the rolling 30-day window. This mirrors the value
     * of the {@code budgeting_mau_active_users_total} Prometheus gauge.
     *
     * @return 200 OK with current MAU count and window metadata
     */
    @GetMapping("/count")
    public ResponseEntity<Map<String, Object>> getMauCount() {
        final long count = mauTrackingService.countActiveUsers();
        final Map<String, Object> body = Map.of(
                "mauCount",    count,
                "windowDays",  30,
                "measuredAt",  clock.instant().toString()
        );
        return ResponseEntity.ok(body);
    }

    /**
     * Handle validation failures from the service layer.
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleValidationError(
            final IllegalArgumentException ex) {
        final Map<String, Object> error = Map.of(
                "error",     ex.getMessage(),
                "timestamp", Instant.now(clock).toString()
        );
        return ResponseEntity.badRequest().body(error);
    }

    // -----------------------------------------------------------------
    // Request record (no-PII contract enforced by service layer)
    // -----------------------------------------------------------------

    /**
     * Request body for {@code POST /api/v1/mau/activity}.
     *
     * <p>The {@code userId} value will be hashed (SHA-256) by the service layer
     * before any storage occurs.
     *
     * @param userId    raw user identifier (hashed before persistence)
     * @param eventType qualifying budget action type
     */
    public record RecordActivityRequest(String userId, MauEventType eventType) {}
}
