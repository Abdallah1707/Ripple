package com.ripple.command;

import com.ripple.model.Distribution;
import com.ripple.service.DistributionService;

/** Concrete Command that removes a distribution and remembers the deleted row. */
public class RemoveDistributionCommand implements Command {

    private final DistributionService service;
    private final int id;
    private Distribution removed;

    public RemoveDistributionCommand(DistributionService service, int id) {
        this.service = service;
        this.id = id;
    }

    @Override
    public void execute() {
        removed = service.remove(id);
    }

    @Override
    public void undo() {
        service.record(removed);
    }

    @Override
    public String describe() {
        return "distribution removal";
    }
}
