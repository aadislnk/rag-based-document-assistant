import { useCallback, useEffect, useRef, useState } from "react";
import {
  BrowserRouter,
  Navigate,
  Route,
  Routes,
} from "react-router-dom";

import documentsApi from "./api/documentsApi";
import ConfirmDialog from "./components/ConfirmDialog";
import WorkspaceShell from "./components/WorkspaceShell";
import { useAuth } from "./features/auth/AuthContext";
import ProtectedRoute from "./features/auth/ProtectedRoute";
import LoginPage from "./pages/LoginPage";
import QaPage from "./pages/QaPage";
import RegisterPage from "./pages/RegisterPage";

const MAX_FILE_SIZE = 20 * 1024 * 1024;
const STATUS_LABELS = {
  PENDING: "Pending",
  PROCESSING: "Processing",
  READY: "Ready",
  FAILED: "Failed",
};

function formatFileSize(bytes) {
  if (!Number.isFinite(bytes) || bytes < 0) return "Size unavailable";
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

function formatDate(value) {
  if (!value) return "Date unavailable";
  const date = new Date(value);
  return Number.isNaN(date.getTime())
    ? "Date unavailable"
    : new Intl.DateTimeFormat(undefined, { dateStyle: "medium" }).format(date);
}

function DocumentsPage() {
  const inputRef = useRef(null);
  const [documents, setDocuments] = useState([]);
  const [selectedFile, setSelectedFile] = useState(null);
  const [loading, setLoading] = useState(true);
  const [uploading, setUploading] = useState(false);
  const [deletingId, setDeletingId] = useState(null);
  const [documentToDelete, setDocumentToDelete] = useState(null);
  const [dragging, setDragging] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  const loadDocuments = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const result = await documentsApi.getAll();
      setDocuments(Array.isArray(result) ? result : []);
    } catch (err) {
      setError(err.message || "Could not load your documents. Please try again.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { loadDocuments(); }, [loadDocuments]);

  const chooseFile = (file) => {
    setError("");
    setNotice("");
    if (!file) return;
    if (!file.name.toLowerCase().endsWith(".pdf")) {
      setSelectedFile(null);
      setError("Choose a PDF file to upload.");
      return;
    }
    if (file.size > MAX_FILE_SIZE) {
      setSelectedFile(null);
      setError("This file is larger than the 20 MB limit.");
      return;
    }
    setSelectedFile(file);
  };

  const handleUpload = async (event) => {
    event.preventDefault();
    if (!selectedFile || uploading) return;
    setUploading(true);
    setError("");
    setNotice("");
    try {
      await documentsApi.upload(selectedFile);
      setSelectedFile(null);
      if (inputRef.current) inputRef.current.value = "";
      setNotice("Your document was uploaded.");
      await loadDocuments();
    } catch (err) {
      setError(err.message || "Upload failed. Please try again.");
    } finally {
      setUploading(false);
    }
  };

  const handleDelete = async (document) => {
    if (deletingId) return;
    setDeletingId(document.id);
    setError("");
    setNotice("");
    try {
      await documentsApi.delete(document.id);
      setDocuments((current) => current.filter((item) => item.id !== document.id));
      setNotice("Document deleted.");
      setDocumentToDelete(null);
    } catch (err) {
      setError(err.message || "Could not delete this document. Please try again.");
      setDocumentToDelete(null);
    } finally {
      setDeletingId(null);
    }
  };

  return (
    <WorkspaceShell>
      <main className="documents-main">
        <div className="page-heading">
          <div>
            <h1>My Documents</h1>
          </div>
          <span className="document-count">{documents.length} {documents.length === 1 ? "document" : "documents"}</span>
        </div>

        {error && <div className="feedback feedback-error" role="alert">{error}</div>}
        {notice && <div className="feedback feedback-success" role="status">{notice}</div>}
        <section className="upload-section" aria-labelledby="upload-heading">
          <div className="upload-section-heading">
            <h2 id="upload-heading">Upload a PDF</h2>
          </div>
          <form className="upload-form" onSubmit={handleUpload}>
            <div
              className={`drop-area${dragging ? " is-dragging" : ""}`}
              onDragOver={(event) => { event.preventDefault(); setDragging(true); }}
              onDragLeave={(event) => { event.preventDefault(); setDragging(false); }}
              onDrop={(event) => { event.preventDefault(); setDragging(false); chooseFile(event.dataTransfer.files?.[0]); }}
            >
              <input
                ref={inputRef}
                className="file-input"
                id="document-file"
                type="file"
                accept=".pdf,application/pdf"
                onChange={(event) => chooseFile(event.target.files?.[0])}
                disabled={uploading}
                tabIndex={-1}
                aria-hidden="true"
              />
              {selectedFile ? (
                <div className="selected-file">
                  <div className="selected-file-info"><strong title={selectedFile.name}>{selectedFile.name}</strong><span>{formatFileSize(selectedFile.size)}</span></div>
                  <div className="selected-file-actions">
                    <button type="button" className="text-button" onClick={() => { setSelectedFile(null); if (inputRef.current) inputRef.current.value = ""; }} disabled={uploading}>Remove</button>
                    <button className="button button-primary" type="submit" disabled={uploading}>{uploading ? "Uploading…" : "Upload PDF"}</button>
                  </div>
                </div>
              ) : (
                <div className="drop-prompt">
                  <div className="upload-copy">
                    <p>Drop a PDF here</p>
                  </div>
                  <div className="upload-prompt-actions">
                    <button className="button button-primary" type="button" onClick={() => inputRef.current?.click()} aria-controls="document-file">Choose PDF</button>
                    <span className="size-note">PDF · Up to 20 MB</span>
                  </div>
                </div>
              )}
            </div>
          </form>
        </section>
        <section className="library-section" aria-labelledby="library-heading">
          <div className="section-heading library-heading">
            <h2 id="library-heading">Documents</h2>
            <button className="text-button" onClick={loadDocuments} disabled={loading}>Refresh</button>
          </div>
          {loading ? <div className="list-state" role="status">Loading your documents…</div> : documents.length === 0 ? (
            <div className="empty-state"><p>Upload a PDF above to get started.</p></div>
          ) : (
            <div className="document-list">
              {documents.map((document) => {
                const status = STATUS_LABELS[document.status] ? document.status : "PENDING";
                return <article className="document-row" key={document.id}>
                  <div className="file-mark" aria-hidden="true">PDF</div>
                  <div className="document-info"><h3 title={document.originalFilename}>{document.originalFilename}</h3><div className="document-meta"><span>{formatFileSize(document.fileSize)}</span><span>{formatDate(document.createdAt)}</span></div>{status === "FAILED" && document.failureReason && <p className="failure-reason">{document.failureReason}</p>}</div>
                  <span className={`status status-${status.toLowerCase()}`}><span className="status-dot" />{STATUS_LABELS[status]}</span>
                  <button className="button button-quiet delete-button" onClick={() => setDocumentToDelete(document)} disabled={Boolean(deletingId)} aria-label={`Delete ${document.originalFilename}`}>Delete</button>
                </article>;
              })}
            </div>
          )}
        </section>
      </main>
      <ConfirmDialog
        open={Boolean(documentToDelete)}
        title="Delete this document?"
        message={documentToDelete
          ? `“${documentToDelete.originalFilename}” will be removed from your library. This can’t be undone.`
          : ""}
        confirmLabel="Delete document"
        busy={Boolean(deletingId)}
        onCancel={() => setDocumentToDelete(null)}
        onConfirm={() => documentToDelete && handleDelete(documentToDelete)}
      />
    </WorkspaceShell>
  );
}

function AppRoutes() {
  const { isAuthenticated, loading } = useAuth();
  if (loading) return <div className="app-loading">Loading AskMyDocs…</div>;

  return <Routes>
    <Route path="/" element={<Navigate to={isAuthenticated ? "/documents" : "/login"} replace />} />
    <Route path="/login" element={<LoginPage />} />
    <Route path="/register" element={<RegisterPage />} />
    <Route element={<ProtectedRoute />}>
      <Route path="/documents" element={<DocumentsPage />} />
      <Route path="/qa" element={<QaPage />} />
    </Route>
    <Route path="*" element={<Navigate to={isAuthenticated ? "/documents" : "/login"} replace />} />
  </Routes>;
}

export default function App() {
  return <BrowserRouter><AppRoutes /></BrowserRouter>;
}
