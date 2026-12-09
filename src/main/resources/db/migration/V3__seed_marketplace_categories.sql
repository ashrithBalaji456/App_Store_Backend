-- Additional marketplace categories (idempotent across PostgreSQL and H2)
INSERT INTO application_categories (id, name, slug, description, icon_name, display_order, created_at, updated_at)
SELECT '11111111-1111-1111-1111-111111111106', 'Productivity', 'productivity', 'Task managers, focus timers, note-taking, and workflow utilities', 'check-square', 6, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM application_categories WHERE slug = 'productivity');

INSERT INTO application_categories (id, name, slug, description, icon_name, display_order, created_at, updated_at)
SELECT '11111111-1111-1111-1111-111111111107', 'Utilities', 'utilities', 'System tools, converters, launchers, and everyday helpers', 'wrench', 7, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM application_categories WHERE slug = 'utilities');

INSERT INTO application_categories (id, name, slug, description, icon_name, display_order, created_at, updated_at)
SELECT '11111111-1111-1111-1111-111111111108', 'Education', 'education', 'Learning companions, study tools, and reference apps', 'book-open', 8, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM application_categories WHERE slug = 'education');

INSERT INTO application_categories (id, name, slug, description, icon_name, display_order, created_at, updated_at)
SELECT '11111111-1111-1111-1111-111111111109', 'Health & Fitness', 'health-fitness', 'Wellness, sleep, habit, and activity tracking tools', 'heart-pulse', 9, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM application_categories WHERE slug = 'health-fitness');

INSERT INTO application_categories (id, name, slug, description, icon_name, display_order, created_at, updated_at)
SELECT '11111111-1111-1111-1111-111111111110', 'Travel', 'travel', 'Navigation, itinerary, and travel planning applications', 'compass', 10, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM application_categories WHERE slug = 'travel');

INSERT INTO application_categories (id, name, slug, description, icon_name, display_order, created_at, updated_at)
SELECT '11111111-1111-1111-1111-111111111111', 'Entertainment', 'entertainment', 'Media players, games, and creative experiences', 'play-circle', 11, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM application_categories WHERE slug = 'entertainment');

INSERT INTO application_categories (id, name, slug, description, icon_name, display_order, created_at, updated_at)
SELECT '11111111-1111-1111-1111-111111111112', 'Other', 'other', 'Experimental builds and specialized applications', 'grid', 12, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM application_categories WHERE slug = 'other');
