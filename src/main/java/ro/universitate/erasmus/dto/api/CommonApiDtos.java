package ro.universitate.erasmus.dto.api;

public final class CommonApiDtos {
    private CommonApiDtos() {}

    public record HealthResponse(String status, String service) {}

    public record ErrorResponse(int status, String error, String message, String path) {}
}
