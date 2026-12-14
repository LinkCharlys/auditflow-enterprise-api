-- Un hallazgo puede referenciar (opcionalmente) el criterio del checklist que lo originó.
ALTER TABLE findings
    ADD COLUMN checklist_item_id BIGINT REFERENCES checklist_items(id);

CREATE INDEX idx_findings_checklist_item_id ON findings(checklist_item_id);
