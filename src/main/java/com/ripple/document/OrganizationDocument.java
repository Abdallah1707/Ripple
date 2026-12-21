package com.ripple.document;

import java.util.ArrayList;
import java.util.List;

/**
 * Template Method pattern, Abstract Class: every document Ripple prints.
 * Subclasses fill in the steps, but can't change their order.
 */
public abstract class OrganizationDocument {

    /** The template method. It's final so the order never changes. */
    public final String render() {
        List<String> parts = new ArrayList<>();
        parts.add(title());
        parts.add(recipient());
        parts.add(body());
        parts.add(summary());
        String footer = footer();
        if (footer != null && !footer.isEmpty()) {
            parts.add(footer);
        }
        return String.join(System.lineSeparator(), parts);
    }

    /** Step 1: the heading line. */
    protected abstract String title();

    /** Step 2: who the document is for. */
    protected abstract String recipient();

    /** Step 3: the main content, one or more lines. */
    protected abstract String body();

    /** Step 4: the closing figure or sentence. */
    protected abstract String summary();

    /** Hook: an optional last line, empty by default. */
    protected String footer() {
        return "";
    }
}