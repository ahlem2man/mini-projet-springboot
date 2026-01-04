package com.example.reminderservice.controllers;

public class ReminderRequest {
    private Long taskId;
    private String message;
    private String reminderTime;

    public ReminderRequest() {}

    public ReminderRequest(Long taskId, String message, String reminderTime) {
        this.taskId = taskId;
        this.message = message;
        this.reminderTime = reminderTime;
    }

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getReminderTime() {
        return reminderTime;
    }

    public void setReminderTime(String reminderTime) {
        this.reminderTime = reminderTime;
    }
}
