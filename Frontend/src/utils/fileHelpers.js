export const formatFileSize = (bytes) => {
  if (!bytes || bytes === 0) return "0 Bytes";
  const k = 1024;
  const sizes = ["Bytes", "KB", "MB", "GB"];
  const i = Math.floor(Math.log(bytes) / Math.log(k));
  return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + " " + sizes[i];
};

export const getFileIconClass = (fileName) => {
  if (!fileName) return "fa-solid fa-file";
  const ext = fileName.split(".").pop().toLowerCase();
  const iconMap = {
    pdf: "fa-solid fa-file-pdf",
    doc: "fa-solid fa-file-word",
    docx: "fa-solid fa-file-word",
    xls: "fa-solid fa-file-excel",
    xlsx: "fa-solid fa-file-excel",
    ppt: "fa-solid fa-file-powerpoint",
    pptx: "fa-solid fa-file-powerpoint",
    txt: "fa-solid fa-file-lines",
    mp3: "fa-solid fa-file-audio",
    wav: "fa-solid fa-file-audio",
    jpg: "fa-solid fa-file-image",
    jpeg: "fa-solid fa-file-image",
    png: "fa-solid fa-file-image",
    gif: "fa-solid fa-file-image",
  };
  return iconMap[ext] || "fa-solid fa-file";
};

export const getFileIconColor = (fileName) => {
  if (!fileName) return "#666";
  const ext = fileName.split(".").pop().toLowerCase();
  const colorMap = {
    pdf: "#d32f2f",
    doc: "#2b579a",
    docx: "#2b579a",
    xls: "#217346",
    xlsx: "#217346",
    ppt: "#d247a0",
    pptx: "#d247a0",
    txt: "#666",
    mp3: "#a020f0",
    wav: "#a020f0",
    jpg: "#4caf50",
    jpeg: "#4caf50",
    png: "#4caf50",
    gif: "#9c27b0",
  };
  return colorMap[ext] || "#666";
};

export const getMessageType = (file) => {
  const ext = file.name.split(".").pop().toLowerCase();
  if (["jpg", "jpeg", "png", "gif", "webp"].includes(ext)) return "IMAGE";
  if (["mp4", "webm", "ogg"].includes(ext)) return "VIDEO";
  if (["pdf", "doc", "docx", "txt"].includes(ext)) return "DOCUMENT";
  return "FILE";
};

const getApiOrigin = () => {
  const apiBaseUrl = import.meta.env.VITE_API_URL;
  if (!apiBaseUrl) return window.location.origin;
  try {
    return new URL(apiBaseUrl, window.location.origin).origin;
  } catch {
    return window.location.origin;
  }
};

export const resolveFileUrl = (url) => {
  if (!url) return url;
  try {
    const apiBaseUrl = import.meta.env.VITE_API_URL;
    if (url.startsWith("/") && apiBaseUrl) {
      return new URL(url, apiBaseUrl).toString();
    }
    return new URL(url, window.location.origin).toString();
  } catch {
    return url;
  }
};

export const isAllowedFileUrl = (url) => {
  try {
    const parsed = new URL(resolveFileUrl(url), window.location.origin);
    return (
      ["http:", "https:"].includes(parsed.protocol) &&
      (parsed.origin === window.location.origin || parsed.origin === getApiOrigin())
    );
  } catch {
    return false;
  }
};

export const handleFileOpen = (fileUrl, fileName) => {
  const resolvedUrl = resolveFileUrl(fileUrl);
  if (!isAllowedFileUrl(resolvedUrl)) return;

  const name = fileName || "download";
  const ext = name.split(".").pop().toLowerCase();
  if (["jpg", "jpeg", "png", "gif", "webp", "pdf"].includes(ext)) {
    window.open(resolvedUrl, "_blank", "noopener,noreferrer");
    return;
  }

  const anchor = document.createElement("a");
  anchor.href = resolvedUrl;
  anchor.download = name;
  anchor.rel = "noopener noreferrer";
  document.body.appendChild(anchor);
  anchor.click();
  document.body.removeChild(anchor);
};

export const escapeHtml = (text) => {
  const div = document.createElement("div");
  div.textContent = text;
  return div.innerHTML;
};
