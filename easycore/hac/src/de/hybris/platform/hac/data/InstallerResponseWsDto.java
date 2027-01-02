package de.hybris.platform.hac.data;

import java.util.List;

public class InstallerResponseWsDto {
    private String eventId;

    private String message;

    /** Each reason why the action was refused. The message has them all in one text */
    private List<String> problems = List.of();

    public List<String> getProblems() {
        return problems;
    }

    public void setProblems(final List<String> problems) {
        this.problems = problems;
    }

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
