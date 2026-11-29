import asyncio
import json
import unittest
from contextlib import AsyncExitStack

from websockets.asyncio.client import connect

from relay import websocket_server


class RelayTest(unittest.IsolatedAsyncioTestCase):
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
