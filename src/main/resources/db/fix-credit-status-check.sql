-- Hibernate ddl-auto=update ne met pas à jour les CHECK PostgreSQL quand on ajoute une valeur d'enum.
-- Exécuter une fois après ajout de PENDING_KYC (et futurs statuts).

ALTER TABLE credit_applications DROP CONSTRAINT IF EXISTS credit_applications_status_check;

ALTER TABLE credit_applications
    ADD CONSTRAINT credit_applications_status_check
    CHECK (status IN (
        'DRAFT',
        'PENDING_KYC',
        'SUBMITTED',
        'PENDING',
        'UNDER_REVIEW',
        'PENDING_ADDITIONAL_INFORMATION',
        'AWAITING_DECISION',
        'ACCEPTED',
        'REJECTED',
        'CONTRACTED',
        'RELEASED',
        'CANCELLED',
        'ACCEPTED_KYC',
        'REJECTED_KYC'
    ));
