"""Local chat completions fixture. Never forwards requests or logs payloads."""
import json
import ssl
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

SERVER = Path(__file__).resolve().parents[2] / "app/build/generated/aiFixture/server"
RESPONSES = {
    "tea break": "COMMAND: timer 5 minutes",
    "team day": "CAPTION: What a team",
    "bad task": "COMMAND: delete all",
    "hello": "ANSWER: Ready",
}


class Handler(BaseHTTPRequestHandler):
    def reply(self, status, body):
        data = json.dumps(body).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def log_message(self, *_):
        pass

    def do_GET(self):
        if self.path == "/health":
            return self.reply(200, {"ok": True})
        self.reply(404, {"error": "Unknown path"})

    def do_POST(self):
        if self.path != "/v1/chat/completions":
            return self.reply(404, {"error": "Unknown path"})
        if self.headers.get("Authorization") != "Bearer fakekey":
            return self.reply(401, {"error": "Expected fixture credential"})
        try:
            size = int(self.headers.get("Content-Length", "0"))
            if not 0 < size <= 65536:
                return self.reply(400, {"error": "Invalid content length"})
            request = json.loads(self.rfile.read(size))
            if request["model"] != "demo":
                return self.reply(400, {"error": "Expected demo model"})
            message = request["messages"][-1]
            if message["role"] != "user":
                return self.reply(400, {"error": "Expected user message"})
            text = RESPONSES[message["content"].strip().lower()]
        except (ValueError, TypeError, AttributeError, KeyError, IndexError):
            return self.reply(400, {"error": "Unexpected fixture input"})
        self.reply(200, {
            "id": "chatcmpl-fixture",
            "object": "chat.completion",
            "model": "demo",
            "choices": [{
                "index": 0,
                "message": {"role": "assistant", "content": text},
                "finish_reason": "stop",
            }],
        })


if __name__ == "__main__":
    context = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
    context.load_cert_chain(SERVER / "localhost.pem", SERVER / "key.pem")
    with ThreadingHTTPServer(("127.0.0.1", 8443), Handler) as server:
        server.socket = context.wrap_socket(server.socket, server_side=True)
        server.serve_forever()
