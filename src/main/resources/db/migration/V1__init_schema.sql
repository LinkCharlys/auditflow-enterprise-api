CREATE TABLE users (
                       id BIGSERIAL PRIMARY KEY,
                       full_name VARCHAR(120) NOT NULL,
                       email VARCHAR(120) NOT NULL UNIQUE,
                       password VARCHAR(255) NOT NULL,
                       role VARCHAR(30) NOT NULL,
                       active BOOLEAN NOT NULL DEFAULT TRUE,
                       created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                       updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                       created_by VARCHAR(120) NOT NULL DEFAULT 'SYSTEM',
                       updated_by VARCHAR(120) NOT NULL DEFAULT 'SYSTEM'
);

CREATE TABLE audits (
                        id BIGSERIAL PRIMARY KEY,
                        code VARCHAR(15) NOT NULL UNIQUE,
                        name VARCHAR(150) NOT NULL,
                        audited_area VARCHAR(100) NOT NULL,
                        commitment_date DATE NOT NULL,
                        status VARCHAR(30) NOT NULL,
                        escalation_reason VARCHAR(500),
                        lead_auditor_id BIGINT NOT NULL REFERENCES users(id),
                        created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        created_by VARCHAR(120) NOT NULL DEFAULT 'SYSTEM',
                        updated_by VARCHAR(120) NOT NULL DEFAULT 'SYSTEM'
);

CREATE TABLE checklist_items (
                                 id BIGSERIAL PRIMARY KEY,
                                 audit_id BIGINT NOT NULL REFERENCES audits(id) ON DELETE CASCADE,
                                 criterion VARCHAR(255) NOT NULL,
                                 compliant BOOLEAN,
                                 observations VARCHAR(500),
                                 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                 updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                 created_by VARCHAR(120) NOT NULL DEFAULT 'SYSTEM',
                                 updated_by VARCHAR(120) NOT NULL DEFAULT 'SYSTEM'
);

CREATE TABLE findings (
                          id BIGSERIAL PRIMARY KEY,
                          audit_id BIGINT NOT NULL REFERENCES audits(id) ON DELETE CASCADE,
                          title VARCHAR(150) NOT NULL,
                          description TEXT NOT NULL,
                          criticality VARCHAR(20) NOT NULL,
                          status VARCHAR(30) NOT NULL,
                          due_date DATE NOT NULL,
                          responsible_user_id BIGINT NOT NULL REFERENCES users(id),
                          remediation_evidence TEXT,
                          created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                          updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                          created_by VARCHAR(120) NOT NULL DEFAULT 'SYSTEM',
                          updated_by VARCHAR(120) NOT NULL DEFAULT 'SYSTEM'
);

CREATE TABLE audit_trail (
                             id BIGSERIAL PRIMARY KEY,
                             audit_id BIGINT NOT NULL REFERENCES audits(id) ON DELETE CASCADE,
                             action VARCHAR(80) NOT NULL,
                             detail VARCHAR(600) NOT NULL,
                             performed_by VARCHAR(120) NOT NULL,
                             occurred_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_audits_status ON audits(status);
CREATE INDEX idx_findings_audit_id ON findings(audit_id);
CREATE INDEX idx_findings_due_date ON findings(due_date);