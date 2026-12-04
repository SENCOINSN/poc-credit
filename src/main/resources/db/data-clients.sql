-- Insertion de 2 clients pour tester les demandes de crédit
-- Base : PostgreSQL (db_credit) — table clients

INSERT INTO clients (
    cin,
    first_name,
    last_name,
    email,
    phone,
    address,
    date_of_birth,
    status,
    created_at,
    updated_at
) VALUES
(
    'AB123456',
    'Ahmed',
    'Benali',
    'ahmed.benali@email.com',
    '0612345678',
    '12 Rue Hassan II, Casablanca',
    DATE '1988-03-15',
    'ACTIF',
    NOW(),
    NOW()
),
(
    'CD789012',
    'Fatima',
    'Zahra',
    'fatima.zahra@email.com',
    '0623456789',
    '45 Avenue Mohammed V, Rabat',
    DATE '1992-07-22',
    'ACTIF',
    NOW(),
    NOW()
)
ON CONFLICT (cin) DO NOTHING;

-- Vérification
-- SELECT id, cin, first_name, last_name, email, status FROM clients ORDER BY id;
