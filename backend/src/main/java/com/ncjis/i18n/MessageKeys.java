package com.ncjis.i18n;

/**
 * Every message key the application can emit, in one place.
 *
 * <p>Referring to constants rather than to string literals means a typo is a
 * compile error instead of a key leaking into a response, and it makes it possible
 * to check at a glance that both {@code messages.properties} and
 * {@code messages_fr.properties} are complete.
 */
public final class MessageKeys {

    private MessageKeys() {
    }

    // --- generic errors -----------------------------------------------
    public static final String ERROR_NOT_FOUND = "error.notFound";
    public static final String ERROR_UNAUTHENTICATED = "error.unauthenticated";
    public static final String ERROR_FORBIDDEN = "error.forbidden";
    public static final String ERROR_VALIDATION = "error.validation";
    public static final String ERROR_CONFLICT = "error.conflict";
    public static final String ERROR_INTERNAL = "error.internal";
    public static final String ERROR_NO_ENDPOINT = "error.noEndpoint";
    public static final String ERROR_MALFORMED_REQUEST = "error.malformedRequest";

    // --- authentication -----------------------------------------------
    public static final String AUTH_INVALID_CREDENTIALS = "auth.invalidCredentials";
    public static final String AUTH_ACCOUNT_DISABLED = "auth.accountDisabled";
    public static final String AUTH_EMAIL_TAKEN = "auth.emailTaken";
    public static final String AUTH_CURRENT_PASSWORD_WRONG = "auth.currentPasswordWrong";
    public static final String AUTH_PASSWORD_MUST_DIFFER = "auth.passwordMustDiffer";
    public static final String AUTH_LOGGED_OUT = "auth.loggedOut";
    public static final String AUTH_PASSWORD_UPDATED = "auth.passwordUpdated";

    // --- users ---------------------------------------------------------
    public static final String USER_UNKNOWN_ROLES = "user.unknownRoles";
    public static final String USER_CANNOT_DROP_OWN_ADMIN = "user.cannotDropOwnAdminRole";
    public static final String USER_CANNOT_DEACTIVATE_SELF = "user.cannotDeactivateSelf";

    // --- reports -------------------------------------------------------
    public static final String REPORT_BELONGS_TO_ANOTHER = "report.belongsToAnotherCitizen";
    public static final String REPORT_ONLY_AUTHOR_EDITS = "report.onlyAuthorMayEdit";
    public static final String REPORT_NOT_EDITABLE = "report.noLongerEditable";
    public static final String REPORT_ALREADY_IN_STATUS = "report.alreadyInStatus";
    public static final String REPORT_INVESTIGATED_NOT_REJECTABLE = "report.investigatedCannotBeRejected";
    public static final String REPORT_NOTIFY_STATUS_CHANGED = "report.notify.statusChanged";
    public static final String REPORT_NOTIFY_NEW = "report.notify.new";

    // --- investigations -------------------------------------------------
    public static final String INVESTIGATION_ALREADY_OPEN = "investigation.alreadyOpenOnReport";
    public static final String INVESTIGATION_REPORT_REJECTED = "investigation.reportRejected";
    public static final String INVESTIGATION_NOT_ON_TEAM = "investigation.notOnTeam";
    public static final String INVESTIGATION_NOT_ELIGIBLE = "investigation.assigneeNotEligible";
    public static final String INVESTIGATION_ASSIGNEE_DISABLED = "investigation.assigneeDisabled";
    public static final String INVESTIGATION_PARTICIPANT_DUPLICATE = "investigation.participantAlreadyOnTeam";
    public static final String INVESTIGATION_NO_REOPEN_AFTER_TRANSFER = "investigation.noReopenAfterTransfer";
    public static final String INVESTIGATION_ALREADY_TRANSFERRED = "investigation.alreadyTransferred";
    public static final String INVESTIGATION_NOT_TRANSFERABLE = "investigation.notTransferable";
    public static final String INVESTIGATION_NO_EVIDENCE = "investigation.noEvidenceToTransfer";
    public static final String INVESTIGATION_SUSPECT_MISMATCH = "investigation.suspectBelongsElsewhere";
    public static final String INVESTIGATION_NOTIFY_ASSIGNED = "investigation.notify.assigned";

    // --- judicial cases --------------------------------------------------
    public static final String CASE_NOT_ASSIGNED = "case.notAssigned";
    public static final String CASE_ALREADY_EXISTS = "case.alreadyExistsForInvestigation";
    public static final String CASE_REOPEN_NEEDS_APPEAL = "case.reopenRequiresAppeal";
    public static final String CASE_DECISION_JUDGE_ONLY = "case.decisionJudgeOnly";
    public static final String CASE_CUSTODIAL_NEEDS_LENGTH = "case.custodialSentenceNeedsLength";
    public static final String CASE_USER_MISSING_ROLE = "case.userMissingRole";
    public static final String CASE_NOTIFY_FILED = "case.notify.filed";
    public static final String CASE_NOTIFY_DECISION = "case.notify.decision";
    public static final String CASE_NOTIFY_HEARING = "case.notify.hearing";

    // --- prisoners -------------------------------------------------------
    public static final String PRISONER_CASE_HAS_RECORD = "prisoner.caseAlreadyHasRecord";
    public static final String PRISONER_SENTENCE_WINDOW = "prisoner.sentenceWindowInvalid";
    public static final String PRISONER_CANNOT_REINCARCERATE = "prisoner.cannotReincarcerate";
    public static final String PRISONER_NO_MOVEMENT_FINAL = "prisoner.noMovementInFinalStatus";
    public static final String PRISONER_TRANSFER_NEEDS_FACILITY = "prisoner.transferNeedsFacility";
    public static final String PRISONER_ALREADY_RELEASED = "prisoner.alreadyReleased";
    public static final String PRISONER_DECEASED_NOT_RELEASABLE = "prisoner.deceasedCannotBeReleased";
    public static final String PRISONER_MOVEMENT_INITIAL_ADMISSION = "prisoner.movement.initialAdmission";
    public static final String PRISONER_MOVEMENT_FACILITY_CHANGED = "prisoner.movement.facilityChanged";

    // --- notifications ----------------------------------------------------
    public static final String NOTIFICATION_BELONGS_TO_ANOTHER = "notification.belongsToAnotherUser";
    public static final String NOTIFICATION_ALL_READ = "notification.allMarkedRead";
}
