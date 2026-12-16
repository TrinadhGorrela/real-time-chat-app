import { isAllowedFileUrl, resolveFileUrl } from "../../utils/fileHelpers";
import { getErrorMessage } from "../../utils/errorMessage";
import { useModalFocus } from "../../hooks/useModalFocus";
import styles from "./MediaModal.module.css";

const MediaModal = ({ fileUrl, type, onClose, onError }) => {
  const resolvedUrl = isAllowedFileUrl(fileUrl) ? resolveFileUrl(fileUrl) : "";
  const dialogRef = useModalFocus(onClose);

  return (
    <div
      ref={dialogRef}
      className={styles.overlay}
      role="dialog"
      aria-modal="true"
      aria-label="Media viewer"
      onClick={onClose}
    >
      <div className={styles.header}>
        <button
          type="button"
          className={styles.actionBtn}
          onClick={(e) => {
            e.stopPropagation();
            handleDownload(resolvedUrl, onError);
          }}
          aria-label="Download file"
          title="Download"
        >
          <i className="fa-solid fa-download"></i>
        </button>
        <button
          type="button"
          className={styles.actionBtn}
          onClick={onClose}
          aria-label="Close media viewer"
          title="Close"
        >
          <i className="fa-solid fa-xmark"></i>
        </button>
      </div>
      <div className={styles.content} onClick={(e) => e.stopPropagation()}>
        {type === "VIDEO" ? (
          <video src={resolvedUrl} controls autoPlay className={styles.media} />
        ) : (
          <img src={resolvedUrl} alt="Media" className={styles.media} />
        )}
      </div>
    </div>
  );
};

const handleDownload = async (url, onError) => {
  if (!url) {
    onError?.("Invalid file URL");
    return;
  }
  try {
    const response = await fetch(url);
    if (!response.ok) throw new Error("File download failed");

    const blob = await response.blob();
    const blobUrl = window.URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.style.display = "none";
    a.href = blobUrl;
    const pathname = new URL(url, window.location.origin).pathname;
    a.download = pathname.split("/").pop() || "download";
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    window.URL.revokeObjectURL(blobUrl);
  } catch (error) {
    onError?.(getErrorMessage(error, "Download failed"));
    window.open(url, "_blank", "noopener,noreferrer");
  }
};

export default MediaModal;
