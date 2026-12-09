// api.js - the ONLY place the frontend talks to the Java backend.
//
// The frontend never decides prices, totals, search results or order status.
// It just asks Java (ApiServer.java) and draws whatever comes back.

const API = {
  // GET /api/... and return the JSON
  async get(path, params) {
    let url = "/api" + path;
    if (params) {
      const query = new URLSearchParams(params).toString();
      if (query) url += "?" + query;
    }
    return API.handle(await fetch(url));
  },

  // POST /api/... with form-encoded data (easy for Java to read)
  async post(path, data = {}) {
    const response = await fetch("/api" + path, {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: new URLSearchParams(data).toString(),
    });
    return API.handle(response);
  },

  async handle(response) {
    let data;
    try {
      data = await response.json();
    } catch (e) {
      throw new Error("The server sent an unexpected response.");
    }
    if (!response.ok) {
      throw new Error(data.error || "Something went wrong.");
    }
    return data;
  },
};
