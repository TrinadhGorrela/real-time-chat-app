import { useState } from "react";
import friendService from "../../services/friendService";
import { getErrorMessage } from "../../utils/errorMessage";
import { useModalFocus } from "../../hooks/useModalFocus";
import styles from "./Modal.module.css";

const AddFriendModal = ({ onClose, onSuccess, onError }) => {
  const [email, setEmail] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const dialogRef = useModalFocus(onClose);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError("");
    setLoading(true);
    try {
      await friendService.sendFriendRequest(email.trim().toLowerCase());
      if (onSuccess) onSuccess();
      setEmail("");
    } catch (err) {
      const message = getErrorMessage(err, "Failed to send friend request");
      setError(message);
      onError?.(message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className={styles.modal} onClick={onClose}>
      <div
        ref={dialogRef}
        className={styles.modalContent}
        role="dialog"
        aria-modal="true"
        aria-labelledby="add-friend-modal-title"
        onClick={(e) => e.stopPropagation()}
      >
        <h3 id="add-friend-modal-title">Add Friend</h3>
        {error && <div className={styles.error}>{error}</div>}
        <form onSubmit={handleSubmit}>
          <input
            type="email"
            className={styles.input}
            placeholder="Enter friend's email"
            aria-label="Friend email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            required
            autoFocus
          />
          <div className={styles.buttonGroup}>
            <button
              type="submit"
              className={styles.btnPrimary}
              disabled={loading}
            >
              {loading ? "Sending..." : "Send Request"}
            </button>
            <button
              type="button"
              className={styles.btnSecondary}
              onClick={onClose}
            >
              Cancel
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};

export default AddFriendModal;
