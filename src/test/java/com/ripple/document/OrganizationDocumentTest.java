package com.ripple.document;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.ripple.model.Volunteer;

/** Tests for the Template Method pattern: OrganizationDocument and VolunteerCertificate. */
class OrganizationDocumentTest {

    /** A document that records the order in which the steps are called. */
    private static class Recording extends OrganizationDocument {
        final List<String> calls = new ArrayList<>();

        @Override
        protected String title() {
            calls.add("title");
            return "T";
        }

        @Override
        protected String recipient() {
            calls.add("recipient");
            return "R";
        }

        @Override
        protected String body() {
            calls.add("body");
            return "B";
        }

        @Override
        protected String summary() {
            calls.add("summary");
            return "S";
        }
    }

    @Test
    void theStepsAlwaysRunInTheSameOrder() {
        Recording document = new Recording();

        document.render();
        document.render();

        assertEquals(List.of("title", "recipient", "body", "summary",
                "title", "recipient", "body", "summary"), document.calls);
    }

    @Test
    void renderJoinsTheStepsInOrder() {
        assertEquals(String.join(System.lineSeparator(), "T", "R", "B", "S"), new Recording().render());
    }

    @Test
    void theFooterIsMissingUnlessASubclassAddsIt() {
        Recording plain = new Recording();
        OrganizationDocument withFooter = new Recording() {
            @Override
            protected String footer() {
                return "F";
            }
        };

        assertEquals("", plain.footer());
        assertTrue(plain.render().endsWith("S"));
        assertTrue(withFooter.render().endsWith(System.lineSeparator() + "F"));
    }

    @Test
    void renderCannotBeOverridden() throws NoSuchMethodException {
        Method render = OrganizationDocument.class.getMethod("render");

        assertTrue(Modifier.isFinal(render.getModifiers()));
    }

    @Test
    void theCertificateShowsNameHoursEventsAndSignatureLine() {
        Volunteer sara = new Volunteer(1, "Sara Hassan", "", "", "", "");
        VolunteerCertificate certificate = new VolunteerCertificate(sara, 8, List.of("Food drive", "Book fair"),
                LocalDate.of(2026, 12, 20));

        String text = certificate.render();

        assertTrue(text.startsWith("Certificate of Volunteer Service"), text);
        assertTrue(text.contains("Awarded to: Sara Hassan"), text);
        assertTrue(text.contains("Events helped at: Food drive, Book fair"), text);
        assertTrue(text.contains("Total volunteer hours: 8"), text);
        assertTrue(text.endsWith("Date: 2026-12-20"), text); // the footer hook
        assertTrue(text.contains("Signed:"), text);
    }

    @Test
    void hoursWithADecimalPartAreShownWithoutExtraZeros() {
        assertEquals("2.5", VolunteerCertificate.formatHours(2.5));
        assertEquals("8", VolunteerCertificate.formatHours(8));
        assertFalse(VolunteerCertificate.formatHours(2.25).endsWith("0"));
    }
}