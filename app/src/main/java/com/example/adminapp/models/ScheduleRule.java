package com.example.adminapp.models;

public class ScheduleRule {
    private String label;
    private String start;
    private String end;
    private String days;

    public ScheduleRule() {}

    public ScheduleRule(String label, String start, String end, String days) {
        this.label = label;
        this.start = start;
        this.end = end;
        this.days = days;
    }

    public String getLabel() { return label != null ? label : "Schedule"; }
    public void setLabel(String label) { this.label = label; }

    public String getStart() { return start != null ? start : "08:00"; }
    public void setStart(String start) { this.start = start; }

    public String getEnd() { return end != null ? end : "14:00"; }
    public void setEnd(String end) { this.end = end; }

    public String getDays() { return days != null ? days : "ALL"; }
    public void setDays(String days) { this.days = days; }
}
