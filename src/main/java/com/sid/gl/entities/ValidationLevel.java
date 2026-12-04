package com.sid.gl.entities;

/**
 * Niveaux de validation alignés sur les profils métier du workflow.
 */
public enum ValidationLevel {
    KYC,
    ADVISOR,
    MANAGER;

    public ValidationLevel next() {
        return switch (this) {
            case KYC -> ADVISOR;
            case ADVISOR -> MANAGER;
            case MANAGER -> null;
        };
    }
}
