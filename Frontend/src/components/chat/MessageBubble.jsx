import { useState } from "react";
import { formatters } from "../../utils/dateFormatter";
import { formatFileSize, getFileIconClass, getFileIconColor, handleFileOpen, isAllowedFileUrl, resolveFileUrl } from "../../utils/fileHelpers";
import styles from "./MessageBubble.module.css";
import CustomAudioPlayer from "./CustomAudioPlayer";

const MessageBubble = ({
  message,
  isOwn,
  onDelete,
  onMediaClick,
  onMediaLoaded,
}) => {
  const timeStr = formatters.messageTime(message.timestamp);
  const isRead = message.status === "READ";
  const fileUrl = isAllowedFileUrl(message.fileUrl) ? resolveFileUrl(message.fileUrl) : "";

  const [imgLoaded, setImgLoaded] = useState(false);
  const [videoLoaded, setVideoLoaded] = useState(false);

  const handleImageLoad = () => {
    setImgLoaded(true);
    if (onMediaLoaded) onMediaLoaded();
  };

  const handleVideoLoad = () => {
    setVideoLoaded(true);
    if (onMediaLoaded) onMediaLoaded();
  };

  const handleKeyboardActivate = (event, action) => {
    if (event.key === "Enter" || event.key === " ") {
      event.preventDefault();
      action();
    }
  };

  const renderContent = () => {
    let mediaContent = null;

    // IMAGE
    if (message.messageType === "IMAGE" && fileUrl) {
      mediaContent = (
        <div className={styles.imageContent}>
          {!imgLoaded && (
            <div className={styles.loadingOverlay}>
              <i className="fa-solid fa-spinner fa-spin"></i>
            </div>
          )}
          <img
            src={fileUrl}
            alt="Image"
            role="button"
            tabIndex={0}
            aria-label="View image"
            className={styles.messageImage}
            onLoad={handleImageLoad}
            onClick={() => onMediaClick(fileUrl, "IMAGE")}
            onKeyDown={(e) =>
              handleKeyboardActivate(e, () => onMediaClick(fileUrl, "IMAGE"))
            }
            style={{ display: imgLoaded ? "block" : "none" }}
            onError={(e) => {
              handleImageLoad(); // Stop spinner on error
              e.target.src =
                "data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iMjAwIiBoZWlnaHQ9IjIwMCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMTAwJSIgaGVpZ2h0PSIxMDAlIiBmaWxsPSIjZjBmMGYwIi8+PHRleHQgeD0iNTAlIiB5PSI1NSUiIGZvbnQtZmFtaWx5PSJBcmlhbCIgZm9udC1zaXplPSIxNCIgZmlsbD0iIzk5OSIgdGV4dC1hbmNob3I9Im1pZGRsZSIgZHk9Ii4zZW0iPkltYWdlIG5vdCBmb3VuZDwvdGV4dD48L3N2Zz4=";
            }}
          />
          {/* Keep a placeholder visible if hidden to avoid layout shift, or just rely on overlay */}
          {!imgLoaded && (
            <div style={{ width: "200px", height: "200px" }}></div>
          )}
        </div>
      );
    }
    // VIDEO
    else if (message.messageType === "VIDEO" && fileUrl) {
      mediaContent = (
        <div
          role="button"
          tabIndex={0}
          aria-label="Play video"
          className={styles.videoContainer}
          onClick={() => onMediaClick(fileUrl, "VIDEO")}
          onKeyDown={(e) =>
            handleKeyboardActivate(e, () => onMediaClick(fileUrl, "VIDEO"))
          }
        >
          {!videoLoaded && (
            <div className={styles.loadingOverlay}>
              <i className="fa-solid fa-spinner fa-spin"></i>
            </div>
          )}
          <video
            src={fileUrl}
            className={styles.messageVideo}
            preload="metadata"
            muted
            onLoadedData={handleVideoLoad}
          />
          {videoLoaded && (
            <div className={styles.playOverlay}>
              <i className={`fa-solid fa-play ${styles.playIcon}`}></i>
            </div>
          )}
        </div>
      );
    }
    // AUDIO
    else if (message.messageType === "AUDIO" && fileUrl) {
      mediaContent = (
        <div
          className={styles.audioContent}
          style={{ minWidth: "250px", padding: "10px" }}
        >
          <CustomAudioPlayer src={fileUrl} />
        </div>
      );
    }
    // FILE / DOCUMENT
    else if (
      (message.messageType === "DOCUMENT" || message.messageType === "FILE") &&
      message.fileName
    ) {
      mediaContent = (
        <div
          role="button"
          tabIndex={fileUrl ? 0 : undefined}
          aria-label={`Open ${message.fileName}`}
          className={isOwn ? styles.fileContentOwn : styles.fileContentOther}
          onClick={() => {
            if (fileUrl) handleFileOpen(fileUrl, message.fileName);
          }}
          onKeyDown={(e) => {
            if (fileUrl) {
              handleKeyboardActivate(e, () =>
                handleFileOpen(fileUrl, message.fileName),
              );
            }
          }}
        >
          <div className={styles.fileIcon}>
            <i
              className={getFileIconClass(message.fileName)}
              style={{
                fontSize: "24px",
                color: getFileIconColor(message.fileName),
              }}
            ></i>
          </div>

          <div className={styles.fileInfo}>
            <div className={styles.fileName}>{message.fileName}</div>
            <div className={styles.fileSize}>
              {formatFileSize(message.fileSize || 0)}
            </div>
          </div>
          <div className={styles.downloadBtn}>
            <i className="fa-solid fa-download"></i>
          </div>
        </div>
      );
    }

    // Only render text if it's purely text OR if it's a caption (exclude empty strings)
    const hasText = message.content && message.content.trim().length > 0;

    if (!mediaContent && !hasText) {
      return <em style={{ color: "#999" }}>[Empty message]</em>;
    }

    return (
      <div className={styles.bubbleContent}>
        {mediaContent}
        {hasText && (
          <span
            className={styles.messageText}
            style={mediaContent ? { marginTop: "5px", display: "block" } : {}}
          >
            {message.content}
          </span>
        )}
      </div>
    );
  };

  return (
    <div
      className={`${styles.message} ${isOwn ? styles.myMessage : styles.otherMessage}`}
    >
      <div className={styles.messageContent}>
        {renderContent()}
        <div className={styles.msgMeta}>
          {isOwn && message.id && !String(message.id).startsWith("temp") && (
            <button
              type="button"
              className={styles.deleteBtn}
              onClick={(e) => {
                e.stopPropagation();
                onDelete(message.id);
              }}
              aria-label="Delete message"
              title="Delete"
            >
              <i className="fa-solid fa-trash"></i>
            </button>
          )}
          {timeStr && <span className={styles.msgTime}>{timeStr}</span>}
          {isOwn && (
            <span className={styles.tick}>
              <i
                className={`fa-solid ${isRead ? "fa-check-double" : "fa-check"}`}
                style={{
                  color: isRead ? "#53bdeb" : "#8696a0",
                  fontSize: "10px",
                }}
              />
            </span>
          )}
        </div>
      </div>
    </div>
  );
};

export default MessageBubble;
