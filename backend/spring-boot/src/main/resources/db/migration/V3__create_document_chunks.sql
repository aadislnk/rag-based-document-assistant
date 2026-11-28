
-- Create document_chunks table
CREATE TABLE document_chunks (
                                 id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                                 document_id UUID NOT NULL,

                                 chunk_index INTEGER NOT NULL,

                                 content TEXT NOT NULL,

                                 page_number INTEGER NOT NULL,

                                 embedding VECTOR(384),

                                 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- Relationship with documents
                                 CONSTRAINT fk_chunks_document
                                     FOREIGN KEY (document_id)
                                         REFERENCES documents(id)
                                         ON DELETE CASCADE,

    -- Each chunk must have a unique position within its document
                                 CONSTRAINT uq_document_chunk
                                     UNIQUE (document_id, chunk_index),

    -- Validate chunk metadata
                                 CONSTRAINT chk_chunk_index
                                     CHECK (chunk_index >= 0),

                                 CONSTRAINT chk_chunk_page_number
                                     CHECK (page_number > 0)
);

-- Index for retrieving chunks belonging to a document
CREATE INDEX idx_document_chunks_document_id
    ON document_chunks(document_id);
