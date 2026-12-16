import styles from "./Modal.module.css";
import { useModalFocus } from "../../hooks/useModalFocus";

const ConfirmModal = ({
  title,
  message,
  onConfirm,
  onCancel,
  confirmText = "Delete",
  isDanger = true,
}) => {
  const handleDismiss = onCancel || onConfirm;
  const dialogRef = useModalFocus(handleDismiss);

  return (
    <div className={styles.modalOverlay} onClick={handleDismiss}>
      <div
        ref={dialogRef}
        className={styles.modalContent}
        role="dialog"
        aria-modal="true"
        aria-labelledby="confirm-modal-title"
        style={{ maxWidth: "350px" }}
        onClick={(e) => e.stopPropagation()}
      >
        <h3 id="confirm-modal-title">{title}</h3>
        <p>{message}</p>

        <div className={styles.buttonGroup}>
          <button
            type="button"
            className={isDanger ? styles.btnDanger : styles.btnPrimary}
            onClick={onConfirm}
          >
            {confirmText}
          </button>
          {onCancel && (
            <button
              type="button"
              className={styles.btnSecondary}
              onClick={onCancel}
            >
              Cancel
            </button>
          )}
        </div>
      </div>
    </div>
  );
};

export default ConfirmModal;
