import styles from "./Modal.module.css";
import { useModalFocus } from "../../hooks/useModalFocus";

const LogoutModal = ({ onConfirm, onCancel }) => {
  const dialogRef = useModalFocus(onCancel);

  return (
    <div className={styles.modal} onClick={onCancel}>
      <div
        ref={dialogRef}
        className={styles.modalContent}
        role="dialog"
        aria-modal="true"
        aria-labelledby="logout-modal-title"
        style={{ maxWidth: "300px", textAlign: "center" }}
        onClick={(e) => e.stopPropagation()}
      >
        <h3 id="logout-modal-title">Logout</h3>
        <p>Are you sure you want to log out of your account</p>
        <div
          style={{
            display: "flex",
            gap: "10px",
            justifyContent: "center",
            marginTop: "20px",
          }}
        >
          <button
            type="button"
            className={styles.btnDanger}
            onClick={onConfirm}
          >
            Logout
          </button>
          <button type="button" className={styles.btnSecondary} onClick={onCancel}>
            Cancel
          </button>
        </div>
      </div>
    </div>
  );
};

export default LogoutModal;
