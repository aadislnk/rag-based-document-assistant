import http from "./http";

const conversationsApi = {
  getAll() {
    return http.get("/api/conversations");
  },

  getById(id) {
    return http.get(`/api/conversations/${encodeURIComponent(id)}`);
  },

  create(title) {
    return http.post("/api/conversations", title ? { title } : {});
  },

  delete(id) {
    return http.delete(`/api/conversations/${encodeURIComponent(id)}`);
  },
};

export default conversationsApi;
