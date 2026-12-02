CREATE TABLE conversations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL,
    title VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_conversations_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE
);

CREATE INDEX idx_conversations_user_updated_at
    ON conversations(user_id, updated_at DESC, created_at DESC);

CREATE TABLE conversation_messages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    conversation_id UUID NOT NULL,
    role VARCHAR(12) NOT NULL,
    content TEXT NOT NULL,
    answerable BOOLEAN,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_conversation_messages_conversation
        FOREIGN KEY (conversation_id)
        REFERENCES conversations(id)
        ON DELETE CASCADE,
    CONSTRAINT chk_conversation_messages_role
        CHECK (role IN ('USER', 'ASSISTANT')),
    CONSTRAINT chk_conversation_messages_answerable
        CHECK (
            (role = 'USER' AND answerable IS NULL)
            OR (role = 'ASSISTANT' AND answerable IS NOT NULL)
        )
);

CREATE INDEX idx_conversation_messages_conversation_created_at
    ON conversation_messages(conversation_id, created_at, id);

-- Source identifiers are snapshots; source document deletion must not remove citations.
CREATE TABLE conversation_citations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    message_id UUID NOT NULL,
    chunk_id UUID NOT NULL,
    document_id UUID NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    page_number INTEGER NOT NULL,
    citation_order INTEGER NOT NULL,
    CONSTRAINT fk_conversation_citations_message
        FOREIGN KEY (message_id)
        REFERENCES conversation_messages(id)
        ON DELETE CASCADE,
    CONSTRAINT uq_conversation_citations_message_order
        UNIQUE (message_id, citation_order),
    CONSTRAINT chk_conversation_citations_page_number
        CHECK (page_number > 0),
    CONSTRAINT chk_conversation_citations_order
        CHECK (citation_order >= 0)
);
