package com.ripple.controller;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import com.ripple.document.VolunteerCertificate;
import com.ripple.logging.ApplicationLogger;
import com.ripple.model.Volunteer;
import com.ripple.model.VolunteerHours;
import com.ripple.repository.VolunteerRepository;
import com.ripple.service.InputValidator;
import com.ripple.service.ValidationException;
import com.ripple.service.VolunteerService;

/**
 * Controller for the Volunteers screen.
 */
public class VolunteerController {

    private final VolunteerRepository volunteerRepository;
    private final VolunteerService volunteerService;

    /** Creates the controller. */
    public VolunteerController(VolunteerRepository volunteerRepository, VolunteerService volunteerService) {
        this.volunteerRepository = volunteerRepository;
        this.volunteerService = volunteerService;
    }

    /** All volunteers sorted by name. */
    public List<Volunteer> listVolunteers() {
        return volunteerRepository.findAll();
    }

    /** Adds a volunteer if id is null, otherwise updates it. */
    public Result saveVolunteer(Integer id, String name, String email, String phone, String skills,
                                String availability) {
        boolean adding = id == null;
        try {
            String cleanName = InputValidator.requireText(name, "Name", 1, 100);
            Volunteer volunteer = new Volunteer(adding ? 0 : id, cleanName, InputValidator.optionalEmail(email),
                    InputValidator.optionalPhone(phone), clean(skills), clean(availability));
            if (adding) {
                volunteerRepository.insert(volunteer);
            } else {
                volunteerRepository.update(volunteer);
            }
            String message = "Volunteer '" + cleanName + "' " + (adding ? "added" : "updated");
            ApplicationLogger.getInstance().info(message);
            return Result.ok(message);
        } catch (ValidationException e) {
            return Result.fail(e.getMessage());
        } catch (IllegalStateException e) {
            ApplicationLogger.getInstance().error(e.getMessage());
            return Result.fail("Could not save the volunteer because of a database error. "
                    + "Details are in logs/ripple.log.");
        }
    }

    /** Deletes a volunteer and their event assignments. */
    public Result deleteVolunteer(int id) {
        try {
            String name = volunteerRepository.findAll().stream().filter(v -> v.getId() == id)
                    .map(Volunteer::getName).findFirst().orElse("");
            volunteerRepository.delete(id);
            String message = "Volunteer '" + name + "' deleted";
            ApplicationLogger.getInstance().info(message);
            return Result.ok(message);
        } catch (IllegalStateException e) {
            ApplicationLogger.getInstance().error(e.getMessage());
            return Result.fail("Could not delete the volunteer because of a database error. "
                    + "Details are in logs/ripple.log.");
        }
    }

    /** Assigns a volunteer to an event. Assigning twice does nothing. */
    public Result assignToEvent(int volunteerId, int eventId) {
        if (volunteerId <= 0) {
            return Result.fail("Please choose a volunteer");
        }
        if (eventId <= 0) {
            return Result.fail("Please choose an event");
        }
        try {
            boolean alreadyAssigned = volunteerRepository.findByEvent(eventId).stream()
                    .anyMatch(v -> v.getId() == volunteerId);
            if (alreadyAssigned) {
                return Result.fail("This volunteer is already assigned to that event");
            }
            volunteerRepository.assignToEvent(volunteerId, eventId);
            String message = "Volunteer assigned to the event";
            ApplicationLogger.getInstance().info(message);
            return Result.ok(message);
        } catch (IllegalStateException e) {
            ApplicationLogger.getInstance().error(e.getMessage());
            return Result.fail("Could not assign the volunteer because of a database error. "
                    + "Details are in logs/ripple.log.");
        }
    }

    /** The hours of a volunteer, newest first. */
    public List<VolunteerHours> listHours(int volunteerId) {
        return volunteerService.listHours(volunteerId);
    }

    /** Total logged hours of a volunteer. */
    public double totalHours(int volunteerId) {
        return volunteerService.totalHours(volunteerId);
    }

    /** Logs hours for a volunteer. An eventId of 0 or less means no event. */
    public Result logHours(int volunteerId, int eventId, String hours, String date, String notes) {
        if (volunteerId <= 0) {
            return Result.fail("Select a volunteer in the table first");
        }
        try {
            double amount = InputValidator.parseDouble(hours, "Hours");
            LocalDate day = LocalDate.parse(date == null ? "" : date.trim());
            VolunteerHours saved = volunteerService.logHours(volunteerId, eventId > 0 ? eventId : null, amount,
                    day, notes);
            String message = "Logged " + saved.hours() + " hours";
            ApplicationLogger.getInstance().info(message + " for volunteer #" + volunteerId);
            return Result.ok(message);
        } catch (DateTimeParseException e) {
            return Result.fail("Enter the date in YYYY-MM-DD format");
        } catch (ValidationException e) {
            return Result.fail(e.getMessage());
        } catch (IllegalStateException e) {
            ApplicationLogger.getInstance().error(e.getMessage());
            return Result.fail("Could not log the hours because of a database error. "
                    + "Details are in logs/ripple.log.");
        }
    }

    /** Builds a volunteer's certificate. If it works, the message is the certificate text. */
    public Result getCertificate(int volunteerId) {
        try {
            VolunteerCertificate certificate = volunteerService.buildCertificate(volunteerId);
            ApplicationLogger.getInstance().info("Certificate created for '"
                    + certificate.getVolunteer().getName() + "'");
            return Result.ok(certificate.render());
        } catch (ValidationException e) {
            return Result.fail(e.getMessage());
        } catch (IllegalStateException e) {
            ApplicationLogger.getInstance().error(e.getMessage());
            return Result.fail("Could not create the certificate because of a database error. "
                    + "Details are in logs/ripple.log.");
        }
    }

    private static String clean(String text) {
        return text == null ? "" : text.trim();
    }
}