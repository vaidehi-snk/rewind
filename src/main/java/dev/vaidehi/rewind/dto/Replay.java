package dev.vaidehi.rewind.dto;

import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

public final class Replay {
    private Replay() {}
    public record Refund(
        @NotNull @Pattern(regexp="[a-zA-Z0-9_-]{1,64}") String deliveryId,
        @NotNull @Pattern(regexp="[a-zA-Z0-9_-]{1,64}") String refundId,
        @Positive @Max(1_000_000_000) long paise) {}

    public record Trace(@Positive @Max(1_000_000_000) long captured,
                        @NotEmpty @Size(max=500) List<@NotNull @Valid Refund> events) {}
    public enum Decision { APPLIED, DUPLICATE, CONFLICT, OVER_LIMIT }
    public record Step(int position, Refund event, Decision decision,
                       Integer originalPosition, long naive, long guarded) {}
    public record Report(int firstDifference, List<Step> steps) {}
    public record Saved(long id, String title, Trace trace, Report report) {}
    public record Rename(@NotBlank @Size(max=70) String title) {}
    public record Summary(long id, String title, long captured) {}
    public record History(List<Summary> items, boolean hasNext) {}
}
