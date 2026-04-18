import http from "./http";

export const getConversationsApi = () => http.get("/api/conversations");

export const createConversationApi = (payload) =>
  http.post("/api/conversations", payload);

export const updateConversationApi = (id, payload) =>
  http.put(`/api/conversations/${id}`, payload);

export const deleteConversationApi = (id) =>
  http.delete(`/api/conversations/${id}`);

export const getConversationMessagesApi = (id) =>
  http.get(`/api/conversations/${id}/messages`);

export const getRecommendedQuestionsApi = () =>
  http.get("/api/system/recommended-questions");

export const getPromptTemplatesApi = () =>
  http.get("/api/system/prompt-templates");

export const getModelsApi = () => http.get("/api/system/models");

export const regenerateMessageApi = (id) =>
  http.post(`/api/messages/${id}/regenerate`);

export const feedbackMessageApi = (id, feedback) =>
  http.put(`/api/messages/${id}/feedback`, { feedback });

export const stopConversationGenerationApi = (conversationId) =>
  http.post(`/api/chat/${conversationId}/stop`);

export async function generateAssistantReplyApi({
  conversationId,
  prompt,
  model,
  signal,
  onChunk,
  onDone,
  onStopped,
}) {
  const cache = localStorage.getItem("novadesk-auth");
  const token = cache ? JSON.parse(cache)?.token : "";
  const baseUrl = import.meta.env.VITE_API_BASE_URL || "http://127.0.0.1:8080";

  const response = await fetch(`${baseUrl}/api/chat/send`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Authorization: token ? `Bearer ${token}` : "",
    },
    signal,
    body: JSON.stringify({ conversationId, prompt, model }),
  });

  if (!response.ok || !response.body) {
    const fallback = await response.text().catch(() => "");
    throw new Error(fallback || "Chat service unavailable");
  }

  const reader = response.body.getReader();
  const decoder = new TextDecoder("utf-8");
  let buffer = "";

  const processBlock = (block) => {
    const lines = block.split("\n").filter(Boolean);
    let eventName = "message";
    let payloadText = "";

    for (const line of lines) {
      if (line.startsWith("event:")) eventName = line.slice(6).trim();
      if (line.startsWith("data:")) payloadText += line.slice(5).trim();
    }

    if (!payloadText) return;

    const payload = JSON.parse(payloadText);

    if (eventName === "chunk") onChunk?.(payload.content || "");
    if (eventName === "done") onDone?.(payload);
    if (eventName === "stopped") onStopped?.(payload);
    if (eventName === "error") {
      throw new Error(payload.message || "Generate failed");
    }
  };

  while (true) {
    const { done, value } = await reader.read();
    if (done) break;

    buffer += decoder.decode(value, { stream: true }).replace(/\r\n/g, "\n");
    const blocks = buffer.split("\n\n");
    buffer = blocks.pop() || "";

    for (const block of blocks) {
      processBlock(block);
    }
  }

  const rest = buffer.trim();
  if (rest) {
    processBlock(rest);
  }
}
