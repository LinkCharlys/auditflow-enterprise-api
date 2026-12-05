INSERT INTO users (full_name, email, password, role, active, created_by) VALUES
                                                                             ('Administrador General', 'admin@auditflow.com', '$2a$10$8.UnVuG9HHgffUDAlk8qfOuVGkqRzgVymGe07xd00DMxs.AQubh4a', 'ROLE_ADMIN', TRUE, 'SYSTEM'),
                                                                             ('Jorge Carlos Vargas', 'carlos.lead@auditflow.com', '$2a$10$8.UnVuG9HHgffUDAlk8qfOuVGkqRzgVymGe07xd00DMxs.AQubh4a', 'ROLE_LEAD_AUDITOR', TRUE, 'SYSTEM'),
                                                                             ('Auditor Junior', 'junior@auditflow.com', '$2a$10$8.UnVuG9HHgffUDAlk8qfOuVGkqRzgVymGe07xd00DMxs.AQubh4a', 'ROLE_JUNIOR_AUDITOR', TRUE, 'SYSTEM'),
                                                                             ('Responsable Área TI', 'ti.area@auditflow.com', '$2a$10$8.UnVuG9HHgffUDAlk8qfOuVGkqRzgVymGe07xd00DMxs.AQubh4a', 'ROLE_AUDITED_AREA', TRUE, 'SYSTEM');

INSERT INTO audits (code, name, audited_area, commitment_date, status, lead_auditor_id, created_by) VALUES
                                                                                                        ('OPE20', 'Auditoría Sistema OPE20', 'Desarrollo Core', '2026-12-20', 'EN_CURSO', 2, 'SYSTEM'),
                                                                                                        ('QUIKEX', 'Auditoría Plataforma Quickex', 'Infraestructura Cloud', '2026-12-01', 'EN_REVISION', 2, 'SYSTEM');

INSERT INTO checklist_items (audit_id, criterion, compliant, observations, created_by) VALUES
                                                                                           (1, 'Control de acceso basado en roles implementado en todos los endpoints', TRUE, 'Verificado en ambiente QA', 'SYSTEM'),
                                                                                           (1, 'Cifrado de contraseñas con BCrypt y políticas de expiración de tokens', FALSE, 'Falta configurar rotación de llaves', 'SYSTEM');

INSERT INTO findings (audit_id, title, description, criticality, status, due_date, responsible_user_id, created_by) VALUES
                                                                                                                        (1, 'Exposición de stacktrace en errores 500', 'Los endpoints devuelven trazas internas de Java ante excepciones no controladas.', 'ALTA', 'ABIERTO', '2026-12-18', 4, 'SYSTEM'),
                                                                                                                        (2, 'Falta de respaldo automatizado en base de datos', 'No existe política de snapshots diarios configurada en producción.', 'CRITICA', 'ABIERTO', '2026-12-02', 4, 'SYSTEM');

INSERT INTO audit_trail (audit_id, action, detail, performed_by) VALUES
                                                                     (1, 'CREACION_AUDITORIA', 'Auditoría OPE20 creada e iniciada.', 'carlos.lead@auditflow.com'),
                                                                     (2, 'CREACION_AUDITORIA', 'Auditoría QUIKEX creada.', 'carlos.lead@auditflow.com');