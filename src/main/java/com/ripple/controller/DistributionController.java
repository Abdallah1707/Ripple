package com.ripple.controller;

import com.ripple.command.Command;
import com.ripple.command.CommandHistory;
import com.ripple.command.RecordDistributionCommand;
import com.ripple.command.RemoveDistributionCommand;
import com.ripple.logging.ApplicationLogger;
import com.ripple.model.Distribution;
import com.ripple.service.DistributionService;
import com.ripple.service.InputValidator;
import com.ripple.service.ValidationException;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;

/** Handles form input and runs distribution commands through the Command invoker. */
public class DistributionController {

    private final DistributionService service;
    private final CommandHistory history;

    public DistributionController(DistributionService service, CommandHistory history) {
        this.service = service;
        this.history = history;
    }

    public List<Distribution> listDistributions() {
        return service.listDistributions();
    }

    public Result recordDistribution(int beneficiaryId, String item, String quantity, String estimatedValue,
                                     String date, String outcome) {
        try {
            Distribution distribution = new Distribution(0, beneficiaryId, Objects.toString(item, "").trim(),
                    InputValidator.parseInt(quantity, "Quantity"),
                    InputValidator.parseDouble(estimatedValue, "Estimated value"),
                    LocalDate.parse(Objects.toString(date, "").trim()), Objects.toString(outcome, "").trim());
            history.execute(new RecordDistributionCommand(service, distribution));
            return Result.ok("Distribution recorded.");
        } catch (DateTimeParseException e) {
            return Result.fail("Enter the date in YYYY-MM-DD format.");
        } catch (ValidationException e) {
            return Result.fail(e.getMessage());
        } catch (IllegalStateException e) {
            return databaseError(e);
        }
    }

    public Result removeDistribution(int id) {
        try {
            history.execute(new RemoveDistributionCommand(service, id));
            return Result.ok("Distribution removed.");
        } catch (ValidationException e) {
            return Result.fail(e.getMessage());
        } catch (IllegalStateException e) {
            return databaseError(e);
        }
    }

    public boolean canUndo() {
        return history.canUndo();
    }

    public boolean canRedo() {
        return history.canRedo();
    }

    public Result undo() {
        return changeHistory(true);
    }

    public Result redo() {
        return changeHistory(false);
    }

    private Result changeHistory(boolean undo) {
        try {
            Command command = undo ? history.undo() : history.redo();
            if (command == null) {
                return Result.fail(undo ? "Nothing to undo." : "Nothing to redo.");
            }
            return Result.ok((undo ? "Undid " : "Redid ") + command.describe() + ".");
        } catch (ValidationException e) {
            return Result.fail(e.getMessage());
        } catch (IllegalStateException e) {
            return databaseError(e);
        }
    }

    private Result databaseError(IllegalStateException e) {
        ApplicationLogger.getInstance().error(e.getMessage() + " (" + e.getCause() + ")");
        return Result.fail("Could not save the change. Details are in logs/ripple.log.");
    }
}
