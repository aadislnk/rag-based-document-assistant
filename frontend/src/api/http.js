
const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || "http://localhost:8080";

const TOKEN_KEY = "askmydocs_access_token";

async function request(endpoint, options = {}, responseType = "json") {
  const token = localStorage.getItem(TOKEN_KEY);

  const headers = {
    Accept: "application/json",
    ...options.headers,
  };

  if (options.body && !(options.body instanceof FormData)) {
    headers["Content-Type"] = "application/json";
  }

  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  const response = await fetch(`${API_BASE_URL}${endpoint}`, {
    ...options,
    headers,
  });

  const data = response.status === 204
    ? null
    : response.ok && responseType === "blob"
      ? await response.blob()
      : await response.json().catch(() => null);

  if (!response.ok) {
    const error = new Error(
      data?.message || "Something went wrong"
    );

    error.status = response.status;
    error.data = data;

    throw error;
  }

  return data;
}

const http = {
  get(endpoint) {
    return request(endpoint, { method: "GET" });
  },

  post(endpoint, body) {
    return request(endpoint, {
      method: "POST",
      body: body instanceof FormData ? body : JSON.stringify(body),
    });
  },

  getBlob(endpoint) {
    return request(
      endpoint,
      {
        method: "GET",
        headers: { Accept: "application/pdf" },
      },
      "blob"
    );
  },

  delete(endpoint) {
    return request(endpoint, { method: "DELETE" });
  },
};

export default http;
