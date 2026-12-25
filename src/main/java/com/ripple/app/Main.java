package com.ripple.app;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import com.formdev.flatlaf.FlatLightLaf;
import com.ripple.command.CommandHistory;
import com.ripple.communication.CommunicationService;
import com.ripple.communication.CommunicationStrategy;
import com.ripple.communication.EmailStrategy;
import com.ripple.communication.SmsStrategy;
import com.ripple.communication.SocialMediaStrategy;
import com.ripple.communication.WhatsAppAdapter;
import com.ripple.communication.WhatsAppGateway;
import com.ripple.controller.BeneficiaryController;
import com.ripple.controller.CommunicationController;
import com.ripple.controller.DashboardController;
import com.ripple.controller.DistributionController;
import com.ripple.controller.DonationController;
import com.ripple.controller.EventController;
import com.ripple.controller.LoginController;
import com.ripple.controller.LookupController;
import com.ripple.controller.PaymentController;
import com.ripple.controller.ReportController;
import com.ripple.controller.Result;
import com.ripple.controller.UserController;
import com.ripple.controller.VolunteerController;
import com.ripple.facade.ImpactReportFacade;
import com.ripple.factory.CashDonationFactory;
import com.ripple.factory.ChequeDonationFactory;
import com.ripple.factory.DonationFactory;
import com.ripple.factory.InKindDonationFactory;
import com.ripple.factory.OnlineDonationFactory;
import com.ripple.logging.ApplicationLogger;
import com.ripple.model.ContactChannel;
import com.ripple.model.DonationMethod;
import com.ripple.model.DonationType;
import com.ripple.model.EventCategory;
import com.ripple.observer.AttendeeNotificationObserver;
import com.ripple.observer.DonationLogObserver;
import com.ripple.observer.DonorNotificationObserver;
import com.ripple.observer.ReceiptObserver;
import com.ripple.payment.CardGateway;
import com.ripple.payment.CardPaymentAdapter;
import com.ripple.payment.PaymentMethod;
import com.ripple.payment.PaymentProcessor;
import com.ripple.payment.WalletGateway;
import com.ripple.payment.WalletPaymentAdapter;
import com.ripple.proxy.UserManagementProxy;
import com.ripple.repository.BeneficiaryRepository;
import com.ripple.repository.Database;
import com.ripple.repository.DistributionRepository;
import com.ripple.repository.DonationRepository;
import com.ripple.repository.DonationTypeRepository;
import com.ripple.repository.DonorRepository;
import com.ripple.repository.EventCategoryRepository;
import com.ripple.repository.EventRepository;
import com.ripple.repository.MessageLogRepository;
import com.ripple.repository.PaymentRepository;
import com.ripple.repository.ReceiptRepository;
import com.ripple.repository.UserRepository;
import com.ripple.repository.VolunteerHoursRepository;
import com.ripple.repository.VolunteerRepository;
import com.ripple.service.AuthenticationService;
import com.ripple.service.DistributionService;
import com.ripple.service.DonationService;
import com.ripple.service.EventService;
import com.ripple.service.LookupService;
import com.ripple.service.PasswordHasher;
import com.ripple.service.PaymentService;
import com.ripple.service.ReminderService;
import com.ripple.service.Session;
import com.ripple.service.UserService;
import com.ripple.service.VolunteerService;
import com.ripple.view.BeneficiariesPanel;
import com.ripple.view.CommunicationPanel;
import com.ripple.view.DashboardPanel;
import com.ripple.view.DistributionsPanel;
import com.ripple.view.DonationsPanel;
import com.ripple.view.EventsPanel;
import com.ripple.view.LoginDialog;
import com.ripple.view.LookupPanel;
import com.ripple.view.MainFrame;
import com.ripple.view.ReportsPanel;
import com.ripple.view.UsersPanel;
import com.ripple.view.VolunteersPanel;

/**
 * Starts the app and creates all the main objects.
 * Order: database, factories and repositories, strategies, services, observers,
 * controllers, then the window and its screens.
 */
public final class Main {

    private Main() {
        // no instances
    }

    /** Starts Ripple. */
    public static void main(String[] args) {
        useFlatLookAndFeel();

        // ---- Model ----
        // Section 1: database and lookups
        Database database = Database.fromEnvironment();
        try {
            database.initialize();
        } catch (IllegalStateException e) {
            // can't run without the database, so show the error and quit
            JOptionPane.showMessageDialog(null, "Ripple could not open its database.\n\n" + e.getMessage(),
                    "Ripple", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
            return;
        }

        // Phase 2 - Section 1: login, roles and users
        PasswordHasher passwordHasher = new PasswordHasher();
        UserRepository userRepository = new UserRepository(database);
        UserService userService = new UserService(userRepository, passwordHasher);
        userService.createDemoAdminIfNoUsers(); // so someone can log in on the first run
        Session session = new Session();
        LoginController loginController =
                new LoginController(new AuthenticationService(userRepository, passwordHasher), session);
        // the controller only gets the proxy, never the real service
        UserController userController =
                new UserController(new UserManagementProxy(userService, session), session);

        // Section 1: lookups
        LookupService<DonationType> donationTypeService =
                new LookupService<>(new DonationTypeRepository(database), "Donation type");
        LookupService<EventCategory> eventCategoryService =
                new LookupService<>(new EventCategoryRepository(database), "Event category");

        // Section 2: donations
        // one factory per donation method

        Map<DonationMethod, DonationFactory> donationFactories = new EnumMap<>(DonationMethod.class);
        DonationFactory[] creators = {new CashDonationFactory(), new OnlineDonationFactory(),
                new InKindDonationFactory(), new ChequeDonationFactory()};
        for (DonationFactory creator : creators) {
            donationFactories.put(creator.getMethod(), creator);
        }
        DonorRepository donorRepository = new DonorRepository(database);
        DonationRepository donationRepository = new DonationRepository(database, donationFactories);
        DonationService donationService = new DonationService(donationFactories, donorRepository,
                donationRepository, new DonationTypeRepository(database));
        // observers
        donationService.registerObserver(new DonationLogObserver());
        // Section 3: receipts
        ReceiptRepository receiptRepository = new ReceiptRepository(database);
        donationService.registerObserver(new ReceiptObserver(receiptRepository));
        // Phase 2 - payment module: one adapter per payment company
        Map<PaymentMethod, PaymentProcessor> paymentProcessors = Map.of(
                PaymentMethod.CARD, new CardPaymentAdapter(new CardGateway()),
                PaymentMethod.WALLET, new WalletPaymentAdapter(new WalletGateway()));
        PaymentService paymentService =
                new PaymentService(paymentProcessors, new PaymentRepository(database), donationService);
        // Section 4: volunteers, events, beneficiaries
        VolunteerRepository volunteerRepository = new VolunteerRepository(database);
        EventRepository eventRepository = new EventRepository(database);
        // Phase 2 - Section 4: event stages, tickets and attendance
        EventService eventService = new EventService(eventRepository);
        BeneficiaryRepository beneficiaryRepository = new BeneficiaryRepository(database);

        // Phase 2 - Section 2
        DistributionRepository distributionRepository = new DistributionRepository(database);
        DistributionService distributionService = new DistributionService(distributionRepository, beneficiaryRepository);
        DistributionController distributionController =
                new DistributionController(distributionService, new CommandHistory());
        VolunteerHoursRepository volunteerHoursRepository = new VolunteerHoursRepository(database);
        VolunteerService volunteerService = new VolunteerService(volunteerRepository,
                volunteerHoursRepository, eventRepository);

        // Section 5: communication

        // Phase 2 - Section 5: WhatsApp adapter and reminders
        // the adapter lets the WhatsApp gateway work like any other channel
        Map<ContactChannel, CommunicationStrategy> strategies =
                Map.of(ContactChannel.EMAIL, new EmailStrategy(), ContactChannel.SMS, new SmsStrategy(),
                        ContactChannel.SOCIAL, new SocialMediaStrategy(),
                        ContactChannel.WHATSAPP, new WhatsAppAdapter(new WhatsAppGateway()));
        MessageLogRepository messageLogRepository = new MessageLogRepository(database);
        CommunicationService communicationService = new CommunicationService(messageLogRepository);
        // donor thank-you is on by default, the checkbox can turn it off
        DonorNotificationObserver donorNotifier = new DonorNotificationObserver(communicationService, strategies);
        donationService.registerObserver(donorNotifier);
        // tell attendees when an event's date or location changes
        // it has its own CommunicationService so it doesn't change the one the screen uses
        eventService.registerObserver(new AttendeeNotificationObserver(eventRepository,
                new CommunicationService(messageLogRepository),
                List.of(strategies.get(ContactChannel.EMAIL), strategies.get(ContactChannel.SMS))));

        // ---- Controllers ----
        // Section 1
        LookupController lookupController = new LookupController(donationTypeService, eventCategoryService);
        // Section 2/3
        DonationController donationController =
                new DonationController(donationService, receiptRepository, donorNotifier);
        PaymentController paymentController = new PaymentController(paymentService);
        // Section 4
        VolunteerController volunteerController = new VolunteerController(volunteerRepository, volunteerService);
        EventController eventController = new EventController(eventService, eventRepository, volunteerRepository);
        BeneficiaryController beneficiaryController = new BeneficiaryController(beneficiaryRepository);
        // Section 5
        CommunicationController communicationController = new CommunicationController(communicationService,
                strategies, donorRepository, volunteerRepository, beneficiaryRepository, eventRepository,
                messageLogRepository,
                // its own service, so the channel chosen on the screen doesn't change
                new ReminderService(eventRepository, new CommunicationService(messageLogRepository)));
        // Section 6
        DashboardController dashboardController = new DashboardController(donorRepository, donationRepository,
                volunteerRepository, eventRepository, beneficiaryRepository);
        // Phase 2 - Section 6: yearly report, Admins only
        ReportController reportController = new ReportController(
                new ImpactReportFacade(donationRepository, eventRepository, distributionRepository,
                        volunteerHoursRepository),
                session::isAdmin);

        // log this before the window opens so it shows on the dashboard
        ApplicationLogger.getInstance().info("Ripple started");

        // Swing objects have to be created on the UI thread
        SwingUtilities.invokeLater(() -> {
            // Phase 2 - Section 1: log in before the main window opens
            Result login = new LoginDialog(loginController).showAndWait();
            if (login == null) {
                System.exit(0); // the login window was closed
                return;
            }
            MainFrame frame = new MainFrame(session.isAdmin());
            frame.getStatusBar().showResult(login);

            if (session.isAdmin()) {
                // Phase 2 - Section 1: Users
                frame.addScreen(MainFrame.USERS, new UsersPanel(userController, frame.getStatusBar()));

                // Phase 2 - Section 6: Reports
                frame.addScreen(MainFrame.REPORTS, new ReportsPanel(reportController, frame.getStatusBar()));
            }

            // ---- Screens ----
            // Section 1
            frame.addScreen(MainFrame.LOOKUPS, new LookupPanel(lookupController, frame.getStatusBar()));
            // Section 2
            frame.addScreen(MainFrame.DONATIONS,
                    new DonationsPanel(donationController, paymentController, lookupController, frame.getStatusBar()));
            // Section 4
            frame.addScreen(MainFrame.VOLUNTEERS,
                    new VolunteersPanel(volunteerController, eventController, frame.getStatusBar()));
            frame.addScreen(MainFrame.EVENTS,
                    new EventsPanel(eventController, lookupController, frame.getStatusBar()));
            frame.addScreen(MainFrame.BENEFICIARIES,
                    new BeneficiariesPanel(beneficiaryController,
                            new DistributionsPanel(beneficiaryController, distributionController, frame.getStatusBar()),
                            frame.getStatusBar()));
            // Section 5
            frame.addScreen(MainFrame.COMMUNICATION,
                    new CommunicationPanel(communicationController, eventController, frame.getStatusBar()));
            // Section 6
            frame.addScreen(MainFrame.DASHBOARD, new DashboardPanel(dashboardController));
            frame.setVisible(true);
        });
    }

    /** Uses the FlatLaf theme with a slightly bigger font. */
    private static void useFlatLookAndFeel() {
        if (!FlatLightLaf.setup()) {
            // the default Swing look still works
            ApplicationLogger.getInstance().error("Could not use the FlatLaf look and feel");
            return;
        }
        UIManager.put("Button.arc", 8);
        UIManager.put("Component.arc", 8);
        UIManager.put("TextComponent.arc", 8);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("defaultFont", UIManager.getFont("defaultFont").deriveFont(13f));
    }
}
