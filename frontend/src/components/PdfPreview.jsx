import { useEffect, useState } from "react";

import documentsApi from "../api/documentsApi";

function normalizePage(page, totalPages) {
  const requestedPage = Number.isInteger(page) && page > 0 ? page : 1;
  return totalPages ? Math.min(requestedPage, totalPages) : requestedPage;
}

function PdfPreview({
  documentId,
  originalFilename,
  initialPage,
  totalPages,
  onClose,
}) {
  const [fileUrl, setFileUrl] = useState("");
  const [loading, setLoading] = useState(true);
  const [frameLoading, setFrameLoading] = useState(true);
  const [error, setError] = useState("");
  const [page, setPage] = useState(() => normalizePage(initialPage, totalPages));
  const [retry, setRetry] = useState(0);

  useEffect(() => {
    setPage(normalizePage(initialPage, totalPages));
    setFrameLoading(true);
  }, [documentId, initialPage, totalPages]);

  useEffect(() => {
    let active = true;
    let objectUrl = "";

    setLoading(true);
    setFrameLoading(true);
    setError("");
    setFileUrl("");

    documentsApi.getContent(documentId)
      .then((file) => {
        objectUrl = URL.createObjectURL(file);
        if (active) {
          setFileUrl(objectUrl);
        } else {
          URL.revokeObjectURL(objectUrl);
        }
      })
      .catch((requestError) => {
        if (active) {
          setError(
            requestError.message || "Could not load this PDF. Please try again."
          );
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
      if (objectUrl) URL.revokeObjectURL(objectUrl);
    };
  }, [documentId, retry]);

  const changePage = (nextPage) => {
    const boundedPage = normalizePage(nextPage, totalPages);
    if (boundedPage !== page) {
      setPage(boundedPage);
      setFrameLoading(true);
    }
  };

  return (
    <section className="pdf-preview" aria-label={`PDF preview: ${originalFilename}`}>
      <header className="pdf-preview-header">
        <div>
          <h3>{originalFilename}</h3>
        </div>
        <button className="button button-quiet" type="button" onClick={onClose}>
          Close preview
        </button>
      </header>

      <div className="pdf-controls" aria-label="PDF page navigation">
        <button
          className="button button-quiet"
          type="button"
          onClick={() => changePage(page - 1)}
          disabled={page <= 1 || loading || Boolean(error)}
        >
          Previous
        </button>
        <span>
          Page {page}{totalPages ? ` of ${totalPages}` : ""}
        </span>
        <button
          className="button button-quiet"
          type="button"
          onClick={() => changePage(page + 1)}
          disabled={Boolean(totalPages && page >= totalPages) || loading || Boolean(error)}
        >
          Next
        </button>
      </div>

      {loading && (
        <div className="pdf-state" role="status">Loading PDF…</div>
      )}
      {error && (
        <div className="pdf-state pdf-state-error" role="alert">
          <p>{error}</p>
          <button
            className="text-button"
            type="button"
            onClick={() => setRetry((current) => current + 1)}
          >
            Try again
          </button>
        </div>
      )}
      {!loading && !error && frameLoading && (
        <div className="pdf-state" role="status">Opening page {page}…</div>
      )}
      {!loading && !error && fileUrl && (
        <iframe
          key={page}
          className="pdf-frame"
          src={`${fileUrl}#page=${page}`}
          title={`${originalFilename}, page ${page}`}
          onLoad={() => setFrameLoading(false)}
          onError={() => {
            setFrameLoading(false);
            setError("This PDF could not be displayed in the browser.");
          }}
        />
      )}
    </section>
  );
}

export default PdfPreview;
