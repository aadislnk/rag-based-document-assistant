
import http from "./http";

const authApi = {
  register(userData) {
    return http.post("/api/auth/register", userData);
  },

  login(credentials) {
    return http.post("/api/auth/login", credentials);
  },

  getCurrentUser() {
    return http.get("/api/auth/me");
  },
};

export default authApi;
