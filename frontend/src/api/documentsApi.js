import http from "./http";

const documentsApi = {
  upload(file) {
    const formData = new FormData();
    formData.append("file", file);
    return http.post("/api/documents", formData);
  },

  getAll() {
    return http.get("/api/documents");
  },

  getById(id) {
    return http.get(`/api/documents/${encodeURIComponent(id)}`);
  },

  getContent(id) {
    return http.getBlob(
      `/api/documents/${encodeURIComponent(id)}/content`
    );
  },

  delete(id) {
    return http.delete(`/api/documents/${encodeURIComponent(id)}`);
  },
};

export default documentsApi;
