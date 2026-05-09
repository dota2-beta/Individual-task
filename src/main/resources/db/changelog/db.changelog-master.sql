-- liquibase formatted sql

-- changeset admin:1
CREATE TABLE templates (
                           id SERIAL PRIMARY KEY,
                           title VARCHAR(100) NOT NULL,
                           file_path VARCHAR(255) NOT NULL,
                           extension VARCHAR(10) NOT NULL,
                           orientation VARCHAR(20) NOT NULL,
                           metadata_json TEXT,
                           created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- changeset admin:2
CREATE TABLE events (
                        id SERIAL PRIMARY KEY,
                        event_name VARCHAR(150) NOT NULL,
                        folder_path VARCHAR(255) NOT NULL,
                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- changeset admin:3
CREATE TABLE generation_history (
                                    id SERIAL PRIMARY KEY,
                                    event_id INTEGER NOT NULL REFERENCES events(id) ON DELETE CASCADE,
                                    template_id INTEGER REFERENCES templates(id) ON DELETE SET NULL,
                                    participant_name VARCHAR(150) NOT NULL,
                                    institution VARCHAR(255),
                                    document_type VARCHAR(50) NOT NULL,
                                    output_file_path VARCHAR(255) NOT NULL,
                                    status VARCHAR(255) DEFAULT 'SUCCESS',
                                    generated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- changeset admin:4
CREATE TABLE app_logs (
                          id SERIAL PRIMARY KEY,
                          log_level VARCHAR(10) NOT NULL,
                          module_name VARCHAR(50) NOT NULL,
                          message TEXT NOT NULL,
                          log_timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);