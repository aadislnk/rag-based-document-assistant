
-- Create documents table
CREATE TABLE documents (
                           id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                           owner_id UUID NOT NULL,

                           original_filename VARCHAR(255) NOT NULL,

                           storage_filename VARCHAR(255) NOT NULL UNIQUE,

                           content_type VARCHAR(100) NOT NULL,

                           file_size BIGINT NOT NULL,

                           total_pages INTEGER,

                           chunk_count INTEGER NOT NULL DEFAULT 0,

                           status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

                           failure_reason TEXT,

                           created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

                           updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- Relationship with users
                           CONSTRAINT fk_documents_owner
                               FOREIGN KEY (owner_id)
                                   REFERENCES users(id)
                                   ON DELETE CASCADE,

    -- Allowed processing statuses
                           CONSTRAINT chk_documents_status
                               CHECK (status IN ('PENDING', 'PROCESSING', 'READY', 'FAILED')),

    -- Validate file metadata
                           CONSTRAINT chk_documents_file_size
                               CHECK (file_size > 0),

                           CONSTRAINT chk_documents_chunk_count
                               CHECK (chunk_count >= 0)
);

-- Indexes for common queries
CREATE INDEX idx_documents_owner_id
    ON documents(owner_id);

CREATE INDEX idx_documents_status
    ON documents(status);
