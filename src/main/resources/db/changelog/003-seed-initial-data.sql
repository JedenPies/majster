--liquibase formatted sql

--changeset igor:003-seed-initial-data
INSERT INTO app_users (id, name, role) VALUES
    ('11111111-1111-1111-1111-111111111111', 'Patryk', 'ADMIN'),
    ('22222222-2222-2222-2222-222222222222', 'Ania', 'HOUSEHOLD_MEMBER'),
    ('00000000-0000-0000-0000-000000000001', 'Everybody', 'HOUSEHOLD_MEMBER'),
    ('00000000-0000-0000-0000-000000000000', 'Guest', 'GUEST');

--changeset igor:003.1-seed-discord-identities
INSERT INTO external_user_mappings (user_source, external_id, app_user_id) VALUES
    ('DISCORD', '420289804908101642', '11111111-1111-1111-1111-111111111111');
