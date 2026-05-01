type MessageHandler = (data: any) => void;

export function connectPipelineWebSocket(
  projectId: string,
  onMessage: MessageHandler
): WebSocket {
  const wsProtocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
  const wsHost = window.location.host;
  const ws = new WebSocket(`${wsProtocol}//${wsHost}/ws/pipeline?projectId=${projectId}`);

  ws.onmessage = (event) => {
    try {
      const data = JSON.parse(event.data);
      onMessage(data);
    } catch (err) {
      console.error('Failed to parse WebSocket message:', err);
    }
  };

  ws.onerror = (err) => {
    console.error('WebSocket error:', err);
  };

  return ws;
}
