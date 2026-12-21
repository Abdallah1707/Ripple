package com.ripple.view;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests which screens each role gets. No window is opened, so it also runs without a display. */
class MainFrameTest {

    @Test
    void anAdminSeesEveryScreen() {
        assertEquals(List.of("Dashboard", "Donations", "Volunteers", "Events", "Beneficiaries", "Communication",
                "Lookup Management", "Users", "Reports"), MainFrame.screensFor(true));
    }

    @Test
    void staffDontSeeUsersOrReports() {
        assertEquals(List.of("Dashboard", "Donations", "Volunteers", "Events", "Beneficiaries", "Communication",
                "Lookup Management"), MainFrame.screensFor(false));
    }
}
