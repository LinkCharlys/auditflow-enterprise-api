CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- Contraseña de desarrollo para usuarios semilla: AuditFlow2026*
UPDATE users
SET password = crypt('AuditFlow2026*', gen_salt('bf', 10))
WHERE email IN (
                'admin@auditflow.com',
                'carlos.lead@auditflow.com',
                'junior@auditflow.com',
                'ti.area@auditflow.com'
    );