package de.hybris.platform.hac.data;

public class InstallerResponseWsDto {
    private String eventId;

    private String message;

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    @Override
    public String toString() {
        return "InstallerResponseWsDto{" +
                "eventId='" + eventId + '\'' +
                ", message='" + message + '\'' +
                '}';
    }
}
