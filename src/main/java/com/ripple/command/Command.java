package com.ripple.command;

/** Command pattern interface for an action that can be undone. */
public interface Command {

    void execute();

    void undo();

    String describe();
}
