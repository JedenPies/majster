--liquibase formatted sql

--changeset igor:001-create-app-users
CREATE TABLE app_users (
    id   UUID         NOT NULL,
    name VARCHAR(255) NOT NULL,
    role VARCHAR(32)  NOT NULL,
    CONSTRAINT pk_app_users PRIMARY KEY (id)
);
