const HAS_TIMEZONE_REGEX = /(?:Z|[+-]\d{2}:?\d{2})$/i;

const parseTimestamp = (timestamp) => {
  if (!timestamp) return null;
  if (timestamp instanceof Date) return timestamp;
  if (typeof timestamp === "string") {
    const trimmed = timestamp.trim();
    const isoLike = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}/.test(trimmed);
    const normalized =
      isoLike && !HAS_TIMEZONE_REGEX.test(trimmed) ? `${trimmed}Z` : trimmed;
    const parsed = new Date(normalized);
    return Number.isNaN(parsed.getTime()) ? null : parsed;
  }
  const parsed = new Date(timestamp);
  return Number.isNaN(parsed.getTime()) ? null : parsed;
};

export const formatters = {
  parseTimestamp,

  messageTime: (timestamp) => {
    const date = parseTimestamp(timestamp);
    if (!date) return "";
    return date.toLocaleTimeString("en-US", {
      hour: "2-digit",
      minute: "2-digit",
      hour12: true,
    });
  },

  relativeTime: (timestamp) => {
    const date = parseTimestamp(timestamp);
    if (!date) return "";

    const now = new Date();
    const diffMs = now - date;
    const diffMins = Math.floor(diffMs / 60000);
    const diffHours = Math.floor(diffMs / 3600000);

    if (diffMins < 1) return "just now";
    if (diffMins < 60) return `${diffMins}m ago`;

    const today = new Date(now.getFullYear(), now.getMonth(), now.getDate());
    const targetDay = new Date(
      date.getFullYear(),
      date.getMonth(),
      date.getDate(),
    );
    const yesterday = new Date(today);
    yesterday.setDate(today.getDate() - 1);

    if (targetDay.getTime() === today.getTime()) {
      return `${diffHours}h ago`;
    }
    if (targetDay.getTime() === yesterday.getTime()) {
      return `yesterday at ${formatters.messageTime(date)}`;
    }

    return `${date.toLocaleDateString("en-US", { month: "short", day: "numeric" })} at ${formatters.messageTime(date)}`;
  },

  dateHeader: (timestamp) => {
    const msgDate = parseTimestamp(timestamp);
    if (!msgDate) return "";

    const now = new Date();
    const today = new Date(now.getFullYear(), now.getMonth(), now.getDate());
    const msgDay = new Date(
      msgDate.getFullYear(),
      msgDate.getMonth(),
      msgDate.getDate(),
    );
    const yesterday = new Date(today);
    yesterday.setDate(today.getDate() - 1);

    if (msgDay.getTime() === today.getTime()) return "Today";
    if (msgDay.getTime() === yesterday.getTime()) return "Yesterday";

    return msgDate.toLocaleDateString("en-US", {
      month: "short",
      day: "numeric",
      year: "numeric",
    });
  },
};
