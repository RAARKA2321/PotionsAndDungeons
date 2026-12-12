"""Private in-game reports. No player account, log upload or client-side bot key."""
import asyncio
import hashlib
import http.client
import json
import os
import re
import time
from collections import deque

from websockets.exceptions import ConnectionClosed


def format_report(data):
    limits = {"version": 48, "platform": 24, "actual": 1200, "steps": 1000, "expected": 600}
    if not isinstance(data, dict) or data.keys() != limits.keys():
        raise ValueError
    for key, limit in limits.items():
        value = data[key]
        if not isinstance(value, str) or len(value.encode("utf-16-le")) > limit * 2:
            raise ValueError
        data[key] = re.sub(r"[\x00-\x08\x0b-\x1f\u202a-\u202e\u2066-\u2069]", "", value).strip()
    if data["platform"] not in ("Windows", "Android", "Не определена"):
        raise ValueError
    if not data["actual"] or not re.fullmatch(r"[\w.+ ()-]+", data["version"]):
        raise ValueError
    return (f"🐞 Potions and Dungeons · {data['platform']} · {data['version']}\n\n"
            f"Что произошло?\n{data['actual']}\n\n"
            f"Как повторить?\n{data['steps'] or 'Не указано'}\n\n"
            f"Что ожидалось?\n{data['expected'] or 'Не указано'}")


def telegram(token, chat, text):
    conn = http.client.HTTPSConnection("api.telegram.org", timeout=10)
    try:
        payload = json.dumps({"chat_id": chat, "text": text, "link_preview_options": {"is_disabled": True}})
        conn.request("POST", f"/bot{token}/sendMessage", payload, {"Content-Type": "application/json"})
        response = conn.getresponse()
        if response.status == 429:
            return "limited"
        if response.status != 200:
            return "unavailable"
        return "sent" if json.loads(response.read(65536)).get("ok") is True else "unavailable"
    except (OSError, http.client.HTTPException, ValueError, AttributeError):
        return "unknown"
    finally:
        conn.close()


class Reports:
    def __init__(self):
        self.token = os.getenv("TELEGRAM_BOT_TOKEN", "").strip()
        self.chat = os.getenv("TELEGRAM_CHAT_ID", "").strip()
        self.recent = deque()
        self.lock = asyncio.Lock()

    async def submit(self, raw, client):
        if not isinstance(raw, str) or len(raw) > 20000:
            return "invalid"
        try:
            text = format_report(json.loads(raw))
        except (ValueError, RecursionError):
            return "invalid"
        if not re.fullmatch(r"[0-9]+:[\w-]+", self.token) or not re.fullmatch(r"[1-9][0-9]*", self.chat):
            return "unavailable"
        now = time.monotonic()
        while self.recent and now - self.recent[0][0] >= 60:
            self.recent.popleft()
        digest = hashlib.sha256(text.encode()).digest()
        if any(ip == client and previous == digest and ok for _, ip, previous, ok in self.recent):
            return "sent"
        if self.lock.locked() or len(self.recent) >= 12 or sum(x[1] == client for x in self.recent) >= 3:
            return "limited"
        async with self.lock:
            entry = [now, client, digest, False]
            self.recent.append(entry)
            result = await asyncio.to_thread(telegram, self.token, self.chat, text)
            entry[3] = result == "sent"
            return result

    async def handle(self, ws):
        try:
            raw = await asyncio.wait_for(ws.recv(), 10)
            # Global cap also applies when behind a proxy. Never use a client-provided chat ID.
            client = ws.remote_address[0]
            result = await self.submit(raw, client)
            await ws.send(json.dumps({"status": result}))
        except (ConnectionClosed, TimeoutError):
            pass
