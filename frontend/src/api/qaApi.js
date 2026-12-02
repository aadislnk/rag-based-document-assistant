import http from "./http";

const qaApi = {
  ask(question, documentIds = [], conversationId = null) {
    const request = { question };
    if (documentIds.length > 0) {
      request.documentIds = documentIds;
    }
    if (conversationId) {
      request.conversationId = conversationId;
    }
    return http.post("/api/qa/ask", request);
  },
};

export default qaApi;
