import { useState, useEffect, useRef } from "react";
import { formatters } from "../../utils/dateFormatter";
import styles from "./ChatHeader.module.css";

const ChatHeader = ({
  contact,
  status,
  typing,
  onDeleteFriend,
  onBack,
  onClearChat,
}) => {
  const [showMenu, setShowMenu] = useState(false);
  const [, setTimeTick] = useState(0);
  const menuRef = useRef(null);
  const kebabBtnRef = useRef(null);

  useEffect(() => {
    if (status.isOnline || !status.lastSeen) return undefined;
    const interval = setInterval(() => {
      setTimeTick((tick) => tick + 1);
    }, 30000);
    return () => clearInterval(interval);
  }, [status.isOnline, status.lastSeen]);

  useEffect(() => {
    const handleClickOutside = (event) => {
      if (menuRef.current && !menuRef.current.contains(event.target)) {
        setShowMenu(false);
      }
    };

    const handleKeyDown = (event) => {
      if (event.key === "Escape") {
        setShowMenu(false);
        kebabBtnRef.current?.focus();
      }
    };

    if (showMenu) {
      document.addEventListener("mousedown", handleClickOutside);
      document.addEventListener("keydown", handleKeyDown);
    }
    return () => {
      document.removeEventListener("mousedown", handleClickOutside);
      document.removeEventListener("keydown", handleKeyDown);
    };
  }, [showMenu]);

  const toggleMenu = (e) => {
    e.stopPropagation();
    setShowMenu(!showMenu);
  };

  const handleDelete = () => {
    setShowMenu(false);
    onDeleteFriend();
  };

  const handleClearChat = () => {
    setShowMenu(false);
    onClearChat();
  };

  return (
    <div className={styles.chatHeader}>
      <div className={styles.userInfo}>
        {onBack && (
          <button
            type="button"
            className={styles.backBtn}
            onClick={onBack}
            aria-label="Back to contacts"
          >
            <i className="fa-solid fa-arrow-left"></i>
          </button>
        )}

        <div className={styles.userAvatar}>
          <img src="/image/User.jpg" alt="Profile" />
        </div>

        <div className={styles.userDetails}>
          <span className={styles.userName}>{contact.name}</span>

          <div className={styles.statusContainer}>
            {typing ? (
              <div className={styles.typingIndicator} aria-live="polite">
                <span>typing</span>
                <span className={styles.typingDots} aria-hidden="true">
                  <span className={styles.typingDot}></span>
                  <span className={styles.typingDot}></span>
                  <span className={styles.typingDot}></span>
                </span>
              </div>
            ) : (
              <div className={styles.userStatus}>
                <span
                  className={styles.statusIndicator}
                  style={{
                    background: status.isOnline ? "#31a24c" : "#8696a0",
                  }}
                ></span>
                <span className={styles.statusText}>
                  {status.isOnline
                    ? "Online"
                    : status.lastSeen
                      ? `Last seen ${formatters.relativeTime(status.lastSeen)}`
                      : "Offline"}
                </span>
              </div>
            )}
          </div>
        </div>
      </div>

      <div className={styles.userActions} ref={menuRef}>
        <button
          ref={kebabBtnRef}
          type="button"
          className={styles.kebabBtn}
          onClick={toggleMenu}
          aria-label={showMenu ? "Close chat menu" : "Open chat menu"}
          aria-expanded={showMenu}
          aria-haspopup="menu"
        >
          <i className="fa-solid fa-ellipsis-vertical"></i>
        </button>
        {showMenu && (
          <div className={styles.actionDropdown} role="menu">
            <button
              type="button"
              role="menuitem"
              className={`${styles.actionItem} ${styles.clear}`}
              onClick={handleClearChat}
            >
              <i className="fa-solid fa-broom"></i>
              <span>Clear Chat</span>
            </button>
            <div className={styles.menuDivider} role="separator" />
            <button
              type="button"
              role="menuitem"
              className={`${styles.actionItem} ${styles.delete}`}
              onClick={handleDelete}
            >
              <i className="fa-solid fa-trash"></i>
              <span>Delete Friend</span>
            </button>
          </div>
        )}
      </div>
    </div>
  );
};

export default ChatHeader;
