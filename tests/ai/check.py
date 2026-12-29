"""Probe the running HTTPS stub without using an API key or outside network."""
import http.client
import json
import ssl
from pathlib import Path

ca = Path(__file__).resolve().parents[2] / "app/build/generated/aiFixture/res/raw/fixture_ca.pem"
context = ssl.create_default_context(cafile=ca)


def post(text, key="fakekey"):
    connection = http.client.HTTPSConnection("localhost", 8443, context=context, timeout=4)
    try:
        content = {"model": "demo", "messages": [{"role": "user", "content": text}]}
        connection.request("POST", "/v1/chat/completions", json.dumps(content),
                           {"Content-Type": "application/json", "Authorization": "Bearer " + key})
        reply = connection.getresponse()
        return reply.status, json.load(reply)
    finally:
        connection.close()


for prompt, expected in [
    ("tea break", "COMMAND: timer 5 minutes"),
    ("team day", "CAPTION: What a team"),
    ("bad task", "COMMAND: delete all"),
    ("hello", "ANSWER: Ready"),
]:
    status, result = post(prompt)
    assert status == 200 and result["choices"][0]["message"]["content"] == expected
assert post("hello", "wrong")[0] == 401
assert post("unexpected")[0] == 400
print("Six local TLS fixture checks passed.")
