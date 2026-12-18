import { useState, useEffect, useRef } from "react";
import { useAuth } from "../../context/AuthContext";
import { useWebSocket } from "../../context/WebSocketContext";
import ChatHeader from "./ChatHeader";
import MessageBubble from "./MessageBubble";
import MessageInput from "./MessageInput";
import WelcomeScreen from "./WelcomeScreen";
import DateHeader from "./DateHeader";
import ConfirmModal from "../modals/ConfirmModal";
import MediaModal from "../modals/MediaModal";
import chatService from "../../services/chatService";
import authService from "../../services/authService";
import { formatters } from "../../utils/dateFormatter";
import { getErrorMessage } from "../../utils/errorMessage";
import styles from "./ChatArea.module.css";

const isWindowActive = () =>
  document.visibilityState === "visible" && document.hasFocus();

const ChatArea = ({
  activeContact,
  onError,
  onDeleteFriend,
  onBack,
  onMessageSent,
}) => {
  const { user } = useAuth();
  const { connected, subscribe, send } = useWebSocket();
  const [messages, setMessages] = useState([]);
  const [typing, setTyping] = useState(false);
  const [status, setStatus] = useState({ isOnline: false, lastSeen: null });
  const [showDeleteFriendModal, setShowDeleteFriendModal] = useState(false);
  const [showClearChatModal, setShowClearChatModal] = useState(false);
  const [messageToDelete, setMessageToDelete] = useState(null);
  const [mediaToView, setMediaToView] = useState(null);
  const [loading, setLoading] = useState(false);
  const [prevContactEmail, setPrevContactEmail] = useState(activeContact?.email);

  if (activeContact?.email !== prevContactEmail) {
    setPrevContactEmail(activeContact?.email);
    setMessages([]);
    setTyping(false);
    setStatus({ isOnline: false, lastSeen: null });
    setMediaToView(null);
    setLoading(true);
  }

  const messagesEndRef = useRef(null);
  const incomingTypingTimeoutRef = useRef(null);
  const outgoingTypingTimeoutRef = useRef(null);
  const outgoingTypingTargetRef = useRef(null);
  const hasUnreadIncomingRef = useRef(false);

  const activeContactRef = useRef(activeContact);
  useEffect(() => {
    activeContactRef.current = activeContact;
    hasUnreadIncomingRef.current = false;
  }, [activeContact]);

  useEffect(() => {
    const contactEmail = activeContact?.email;
    const userEmail = user?.email;
    return () => {
      if (incomingTypingTimeoutRef.current) {
        clearTimeout(incomingTypingTimeoutRef.current);
        incomingTypingTimeoutRef.current = null;
      }
      if (outgoingTypingTimeoutRef.current) {
        clearTimeout(outgoingTypingTimeoutRef.current);
        outgoingTypingTimeoutRef.current = null;
      }
      if (outgoingTypingTargetRef.current && contactEmail && userEmail && connected) {
        send("/app/chat.typing", {
          sender: userEmail,
          receiver: outgoingTypingTargetRef.current,
          isTyping: false,
        });
        outgoingTypingTargetRef.current = null;
      }
    };
  }, [activeContact?.email, connected, send, user?.email]);

  useEffect(() => {
    if (!activeContact || !user) return;

    chatService
      .getChatHistory(
        user.email.toLowerCase(),
        activeContact.email.toLowerCase(),
      )
      .then((h) => setMessages(h || []))
      .catch((error) => {
        setMessages([]);
        onError?.(getErrorMessage(error, "Failed to load chat history"));
      })
      .finally(() => setLoading(false));
    authService
      .checkStatus(activeContact.email)
      .then((d) => setStatus({ isOnline: d.isOnline, lastSeen: d.lastSeen }))
      .catch(() => {});

    if (connected) {
      if (isWindowActive()) {
        hasUnreadIncomingRef.current = false;
        send("/app/chat.readMessage", {
          sender: user.email,
          receiver: activeContact.email,
          status: "READ",
        });
      } else {
        hasUnreadIncomingRef.current = true;
      }
    }
  }, [activeContact, connected, onError, send, user]);

  useEffect(() => {
    if (!activeContact || !user || !connected) return;

    const markVisibleChatAsRead = () => {
      if (!hasUnreadIncomingRef.current || !isWindowActive()) return;
      hasUnreadIncomingRef.current = false;
      send("/app/chat.readMessage", {
        sender: user.email,
        receiver: activeContact.email,
        status: "READ",
      });
    };

    window.addEventListener("focus", markVisibleChatAsRead);
    document.addEventListener("visibilitychange", markVisibleChatAsRead);
    return () => {
      window.removeEventListener("focus", markVisibleChatAsRead);
      document.removeEventListener("visibilitychange", markVisibleChatAsRead);
    };
  }, [activeContact, connected, send, user]);

  useEffect(() => {
    if (!connected || !user) return;

    const myEmail = user.email.toLowerCase();

    const messageSub = subscribe(`/topic/private/${myEmail}`, (frame) => {
      let msg;
      try {
        msg = JSON.parse(frame.body);
      } catch {
        return;
      }

      if (msg.type === "READ_RECEIPT") {
        const reader = msg.reader?.toLowerCase();
        if (reader && reader === activeContactRef.current?.email?.toLowerCase()) {
          setMessages((prevMessages) =>
            prevMessages.map((m) =>
              m.sender?.toLowerCase() === myEmail &&
              m.receiver?.toLowerCase() === reader
                ? { ...m, status: "READ" }
                : m,
            ),
          );
        }
        return;
      }

      // Handle all message updates in one place
      setMessages((prev) => {
        // Read receipt
        if (!msg.content && msg.status === "READ") return prev;

        const sender = msg.sender?.trim().toLowerCase();
        const contact = activeContactRef.current;

        // Own message - replace temp with real
        if (sender === myEmail) {
          const tempIdx = prev.findIndex(
            (m) =>
              typeof m.id === "string" &&
              m.id.startsWith("temp_") &&
              m.content === msg.content &&
              (m.fileName || "") === (msg.fileName || ""),
          );
          if (tempIdx !== -1) {
            const next = [...prev];
            next[tempIdx] = msg;
            return next;
          }
          if (msg.id && prev.some((m) => m.id === msg.id)) return prev;
          return prev;
        }

        // Incoming message
        if (sender !== contact?.email?.toLowerCase()) return prev;
        if (msg.id && prev.some((m) => m.id === msg.id)) return prev;
        return [...prev, msg];
      });

      // Auto-mark as read only if from active contact AND window/tab is actively viewed
      if (
        msg.sender?.toLowerCase() ===
        activeContactRef.current?.email?.toLowerCase()
      ) {
        if (isWindowActive()) {
          hasUnreadIncomingRef.current = false;
          send("/app/chat.readMessage", {
            sender: user.email,
            receiver: activeContactRef.current.email,
            status: "READ",
          });
        } else {
          hasUnreadIncomingRef.current = true;
        }
      }
    });

    const typingSub = subscribe(`/topic/typing/${myEmail}`, (frame) => {
      let data;
      try {
        data = JSON.parse(frame.body);
      } catch {
        return;
      }
      if (data.sender === activeContactRef.current?.email?.toLowerCase()) {
        setTyping(data.isTyping);
        clearTimeout(incomingTypingTimeoutRef.current);
        if (data.isTyping) {
          incomingTypingTimeoutRef.current = setTimeout(
            () => setTyping(false),
            4000,
          );
        }
      }
    });

    const statusSub = subscribe("/topic/status", (frame) => {
      let s;
      try {
        s = JSON.parse(frame.body);
      } catch {
        return;
      }
      const currentContactEmail =
        activeContactRef.current?.email?.toLowerCase();
      if (s.email?.toLowerCase() === currentContactEmail) {
        setStatus((prev) => ({
          ...prev,
          isOnline: s.isOnline,
          lastSeen: s.lastSeen,
        }));
      }
    });

    return () => {
      messageSub?.unsubscribe();
      typingSub?.unsubscribe();
      statusSub?.unsubscribe();
    };
  }, [connected, subscribe, send, user]);

  const scrollToBottom = () => {
    setTimeout(() => {
      const container = document.getElementById("chat-messages");
      if (container) {
        container.scrollTop = container.scrollHeight;
      }
    }, 100);
  };

  useEffect(() => {
    scrollToBottom();
  }, [messages]);

  useEffect(() => () => {
    if (incomingTypingTimeoutRef.current) {
      clearTimeout(incomingTypingTimeoutRef.current);
    }
    if (outgoingTypingTimeoutRef.current) {
      clearTimeout(outgoingTypingTimeoutRef.current);
    }
  }, []);

  const sendMessage = (content, fileData = null) => {
    if (!activeContact || !user) return false;
    if (!connected) {
      onError?.("Not connected to chat server. Reconnecting...");
      return false;
    }

    const tempId = `temp_${Date.now()}`;
    const timestamp = new Date().toISOString();
    const message = {
      sender: user.email,
      receiver: activeContact.email,
      content: content || "",
      status: "SENT",
      timestamp: timestamp,
      messageType: fileData?.messageType || "TEXT",
      fileUrl: fileData?.fileUrl || "",
      fileName: fileData?.fileName || "",
      fileSize: fileData?.fileSize || 0,
    };

    const published = send("/app/chat", message);
    if (!published) {
      onError?.("Unable to send message right now. Please try again.");
      return false;
    }

    setMessages((prev) => [...prev, { ...message, id: tempId }]);

    if (onMessageSent) {
      onMessageSent(activeContact.email, timestamp);
    }
    return true;
  };

  const handleTyping = () => {
    if (!activeContact || !user || !connected) return;
    const targetEmail = activeContact.email;
    outgoingTypingTargetRef.current = targetEmail;
    send("/app/chat.typing", {
      sender: user.email,
      receiver: targetEmail,
      isTyping: true,
    });
    clearTimeout(outgoingTypingTimeoutRef.current);
    outgoingTypingTimeoutRef.current = setTimeout(() => {
      outgoingTypingTargetRef.current = null;
      send("/app/chat.typing", {
        sender: user.email,
        receiver: targetEmail,
        isTyping: false,
      });
    }, 3000);
  };

  const handleDeleteMessageClick = (messageId) => {
    setMessageToDelete(messageId);
  };

  const handleMediaClick = (fileUrl, type) => {
    setMediaToView({ fileUrl, type });
  };

  const confirmDeleteMessage = async () => {
    try {
      await chatService.deleteMessage(messageToDelete);
      setMessages((prev) => prev.filter((m) => m.id !== messageToDelete));
    } catch (err) {
      onError?.(getErrorMessage(err, "Failed to delete message"));
    } finally {
      setMessageToDelete(null);
    }
  };

  const confirmDeleteFriend = () => {
    onDeleteFriend(activeContact.email);
    setShowDeleteFriendModal(false);
  };

  const confirmClearChat = async () => {
    try {
      await chatService.clearChat(activeContact.email);
      setMessages([]);
    } catch (err) {
      onError?.(getErrorMessage(err, "Failed to clear chat"));
    } finally {
      setShowClearChatModal(false);
    }
  };

  const groupMessagesByDate = () => {
    const grouped = [];
    let lastKey = null;
    messages.forEach((msg) => {
      const d = formatters.parseTimestamp(msg.timestamp) || new Date();
      const key = d.toDateString();
      if (key !== lastKey) {
        grouped.push({ type: "date", date: d });
        lastKey = key;
      }
      grouped.push({ type: "message", data: msg });
    });
    return grouped;
  };

  return (
    <main className={styles.chatArea}>
      {!activeContact ? (
        <WelcomeScreen />
      ) : (
        <>
          <ChatHeader
            contact={activeContact}
            status={status}
            typing={typing}
            onDeleteFriend={() => setShowDeleteFriendModal(true)}
            onClearChat={() => setShowClearChatModal(true)}
            onBack={onBack}
          />

          <div className={styles.messages} id="chat-messages">
            {loading ? (
              <div
                style={{
                  flex: 1,
                  display: "flex",
                  justifyContent: "center",
                  alignItems: "center",
                  color: "#00a884",
                }}
              >
                <i className="fa-solid fa-spinner fa-spin fa-2x"></i>
              </div>
            ) : (
              <>
                {groupMessagesByDate().map((item, i) =>
                  item.type === "date" ? (
                    <DateHeader key={`d-${i}`} date={item.date} />
                  ) : (
                    <MessageBubble
                      key={item.data.id || i}
                      message={item.data}
                      isOwn={
                        item.data.sender?.toLowerCase() ===
                        user?.email?.toLowerCase()
                      }
                      onDelete={handleDeleteMessageClick}
                      onMediaClick={handleMediaClick}
                      onMediaLoaded={() => {
                        scrollToBottom();
                      }}
                    />
                  ),
                )}
                <div style={{ height: "10px", flexShrink: 0 }} />
                <div ref={messagesEndRef} />
              </>
            )}
          </div>

          <MessageInput
            onSendMessage={sendMessage}
            onTyping={handleTyping}
            onError={onError}
          />
        </>
      )}

      {showDeleteFriendModal && (
        <ConfirmModal
          title="Delete Contact"
          message={`Are you sure you want to delete ${activeContact.name}? This will remove your entire chat history.`}
          onConfirm={confirmDeleteFriend}
          onCancel={() => setShowDeleteFriendModal(false)}
        />
      )}

      {showClearChatModal && (
        <ConfirmModal
          title="Clear Chat"
          message={`Are you sure you want to clear the chat with ${activeContact.name}? This action cannot be undone.`}
          onConfirm={confirmClearChat}
          onCancel={() => setShowClearChatModal(false)}
        />
      )}

      {messageToDelete && (
        <ConfirmModal
          title="Delete Message"
          message="This message will be deleted. This action cannot be undone."
          onConfirm={confirmDeleteMessage}
          onCancel={() => setMessageToDelete(null)}
        />
      )}

      {mediaToView && (
        <MediaModal
          fileUrl={mediaToView.fileUrl}
          type={mediaToView.type}
          onClose={() => setMediaToView(null)}
          onError={onError}
        />
      )}
    </main>
  );
};

export default ChatArea;
