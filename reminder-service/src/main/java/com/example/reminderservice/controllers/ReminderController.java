package com.example.reminderservice.controllers;

import com.example.reminderservice.entities.Reminder;
import com.example.reminderservice.repositories.ReminderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/reminders")
public class ReminderController {

    @Autowired
    private ReminderRepository reminderRepository;

    @GetMapping
    public ResponseEntity<List<Reminder>> getAllReminders() {
        List<Reminder> reminders = reminderRepository.findAll();
        return ResponseEntity.ok(reminders);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Reminder> getReminderById(@PathVariable Long id) {
        Optional<Reminder> reminder = reminderRepository.findById(id);
        return reminder.map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Reminder> createReminder(@RequestBody ReminderRequest request) {
        Reminder reminder = new Reminder();
        reminder.setTaskId(request.getTaskId());
        reminder.setDescription(request.getMessage() != null ? request.getMessage() : "");

        if (request.getReminderTime() != null) {
            try {
                DateTimeFormatter formatter = DateTimeFormatter.ISO_DATE_TIME;
                LocalDateTime reminderDate = LocalDateTime.parse(request.getReminderTime(), formatter);
                reminder.setReminderDate(reminderDate);
            } catch (Exception e) {
                try {
                    LocalDateTime reminderDate = LocalDateTime.parse(request.getReminderTime());
                    reminder.setReminderDate(reminderDate);
                } catch (Exception ex) {
                    reminder.setReminderDate(LocalDateTime.now());
                }
            }
        }

        Reminder savedReminder = reminderRepository.save(reminder);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedReminder);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Reminder> updateReminder(@PathVariable Long id, @RequestBody ReminderRequest request) {
        Optional<Reminder> optionalReminder = reminderRepository.findById(id);
        if (optionalReminder.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Reminder reminder = optionalReminder.get();
        if (request.getTaskId() != null) reminder.setTaskId(request.getTaskId());
        if (request.getMessage() != null) reminder.setDescription(request.getMessage());
        if (request.getReminderTime() != null) {
            try {
                LocalDateTime reminderDate = LocalDateTime.parse(request.getReminderTime());
                reminder.setReminderDate(reminderDate);
            } catch (Exception e) {
                // Keep existing date if parsing fails
            }
        }

        Reminder updatedReminder = reminderRepository.save(reminder);
        return ResponseEntity.ok(updatedReminder);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteReminder(@PathVariable Long id) {
        if (!reminderRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        reminderRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/task/{taskId}")
    public ResponseEntity<List<Reminder>> getRemindersByTaskId(@PathVariable Long taskId) {
        List<Reminder> reminders = reminderRepository.findByTaskId(taskId);
        return ResponseEntity.ok(reminders);
    }
}
