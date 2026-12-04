import asyncio
import json
import re
import unittest
from contextlib import AsyncExitStack
from pathlib import Path

from websockets.asyncio.client import connect

from relay import websocket_server


def client_protocol():
    source = (
        Path(__file__).resolve().parents[1]
        / "app/src/main/java/com/example/potionsanddungeons/LanRoom.kt"
    )
    match = re.search(
        r"^internal const val PROTOCOL = (\d+)\s*$",
        source.read_text(encoding="utf-8"),
        re.MULTILINE,
    )
    if match is None:
        raise AssertionError("Could not find the game network protocol in LanRoom.kt")
    protocol = int(match.group(1))
    if protocol < 1:
        raise AssertionError("The game network protocol must be positive")
    return protocol


class RelayTest(unittest.IsolatedAsyncioTestCase):
    async def test_render_health_check_reports_ready(self):
        async with asyncio.timeout(5), websocket_server("127.0.0.1", 0) as server:
            port = server.sockets[0].getsockname()[1]
            reader, writer = await asyncio.open_connection("127.0.0.1", port)
            try:
                writer.write(
                    b"GET /healthz HTTP/1.1\r\nHost: localhost\r\n"
                    b"Connection: close\r\n\r\n"
                )
                await writer.drain()
                headers = await reader.readuntil(b"\r\n\r\n")
                self.assertEqual(b"200", headers.split(b" ", 2)[1])
                self.assertEqual(b"OK\n", await reader.readexactly(3))
            finally:
                writer.close()
                await writer.wait_closed()

    async def test_directory_lists_only_public_joinable_rooms_for_this_protocol(self):
        protocol = client_protocol()
        async with asyncio.timeout(10), AsyncExitStack() as stack:
            server = await stack.enter_async_context(websocket_server("127.0.0.1", 0))
            endpoint = f"ws://127.0.0.1:{server.sockets[0].getsockname()[1]}/relay"

            async def socket(**handshake):
                websocket = await stack.enter_async_context(connect(endpoint))
                await websocket.send(json.dumps(handshake))
                return websocket, json.loads(await websocket.recv())

            async def listings():
                async with connect(endpoint) as client:
                    await client.send(json.dumps(dict(role="list", protocol=protocol)))
                    reply = json.loads(await client.recv())
                    self.assertEqual("rooms", reply["type"])
                    return reply["rooms"]

            host, room = await socket(role="host", protocol=protocol, title="  Ведущий  ")
            await socket(role="host")
            await socket(role="host", protocol=protocol)
            await socket(role="host", protocol=protocol - 1, title="Старая версия")
            self.assertEqual([dict(code=room["code"], title="Ведущий", players=1, capacity=8)], await listings())

            async def update(players, open):
                await host.send(json.dumps(dict(type="listing", players=players, open=open)))
                self.assertEqual("ping", json.loads(await host.recv())["type"])

            await update(3, True)
            self.assertEqual(3, (await listings())[0]["players"])
            await update(8, True)
            self.assertEqual([], await listings())
            await update(3, False)
            self.assertEqual([], await listings())
            await update(2, True)
            self.assertEqual(2, (await listings())[0]["players"])
            await host.close()
            while await listings():
                await asyncio.sleep(0.01)

    async def test_relays_two_rooms_independently(self):
        async with asyncio.timeout(10), AsyncExitStack() as stack:
            server = await stack.enter_async_context(websocket_server("127.0.0.1", 0))
            port = server.sockets[0].getsockname()[1]
            endpoint = f"ws://127.0.0.1:{port}/relay"

            async def socket(**handshake):
                websocket = await stack.enter_async_context(connect(endpoint))
                await websocket.send(json.dumps(handshake))
                return websocket

            hosts = [await socket(role="host") for _ in range(2)]
            rooms = [json.loads(await host.recv()) for host in hosts]
            self.assertTrue(all(room["type"] == "room" for room in rooms))
            self.assertNotEqual(rooms[0]["code"], rooms[1]["code"])
            guests = []
            peers = []
            for host, room in zip(hosts, rooms):
                guest = await socket(role="guest", code=room["code"])
                ticket = json.loads(await host.recv())
                self.assertEqual("peer", ticket["type"])
                peer = await socket(role="peer", code=room["code"], key=room["key"], ticket=ticket["ticket"])
                self.assertEqual("ready", json.loads(await guest.recv())["type"])
                guests.append(guest)
                peers.append(peer)

            messages = [json.dumps({"room": number, "data": "я" * 70_000}, ensure_ascii=False) for number in range(2)]
            await asyncio.gather(*(guest.send(message) for guest, message in zip(guests, messages)))
            self.assertEqual(messages, [await peer.recv() for peer in peers])
            await asyncio.gather(*(peer.send(message) for peer, message in zip(peers, messages)))
            self.assertEqual(messages, [await guest.recv() for guest in guests])
