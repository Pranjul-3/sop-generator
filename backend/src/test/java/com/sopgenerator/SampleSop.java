package com.sopgenerator;

import com.sopgenerator.domain.SopContent;
import com.sopgenerator.domain.SopDocument;
import com.sopgenerator.domain.SopMetadata;
import java.time.LocalDate;
import java.util.List;

/** Test fixture. */
public final class SampleSop {

    private SampleSop() {}

    public static SopDocument create() {
        LocalDate date = LocalDate.of(2026, 11, 5);
        SopMetadata meta = new SopMetadata("Reset User MFA Methods", "042", "Example Client", "1.0", date,
                "C1 (Internal)",
                new SopMetadata.Signatory("Owner Name", "IT Manager", date),
                new SopMetadata.Signatory("Approver Name", "Head of IT", date),
                List.of(new SopMetadata.Revision("1.0", date, "Initial draft", "Author Name")),
                "Identity and Access", "Multifactor Authentication");
        SopContent content = new SopContent(
                List.of("Defines how to reset multifactor authentication (MFA) methods."),
                new SopContent.Scope(List.of("Service Desk team"), List.of("Guest accounts")),
                List.of(new SopContent.Definition("MFA", "Multifactor authentication")),
                List.of(new SopContent.Responsibility("Service Desk Engineer", List.of("Verify identity", "Reset methods"))),
                List.of("Resetting the wrong account locks out a valid user."),
                List.of("Access to the Microsoft Entra admin center"),
                List.of("Microsoft Entra ID administration training"),
                List.of("Authentication Administrator role"),
                List.of("Perform on request within 4 business hours."),
                List.of(new SopContent.ProcedureSection("Reset MFA", List.of(
                        new SopContent.ProcedureStep("Sign in to the Microsoft Entra admin center.", List.of(), null),
                        new SopContent.ProcedureStep("Browse to Users and select the target user.",
                                List.of("Select Authentication methods.", "Select Require re-register MFA."),
                                "Confirm the user's identity first.")))),
                List.of("Confirm the user can register new methods."),
                List.of("Record the issue in the service management tool and escalate to the team lead."),
                List.of(new SopContent.Metric("Requests completed within SLA", "Monthly")),
                List.of(),
                List.of(new SopContent.Reference("Manage user authentication methods",
                        "https://learn.microsoft.com/entra/identity/authentication/howto-mfa-userdevicesettings")));
        return new SopDocument(meta, content);
    }
}
