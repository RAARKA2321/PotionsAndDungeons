import asyncio
import json
import os
import unittest
from unittest.mock import patch
from websockets.asyncio.client import connect

from relay import websocket_server
from reports import Reports, telegram


def report(**overrides):
    data = dict(version="2.0.0-mobile-preview.2", platform="Android",
                actual="Карта зависла", steps="Шаг 1\nШаг 2", expected="Новый ход")
    return json.dumps({**data, **overrides}, ensure_ascii=False)


class ReportTest(unittest.IsolatedAsyncioTestCase):
    def setUp(self):
        self.enterContext(patch.dict(os.environ, TELEGRAM_BOT_TOKEN="123:test", TELEGRAM_CHAT_ID="123"))
        self.delivery = self.enterContext(patch("reports.telegram", return_value="sent"))

    async def test_form_to_private_message(self):
        async with websocket_server("127.0.0.1", 0) as server:
            endpoint = f"ws://127.0.0.1:{server.sockets[0].getsockname()[1]}/reports"
            async with connect(endpoint) as ws:
                await ws.send(report())
                self.assertEqual(json.loads(await ws.recv()), {"status": "sent"})
        self.delivery.assert_called_once()
        token, chat, text = self.delivery.call_args.args
        self.assertEqual((token, chat), ("123:test", "123"))
        for part in json.loads(report()).values():
            self.assertIn(part, text)

    async def test_invalid_input_cannot_select_recipient(self):
        handler = Reports()
        for data in [b'bytes', 'null', '{', report(chat_id=10), report(actual=" "),
                     report(steps=None), report(expected="😅" * 301), report(platform="abc")]:
            self.assertEqual(await handler.submit(data, "local"), "invalid")
        self.delivery.assert_not_called()

    async def test_retries_and_limit(self):
        handler = Reports()
        for _ in range(2):
            self.assertEqual(await handler.submit(report(), "a"), "sent")
        self.delivery.assert_called_once()
        for value in ("1", "2"):
            self.assertEqual(await handler.submit(report(actual=value), "a"), "sent")
        self.assertEqual(await handler.submit(report(actual="3"), "a"), "limited")

    async def test_no_false_confirmation(self):
        with patch.dict(os.environ, TELEGRAM_BOT_TOKEN=""):
            self.assertEqual(await Reports().submit(report(), "a"), "unavailable")
        self.delivery.assert_not_called()
        self.delivery.return_value = "unknown"
        self.assertEqual(await Reports().submit(report(), "a"), "unknown")

    def test_telegram_ack(self):
        with patch("reports.http.client.HTTPSConnection") as client:
            response = client.return_value.getresponse.return_value
            response.status = 200
            response.read.return_value = b'{"ok":false}'
            self.assertEqual(telegram("123:test", "123", "x"), "unavailable")
            response.read.return_value = b'{"ok":true}'
            self.assertEqual(telegram("123:test", "123", "<b>"), "sent")
            payload = json.loads(client.return_value.request.call_args.args[2])
            self.assertNotIn("parse_mode", payload)
            self.assertTrue(payload["link_preview_options"]["is_disabled"])
            self.assertEqual(payload["chat_id"], "123")
