package com.ripple.document;

import java.util.ArrayList;
import java.util.List;

/**
 * Template Method pattern, Abstract Class: the skeleton of every document Ripple prints.
 * <p>
 * {@link #render()} is the <b>template method</b>. It is {@code final}, so a subclass can't change
 * the order of the steps: title, recipient, body, summary and then the optional footer.
 * Subclasses ({@code VolunteerCertificate}, {@code TaxStatement}) only fill in the steps.
 * {@link #footer()} is a <b>hook</b>: empty by default, a subclass may override it.
 */
public abstract class OrganizationDocument {

    /** The template method: the fixed order of the steps. */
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

    /** Hook: an optional last line. Empty by default, so most documents have no footer. */
    protected String footer() {
        return "";
    }
}