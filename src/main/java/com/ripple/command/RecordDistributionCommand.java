package com.ripple.command;

import com.ripple.model.Distribution;
import com.ripple.service.DistributionService;

/** Concrete Command that records a distribution and remembers its id. */
public class RecordDistributionCommand implements Command {

    private final DistributionService service;
    private Distribution distribution;

    public RecordDistributionCommand(DistributionService service, Distribution distribution) {
        this.service = service;
        this.distribution = distribution;
    }

    @Override
    public void execute() {
        distribution = service.record(distribution);
    }

    @Override
    public void undo() {
        service.remove(distribution.id());
    }

    @Override
    public String describe() {
        return "distribution recording";
    }
}
