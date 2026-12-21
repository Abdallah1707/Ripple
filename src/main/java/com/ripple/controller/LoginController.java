package com.ripple.controller;

import com.ripple.logging.ApplicationLogger;
import com.ripple.model.User;
import com.ripple.service.AuthenticationService;
import com.ripple.service.Session;
import com.ripple.service.ValidationException;

/** Controller for the login window. A good login is saved in the {@link Session}. */
public class LoginController {

    private final AuthenticationService authentication;
    private final Session session;
    private final ApplicationLogger logger = ApplicationLogger.getInstance();

    /** Creates the controller. */
    public LoginController(AuthenticationService authentication, Session session) {
        this.authentication = authentication;
        this.session = session;
    }

    /** Tries to log in. */
    public Result logIn(String username, char[] password) {
        try {
            User user = authentication.authenticate(username, password);
            session.logIn(user);
            logger.info(user.username() + " logged in");
            return Result.ok("Logged in as " + user.username() + " (" + user.role().getLabel() + ").");
        } catch (ValidationException e) {
            // the typed name isn't logged, people sometimes type their password there by mistake
            logger.info("A login attempt failed");
            return Result.fail(e.getMessage());
        } catch (IllegalStateException e) {
            logger.error(e.getMessage() + " (" + e.getCause() + ")");
            return Result.fail("Could not log in. Details are in logs/ripple.log.");
        }
    }
}
