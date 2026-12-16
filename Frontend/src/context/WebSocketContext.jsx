import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
} from "react";
import { Client } from "@stomp/stompjs";
import SockJS from "sockjs-client";
import { useAuth } from "./AuthContext";

const WebSocketContext = createContext(null);

export const WebSocketProvider = ({ children }) => {
  const [stompClient, setStompClient] = useState(null);
  const [connected, setConnected] = useState(false);
  const [error, setError] = useState("");
  const clientRef = useRef(null);
  const { user, token } = useAuth();
  const email = user?.email;

  const disconnect = useCallback(() => {
    if (clientRef.current) {
      clientRef.current.deactivate();
      clientRef.current = null;
      setStompClient(null);
      setConnected(false);
    }
  }, []);

  useEffect(() => {
    if (!email || !token) {
      disconnect();
      return undefined;
    }

    const client = new Client({
      webSocketFactory: () => new SockJS(import.meta.env.VITE_WS_URL),
      reconnectDelay: 5000,
      heartbeatIncoming: 4000,
      heartbeatOutgoing: 4000,
      connectHeaders: {
        Authorization: `Bearer ${token}`,
      },
    });

    client.onConnect = () => {
      if (clientRef.current !== client) return;
      setConnected(true);
      setError("");
      setStompClient(client);
    };

    client.onStompError = (frame) => {
      if (clientRef.current !== client) return;
      console.error("STOMP Error:", frame);
      setConnected(false);
      setError("Connection error. Reconnecting...");
    };

    client.onWebSocketError = () => {
      if (clientRef.current !== client) return;
      setConnected(false);
      setError("WebSocket connection lost. Reconnecting...");
    };

    client.onWebSocketClose = () => {
      if (clientRef.current !== client) return;
      setConnected(false);
    };

    client.onDisconnect = () => {
      if (clientRef.current !== client) return;
      setConnected(false);
    };

    clientRef.current = client;
    client.activate();

    return () => {
      if (clientRef.current === client) {
        clientRef.current.deactivate();
        clientRef.current = null;
      }
      setConnected(false);
      setStompClient(null);
    };
  }, [email, token, disconnect]);

  const subscribe = useCallback((destination, callback) => {
    const client = clientRef.current;
    if (client?.connected) {
      return client.subscribe(destination, callback);
    }
    return null;
  }, []);

  const send = useCallback((destination, body) => {
    const client = clientRef.current;
    if (client?.connected) {
      client.publish({ destination, body: JSON.stringify(body) });
      return true;
    }
    return false;
  }, []);

  const value = useMemo(
    () => ({ stompClient, connected, error, subscribe, send, disconnect }),
    [stompClient, connected, error, subscribe, send, disconnect],
  );

  return (
    <WebSocketContext.Provider value={value}>
      {children}
    </WebSocketContext.Provider>
  );
};

export const useWebSocket = () => {
  const context = useContext(WebSocketContext);
  if (!context) {
    throw new Error("useWebSocket must be used within WebSocketProvider");
  }
  return context;
};
