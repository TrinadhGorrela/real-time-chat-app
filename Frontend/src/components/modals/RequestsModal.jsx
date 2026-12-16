import friendService from "../../services/friendService";
import { getErrorMessage } from "../../utils/errorMessage";
import { useModalFocus } from "../../hooks/useModalFocus";
import styles from "./Modal.module.css";

const RequestsModal = ({ requests, onClose, onAccept, onDecline, onError }) => {
  const dialogRef = useModalFocus(onClose);

  const handleAccept = async (id) => {
    try {
      await friendService.acceptRequest(id);
      if (onAccept) onAccept();
    } catch (err) {
      onError?.(getErrorMessage(err, "Failed to accept request"));
    }
  };

  const handleDecline = async (id) => {
    try {
      await friendService.declineRequest(id);
      if (onDecline) onDecline();
    } catch (err) {
      onError?.(getErrorMessage(err, "Failed to decline request"));
    }
  };

  return (
    <div className={styles.modal} onClick={onClose}>
      <div
        ref={dialogRef}
        className={styles.modalContent}
        role="dialog"
        aria-modal="true"
        aria-labelledby="requests-modal-title"
        onClick={(e) => e.stopPropagation()}
      >
        <h3 id="requests-modal-title">Friend Requests</h3>
        <div className={styles.requestList}>
          {requests.length === 0 ? (
            <p style={{ color: "#8696a0", padding: "10px 0" }}>
              No pending requests
            </p>
          ) : (
            requests.map((r) => (
              <div key={r.id} className={styles.requestRow}>
                <span className={styles.requestEmail}>{r.friendEmail}</span>
                <div className={styles.requestActions}>
                  <button
                    type="button"
                    className={styles.btnAccept}
                    onClick={() => handleAccept(r.id)}
                  >
                    Accept
                  </button>
                  <button
                    type="button"
                    className={styles.btnDecline}
                    onClick={() => handleDecline(r.id)}
                  >
                    Decline
                  </button>
                </div>
              </div>
            ))
          )}
        </div>
        <button type="button" className={styles.btnSecondary} onClick={onClose}>
          Close
        </button>
      </div>
    </div>
  );
};

export default RequestsModal;
