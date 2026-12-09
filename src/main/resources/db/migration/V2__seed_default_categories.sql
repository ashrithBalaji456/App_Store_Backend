-- Default categories for Ashrith Labs App Store
INSERT INTO application_categories (id, name, slug, description, icon_name, display_order, created_at, updated_at)
VALUES
    ('11111111-1111-1111-1111-111111111101', 'Android Apps', 'android-apps', 'Native and cross-platform Android mobile applications', 'smartphone', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('11111111-1111-1111-1111-111111111102', 'Web Apps', 'web-apps', 'Deployed web applications and progressive web apps', 'globe', 2, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('11111111-1111-1111-1111-111111111103', 'Desktop Apps', 'desktop-apps', 'Windows, macOS, and Linux desktop software', 'monitor', 3, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('11111111-1111-1111-1111-111111111104', 'Full-Stack Projects', 'full-stack-projects', 'End-to-end applications combining backend APIs and client interfaces', 'layers', 4, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('11111111-1111-1111-1111-111111111105', 'Developer Tools', 'developer-tools', 'CLIs, SDKs, utilities, and productivity tools', 'terminal', 5, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
