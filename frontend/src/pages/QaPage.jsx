import { useCallback, useEffect, useRef, useState } from "react";
import { useLocation } from "react-router-dom";

import conversationsApi from "../api/conversationsApi";
import documentsApi from "../api/documentsApi";
import qaApi from "../api/qaApi";
import ConfirmDialog from "../components/ConfirmDialog";
import MarkdownContent from "../components/MarkdownContent";
import PdfPreview from "../components/PdfPreview";
import WorkspaceShell from "../components/WorkspaceShell";

function toConversationExchanges(messages = []) {
  const exchanges = [];
  const chronologicalMessages = [...messages].sort((first, second) => {
    const firstTime = new Date(first.createdAt).getTime();
    const secondTime = new Date(second.createdAt).getTime();
    return (Number.isNaN(firstTime) ? 0 : firstTime) -
      (Number.isNaN(secondTime) ? 0 : secondTime);
  });

  chronologicalMessages.forEach((message) => {
    if (message.role === "USER") {
      exchanges.push({
        id: message.id,
        question: message.content,
        response: null,
      });
      return;
    }

    if (message.role === "ASSISTANT") {
      const previousExchange = exchanges[exchanges.length - 1];
      const response = {
        answer: message.content,
        answerable: Boolean(message.answerable),
        citations: message.citations || [],
      };

      if (previousExchange && !previousExchange.response) {
        previousExchange.response = response;
      } else {
        exchanges.push({ id: message.id, question: "", response });
      }
    }
  });

  return exchanges;
}

function QaPage() {
  const location = useLocation();
  const [documents, setDocuments] = useState([]);
  const [documentsLoading, setDocumentsLoading] = useState(true);
  const [documentsError, setDocumentsError] = useState("");
  const [selectedDocumentIds, setSelectedDocumentIds] = useState([]);
  const [conversations, setConversations] = useState([]);
  const [conversationsLoading, setConversationsLoading] = useState(true);
  const [conversationsError, setConversationsError] = useState("");
  const [conversationLoading, setConversationLoading] = useState(false);
  const [conversationId, setConversationId] = useState(null);
  const [sidebarOpen, setSidebarOpen] = useState(
    () => typeof window !== "undefined" && window.matchMedia("(min-width: 761px)").matches
  );
  const [deletingConversationId, setDeletingConversationId] = useState(null);
  const [conversationToDelete, setConversationToDelete] = useState(null);
  const [question, setQuestion] = useState("");
  const [messages, setMessages] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const requestInProgress = useRef(false);
  const nextMessageId = useRef(0);
  const conversationRef = useRef(null);
  const conversationSelectionRef = useRef(0);
  const shouldAutoScrollRef = useRef(true);
  const initialConversationRef = useRef(
    new URLSearchParams(location.search).get("conversation")
  );
  const [activeCitation, setActiveCitation] = useState(null);
  const [pendingQuestion, setPendingQuestion] = useState("");

  useEffect(() => {
    let active = true;

    const loadDocuments = async () => {
      setDocumentsLoading(true);
      setDocumentsError("");
      try {
        const result = await documentsApi.getAll();
        if (active) {
          setDocuments(Array.isArray(result) ? result : []);
        }
      } catch (err) {
        if (active) {
          setDocumentsError(
            err.message || "Could not load your documents. You can still ask across your library."
          );
        }
      } finally {
        if (active) setDocumentsLoading(false);
      }
    };

    loadDocuments();
    return () => {
      active = false;
    };
  }, []);

  const loadConversations = useCallback(async (quiet = false) => {
    if (!quiet) setConversationsLoading(true);
    setConversationsError("");
    try {
      const result = await conversationsApi.getAll();
      setConversations(Array.isArray(result) ? result : []);
    } catch (err) {
      setConversationsError(
        err.message || "Could not load your conversations. Please try again."
      );
    } finally {
      if (!quiet) setConversationsLoading(false);
    }
  }, []);

  useEffect(() => {
    loadConversations();
  }, [loadConversations]);

  const readyDocuments = documents.filter(
    (document) => document.status === "READY"
  );
  const activeConversation = conversations.find(
    (conversation) => conversation.id === conversationId
  );

  const toggleDocument = (documentId) => {
    setSelectedDocumentIds((current) => current.includes(documentId)
      ? current.filter((id) => id !== documentId)
      : [...current, documentId]);
  };

  const clearConversation = () => {
    if (requestInProgress.current) return;
    conversationSelectionRef.current += 1;
    setConversationId(null);
    setMessages([]);
    setQuestion("");
    setError("");
    setConversationsError("");
    setConversationLoading(false);
    setActiveCitation(null);
    shouldAutoScrollRef.current = true;
    if (window.matchMedia("(max-width: 760px)").matches) {
      setSidebarOpen(false);
    }
  };

  const openConversation = async (id) => {
    if (requestInProgress.current || conversationLoading || id === conversationId) {
      return;
    }

    const selection = conversationSelectionRef.current + 1;
    conversationSelectionRef.current = selection;
    setConversationLoading(true);
    setConversationsError("");
    setError("");
    try {
      const result = await conversationsApi.getById(id);
      if (selection !== conversationSelectionRef.current) return;

      setConversationId(result.id);
      setMessages(toConversationExchanges(result.messages));
      setQuestion("");
      setActiveCitation(null);
      if (window.matchMedia("(max-width: 760px)").matches) {
        setSidebarOpen(false);
      }
      shouldAutoScrollRef.current = true;
    } catch (err) {
      if (selection === conversationSelectionRef.current) {
        setConversationsError(
          err.message || "Could not open this conversation. Please try again."
        );
      }
    } finally {
      if (selection === conversationSelectionRef.current) {
        setConversationLoading(false);
      }
    }
  };

  useEffect(() => {
    const requestedId = initialConversationRef.current;
    if (!requestedId || conversationsLoading) return;
    initialConversationRef.current = null;
    if (conversations.some((conversation) => conversation.id === requestedId)) {
      openConversation(requestedId);
    }
  }, [conversations, conversationsLoading, openConversation]);

  const deleteConversation = async (id) => {
    if (deletingConversationId || conversationLoading || loading) return;

    setDeletingConversationId(id);
    setConversationsError("");
    try {
      await conversationsApi.delete(id);
      setConversations((current) => current.filter(
        (conversation) => conversation.id !== id
      ));
      if (conversationId === id) {
        conversationSelectionRef.current += 1;
        setConversationId(null);
        setMessages([]);
        setQuestion("");
        setActiveCitation(null);
      }
      setConversationToDelete(null);
    } catch (err) {
      setConversationsError(
        err.message || "Could not delete this conversation. Please try again."
      );
      setConversationToDelete(null);
    } finally {
      setDeletingConversationId(null);
    }
  };

  const handleConversationScroll = () => {
    const conversation = conversationRef.current;
    if (!conversation) return;
    shouldAutoScrollRef.current =
      conversation.scrollHeight - conversation.scrollTop - conversation.clientHeight < 120;
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (requestInProgress.current) return;

    const trimmedQuestion = question.trim();
    if (!trimmedQuestion) {
      setError("Enter a question to continue.");
      return;
    }

    const conversation = conversationRef.current;
    shouldAutoScrollRef.current = !conversation ||
      conversation.scrollHeight - conversation.scrollTop - conversation.clientHeight < 120;
    requestInProgress.current = true;
    setLoading(true);
    setPendingQuestion(trimmedQuestion);
    setError("");
    try {
      const response = await qaApi.ask(
        trimmedQuestion,
        selectedDocumentIds,
        conversationId
      );
      const messageId = nextMessageId.current;
      nextMessageId.current += 1;
      setMessages((current) => [
        ...current,
        {
          id: messageId,
          question: trimmedQuestion,
          response,
        },
      ]);
      if (response.conversationId) {
        setConversationId(response.conversationId);
      }
      setQuestion("");
      await loadConversations(true);
    } catch (err) {
      setError(err.message || "Could not get an answer. Please try again.");
    } finally {
      requestInProgress.current = false;
      setLoading(false);
      setPendingQuestion("");
    }
  };

  useEffect(() => {
    const frame = requestAnimationFrame(() => {
      const conversation = conversationRef.current;
      if (conversation && shouldAutoScrollRef.current) {
        conversation.scrollTo({
          top: conversation.scrollHeight,
          behavior: "auto",
        });
      }
    });
    return () => cancelAnimationFrame(frame);
  }, [messages.length, loading, conversationLoading]);

  return (
    <WorkspaceShell contentClassName="qa-content">
      <main className="qa-main">
        <div className={`qa-workspace${activeCitation ? " has-preview" : ""}`}>
          <aside
            className={`conversation-sidebar${sidebarOpen ? " is-open" : ""}`}
            aria-label="Recent conversations"
          >
            <div className="conversation-sidebar-heading">
              <span className="conversation-sidebar-heading-label">Chats</span>
              <button
                className="conversation-sidebar-toggle"
                type="button"
                aria-expanded={sidebarOpen}
                onClick={() => setSidebarOpen((open) => !open)}
              >
                Recent{conversations.length > 0 ? ` · ${conversations.length}` : ""}
              </button>
              <button
                className="button button-primary"
                type="button"
                onClick={clearConversation}
                disabled={loading || conversationLoading}
              >
                New chat
              </button>
            </div>
            <div className="conversation-sidebar-content">
              {conversationsError && (
                <div className="conversation-sidebar-error" role="alert">
                  <span>{conversationsError}</span>
                  <button
                    className="text-button"
                    type="button"
                    onClick={() => loadConversations()}
                    disabled={conversationsLoading}
                  >
                    Retry
                  </button>
                </div>
              )}
              {conversationsLoading ? (
                <p className="conversation-sidebar-state" role="status">
                  Loading chats…
                </p>
              ) : conversations.length === 0 ? (
                <p className="conversation-sidebar-state">
                  No conversations yet
                </p>
              ) : (
                <ul className="conversation-sidebar-list">
                  {conversations.map((conversation) => (
                    <li
                      className={`conversation-sidebar-row${conversationId === conversation.id ? " is-active" : ""}`}
                      key={conversation.id}
                    >
                      <button
                        className="conversation-sidebar-item"
                        type="button"
                        aria-current={conversationId === conversation.id ? "page" : undefined}
                        onClick={() => openConversation(conversation.id)}
                        disabled={conversationLoading || loading}
                        title={conversation.title}
                      >
                        <span className="conversation-sidebar-title">
                          {conversation.title || "New conversation"}
                        </span>
                        <time dateTime={conversation.updatedAt}>
                          {conversation.updatedAt
                            ? new Intl.DateTimeFormat(undefined, {
                              month: "short",
                              day: "numeric",
                            }).format(new Date(conversation.updatedAt))
                            : ""}
                        </time>
                      </button>
                      <button
                        className="conversation-sidebar-delete"
                        type="button"
                        aria-label={`Delete ${conversation.title || "conversation"}`}
                        title="Delete chat"
                        onClick={() => setConversationToDelete(conversation)}
                        disabled={
                          Boolean(deletingConversationId) ||
                          conversationLoading ||
                          loading
                        }
                      >
                        {deletingConversationId === conversation.id
                          ? "…"
                          : "×"}
                      </button>
                    </li>
                  ))}
                </ul>
              )}
            </div>
          </aside>

          <div className="qa-chat-panel">
            <header className="conversation-toolbar">
              <h1>{activeConversation?.title || (conversationId ? "Conversation" : "New chat")}</h1>
            </header>
            <section className="conversation-shell" aria-label="Conversation">
              <div
                className="conversation-scroll"
                ref={conversationRef}
                onScroll={handleConversationScroll}
              >
                {conversationLoading && (
                  <p className="conversation-loading-state" role="status">
                    Loading conversation…
                  </p>
                )}
                {messages.length === 0 && !loading && !conversationLoading ? (
                  <div className="conversation-empty">
                    <h2>What would you like to ask?</h2>
                  </div>
                ) : (
                  <ol className="conversation-list" aria-live="off">
                    {messages.map((message) => (
                      <li className="conversation-turn" key={message.id}>
                        {message.question && (
                          <div className="user-message">
                            <p className="user-bubble">{message.question}</p>
                          </div>
                        )}

                        <article
                          className="assistant-message"
                          aria-label={message.response?.answerable ? "Answerable response" : "Unanswerable response"}
                        >
                          <div className="assistant-heading">
                            <span className="assistant-name">AskMyDocs</span>
                            <span className={`answer-status${message.response?.answerable ? " is-answerable" : " is-unanswerable"}`}>
                              {message.response?.answerable ? "Grounded" : "Insufficient evidence"}
                            </span>
                          </div>
                          <div className="assistant-content">
                            <MarkdownContent>{message.response?.answer || ""}</MarkdownContent>
                            {message.response?.citations?.length > 0 && (
                              <div className="answer-sources">
                                <span className="sources-label">Sources</span>
                                <ol className="source-list">
                                  {message.response.citations.map((citation, index) => (
                                    <li className="source-item" key={`${citation.chunkId}-${index}`}>
                                      <button
                                        className="citation-link"
                                        type="button"
                                        aria-label={`Open ${citation.originalFilename} at page ${citation.pageNumber ?? 1}`}
                                        onClick={() => setActiveCitation(citation)}
                                      >
                                        <span className="citation-filename">{citation.originalFilename}</span>
                                        <span className="citation-page">p. {citation.pageNumber ?? "—"}</span>
                                      </button>
                                    </li>
                                  ))}
                                </ol>
                              </div>
                            )}
                          </div>
                        </article>
                      </li>
                    ))}
                    {loading && (
                      <li className="conversation-turn conversation-turn-pending">
                        <div className="user-message">
                          <p className="user-bubble">{pendingQuestion}</p>
                        </div>
                        <div className="assistant-message">
                          <div className="assistant-heading">
                            <span className="assistant-name">AskMyDocs</span>
                            <span className="answer-status is-pending">Searching</span>
                          </div>
                        </div>
                      </li>
                    )}
                  </ol>
                )}
              </div>
            </section>

            <footer className="composer-dock">
              {documentsError && (
                <div className="feedback feedback-error" role="alert">{documentsError}</div>
              )}
              {error && <div className="feedback feedback-error" role="alert">{error}</div>}
              <form className="qa-composer" onSubmit={handleSubmit} aria-label="Question composer">
                <details className="scope-control">
                  <summary className="scope-summary">
                    <span className="scope-summary-label">
                      {selectedDocumentIds.length
                        ? `${selectedDocumentIds.length} selected`
                        : "All documents"}
                    </span>
                    <span className="scope-change">Search scope</span>
                  </summary>
                  <fieldset className="scope-options" disabled={loading || conversationLoading}>
                    <legend>Search scope</legend>
                    {documentsLoading ? (
                      <p className="picker-state" role="status">Loading documents…</p>
                    ) : readyDocuments.length === 0 ? (
                      <p className="picker-state">No ready documents</p>
                    ) : (
                      <>
                        <p className="picker-help">Choose specific documents or search all ready documents.</p>
                        <div className="document-options">
                          {readyDocuments.map((document) => (
                            <label className="document-option" key={document.id}>
                              <input
                                type="checkbox"
                                checked={selectedDocumentIds.includes(document.id)}
                                onChange={() => toggleDocument(document.id)}
                              />
                              <span>{document.originalFilename}</span>
                            </label>
                          ))}
                        </div>
                      </>
                    )}
                  </fieldset>
                </details>
                <label className="sr-only" htmlFor="question">Ask a question</label>
                <div className="composer-input-row">
                  <textarea
                    id="question"
                    value={question}
                    onChange={(event) => setQuestion(event.target.value)}
                    onKeyDown={(event) => {
                      if (
                        event.key === "Enter" &&
                        !event.shiftKey &&
                        !event.nativeEvent.isComposing
                      ) {
                        event.preventDefault();
                        event.currentTarget.form?.requestSubmit();
                      }
                    }}
                    maxLength={2000}
                    placeholder="Ask about your documents…"
                    required
                    rows={2}
                    disabled={loading || conversationLoading}
                  />
                  <button
                    className="button button-primary composer-submit"
                    type="submit"
                    aria-label={loading ? "Searching documents" : "Ask question"}
                    disabled={loading || conversationLoading || !question.trim()}
                  >
                    {loading ? "Searching…" : "Ask"}
                  </button>
                </div>
                <div className="composer-footer">
                  <span>{question.length}/2000</span>
                  <span>Enter to send · Shift+Enter for a new line</span>
                </div>
              </form>
            </footer>
          </div>
          {activeCitation && (
            <aside className="pdf-preview-panel" aria-label="PDF source preview">
              <PdfPreview
                key={activeCitation.documentId}
                documentId={activeCitation.documentId}
                originalFilename={activeCitation.originalFilename}
                initialPage={activeCitation.pageNumber}
                totalPages={documents.find(
                  (document) => document.id === activeCitation.documentId
                )?.totalPages}
                onClose={() => setActiveCitation(null)}
              />
            </aside>
          )}
        </div>
      </main>
      <ConfirmDialog
        open={Boolean(conversationToDelete)}
        title="Delete this conversation?"
        message={conversationToDelete
          ? `“${conversationToDelete.title || "New conversation"}” and its saved messages will be removed. This can’t be undone.`
          : ""}
        confirmLabel="Delete conversation"
        busy={Boolean(deletingConversationId)}
        onCancel={() => setConversationToDelete(null)}
        onConfirm={() => conversationToDelete && deleteConversation(conversationToDelete.id)}
      />
    </WorkspaceShell>
  );
}

export default QaPage;
