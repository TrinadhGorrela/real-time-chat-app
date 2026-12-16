import styles from "./Toast.module.css";

const Toast = ({ message }) => (
  <div className={styles.toast} role="status" aria-live="polite">
    <i className="fa-solid fa-message"></i>
    <span>{message}</span>
  </div>
);

export default Toast;
