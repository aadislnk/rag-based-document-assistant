import { useCallback, useEffect, useRef, useState } from "react";
import {
  BrowserRouter,
  Link,
  Navigate,
  Route,
  Routes,
  useNavigate,
} from "react-router-dom";

import documentsApi from "./api/documentsApi";
import { useAuth } from "./features/auth/AuthContext";
import ProtectedRoute from "./features/auth/ProtectedRoute";
import LoginPage from "./pages/LoginPage";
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
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const inputRef = useRef(null);
  const [documents, setDocuments] = useState([]);
  const [selectedFile, setSelectedFile] = useState(null);
  const [loading, setLoading] = useState(true);
  const [uploading, setUploading] = useState(false);
  const [deletingId, setDeletingId] = useState(null);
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
    if (!window.confirm(`Delete “${document.originalFilename}”? This cannot be undone.`)) return;
    setDeletingId(document.id);
    setError("");
    setNotice("");
    try {
      await documentsApi.delete(document.id);
      setDocuments((current) => current.filter((item) => item.id !== document.id));
      setNotice("Document deleted.");
    } catch (err) {
      setError(err.message || "Could not delete this document. Please try again.");
    } finally {
      setDeletingId(null);
    }
  };

  const handleLogout = () => {
    logout();
    navigate("/login", { replace: true });
  };

  return (
    <div className="app-shell">
      <header className="topbar">
        <Link className="wordmark" to="/documents">AskMyDocs<span>.</span></Link>
        <div className="account-actions">
          <span className="account-name">{user?.fullName}</span>
          <button className="button button-quiet" onClick={handleLogout}>Log out</button>
        </div>
      </header>

      <main className="documents-main">
        <div className="page-heading">
          <div>
            <p className="eyebrow">Your library</p>
            <h1>My Documents</h1>
            <p className="page-description">Keep the documents you want to work with in one place.</p>
          </div>
          <span className="document-count">{documents.length} {documents.length === 1 ? "document" : "documents"}</span>
        </div>

        <section className="upload-section" aria-labelledby="upload-heading">
          <div className="section-heading">
            <div><p className="eyebrow">Add to your library</p><h2 id="upload-heading">Upload a PDF</h2></div>
            <span className="size-note">PDF · Up to 20 MB</span>
          </div>
          <form onSubmit={handleUpload}>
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
              />
              {selectedFile ? (
                <div className="selected-file">
                  <div><strong>{selectedFile.name}</strong><span>{formatFileSize(selectedFile.size)}</span></div>
                  <button type="button" className="text-button" onClick={() => { setSelectedFile(null); if (inputRef.current) inputRef.current.value = ""; }} disabled={uploading}>Remove</button>
                </div>
              ) : (
                <div className="drop-prompt">
                  <p>Drop a PDF here, or <label htmlFor="document-file" className="text-button">browse files</label></p>
                  <span>Your file stays in your private library.</span>
                </div>
              )}
            </div>
            {selectedFile && <div className="upload-actions"><span className="selection-hint">Ready to add to your library</span><button className="button button-primary" type="submit" disabled={uploading}>{uploading ? "Uploading…" : "Upload PDF"}</button></div>}
          </form>
        </section>

        {error && <div className="feedback feedback-error" role="alert">{error}</div>}
        {notice && <div className="feedback feedback-success" role="status">{notice}</div>}

        <section className="library-section" aria-labelledby="library-heading">
          <div className="section-heading library-heading"><div><p className="eyebrow">Available to you</p><h2 id="library-heading">Your library</h2></div><button className="text-button" onClick={loadDocuments} disabled={loading}>Refresh</button></div>
          {loading ? <div className="list-state" role="status">Loading your documents…</div> : documents.length === 0 ? (
            <div className="empty-state"><h3>Your library is quiet for now.</h3><p>Upload a PDF above to get started.</p></div>
          ) : (
            <div className="document-list">
              {documents.map((document) => {
                const status = STATUS_LABELS[document.status] ? document.status : "PENDING";
                return <article className="document-row" key={document.id}>
                  <div className="file-mark" aria-hidden="true">PDF</div>
                  <div className="document-info"><h3 title={document.originalFilename}>{document.originalFilename}</h3><div className="document-meta"><span>{formatFileSize(document.fileSize)}</span><span>{formatDate(document.createdAt)}</span></div>{status === "FAILED" && document.failureReason && <p className="failure-reason">{document.failureReason}</p>}</div>
                  <span className={`status status-${status.toLowerCase()}`}><span className="status-dot" />{STATUS_LABELS[status]}</span>
                  <button className="button button-quiet delete-button" onClick={() => handleDelete(document)} disabled={Boolean(deletingId)} aria-label={`Delete ${document.originalFilename}`}>{deletingId === document.id ? "Deleting…" : "Delete"}</button>
                </article>;
              })}
            </div>
          )}
        </section>
        <footer className="page-footer">Your documents are private to your account.</footer>
      </main>
    </div>
  );
}

function AppRoutes() {
  const { isAuthenticated, loading } = useAuth();
  if (loading) return <div className="app-loading">Loading AskMyDocs…</div>;

  return <Routes>
    <Route path="/" element={<Navigate to={isAuthenticated ? "/documents" : "/login"} replace />} />
    <Route path="/login" element={<LoginPage />} />
    <Route path="/register" element={<RegisterPage />} />
    <Route element={<ProtectedRoute />}><Route path="/documents" element={<DocumentsPage />} /></Route>
    <Route path="*" element={<Navigate to={isAuthenticated ? "/documents" : "/login"} replace />} />
  </Routes>;
}

export default function App() {
  return <BrowserRouter><AppRoutes /></BrowserRouter>;
}
