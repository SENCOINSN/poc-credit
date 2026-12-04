package com.sid.gl.entities;

import java.util.EnumSet;
import java.util.Set;

public enum CreditStatus {
    DRAFT,
    /** Soumise, en attente de vérification KYC (workflow démarré). */
    PENDING_KYC,
    SUBMITTED,
    PENDING,
    UNDER_REVIEW,
    PENDING_ADDITIONAL_INFORMATION,
    AWAITING_DECISION,
    ACCEPTED,
    REJECTED,
    CONTRACTED,
    RELEASED,
    CANCELLED,
    ACCEPTED_KYC,
    REJECTED_KYC;

    /** Statuts clos : une nouvelle demande peut être créée. */
    public static final Set<CreditStatus> TERMINAL = EnumSet.of(
            REJECTED,
            REJECTED_KYC,
            CANCELLED,
            RELEASED
    );

    public boolean isTerminal() {
        return TERMINAL.contains(this);
    }

    /** Demande encore en cours (pas à terme). */
    public boolean isOpen() {
        return !isTerminal();
    }
}
