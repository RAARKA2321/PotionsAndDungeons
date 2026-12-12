"""Internet relay for Potions and Dungeons rooms."""

import argparse
import asyncio
import json
import os
import secrets
import ssl
import struct
from contextlib import asynccontextmanager
from dataclasses import dataclass, field
from http import HTTPStatus

from reports import Reports

MAX_GAME_FRAME = 2 * 1024 * 1024


@dataclass
class Peer:
    reader: asyncio.StreamReader
    writer: asyncio.StreamWriter
    finished: asyncio.Future


@dataclass
class Room:
    control: asyncio.StreamWriter
    key: str = field(default_factory=lambda: secrets.token_hex(32))
    pending: dict = field(default_factory=dict)
    guests: set = field(default_factory=set)
    title: str = ""
    protocol: int = 0
    players: int = 1
    capacity: int = 8
    joinable: bool = True


async def read_message(reader):
    size, = struct.unpack("!I", await reader.readexactly(4))
    if not 1 <= size <= 4096:
        raise ValueError("Invalid handshake frame size")
    message = json.loads(await reader.readexactly(size))
    if not isinstance(message, dict):
        raise ValueError("Invalid handshake message")
    return message


async def send(writer, **message):
    data = json.dumps(message).encode()
    writer.write(struct.pack("!I", len(data)) + data)
    await asyncio.wait_for(writer.drain(), 5)


async def forward(reader, writer):
    while data := await reader.read(65536):
        writer.write(data)
        await asyncio.wait_for(writer.drain(), 15)


async def until_disconnect(*directions):
    tasks = [asyncio.create_task(direction) for direction in directions]
    try:
        await asyncio.wait(tasks, return_when=asyncio.FIRST_COMPLETED)
    finally:
        for task in tasks:
            task.cancel()
        await asyncio.gather(*tasks, return_exceptions=True)


async def bridge(guest_reader, guest_writer, peer):
    await until_disconnect(forward(guest_reader, peer.writer), forward(peer.reader, guest_writer))


class Relay:
    def __init__(self):
        self.rooms = {}
        self.connections = 0

    async def handle(self, reader, writer):
        if self.connections >= 1024:
            writer.close()
            return
        self.connections += 1
        try:
            request = await asyncio.wait_for(read_message(reader), 5)
            role = request.get("role")
            if role == "host":
                await self.host(reader, writer, request)
            elif role == "list":
                protocol = request.get("protocol")
                await send(writer, type="rooms", rooms=[
                    dict(code=code, title=room.title, players=room.players, capacity=room.capacity)
                    for code, room in self.rooms.items()
                    if type(protocol) is int and room.protocol == protocol and room.title and room.joinable
                ])
            elif role == "guest":
                await self.guest(reader, writer, request)
            elif role == "peer":
                await self.peer(reader, writer, request)
            else:
                await send(writer, type="rejected")
        except (OSError, EOFError, TimeoutError, ValueError):
            pass
        finally:
            self.connections -= 1
            writer.close()

    async def host(self, reader, writer, request):
        if len(self.rooms) >= 128:
            await send(writer, type="rejected")
            return
        code = f"{secrets.randbelow(1_000_000):06d}"
        while code in self.rooms:
            code = f"{secrets.randbelow(1_000_000):06d}"
        room = self.rooms[code] = Room(writer)
        title, protocol = request.get("title"), request.get("protocol")
        if isinstance(title, str) and type(protocol) is int:
            room.title = " ".join(title.split())[:32].encode("utf-8", errors="replace").decode("utf-8")
            room.protocol = protocol
        update = asyncio.create_task(read_message(reader))
        try:
            await send(writer, type="room", code=code, key=room.key, directory=True)
            while True:
                if (await asyncio.wait([update], timeout=10))[0]:
                    state = update.result()
                    players = state.get("players")
                    if state.get("type") == "listing" and type(players) is int and 1 <= players <= room.capacity:
                        room.players = players
                        room.joinable = state.get("open") is True and players < room.capacity
                    update = asyncio.create_task(read_message(reader))
                await send(writer, type="ping")
        finally:
            update.cancel()
            await asyncio.gather(update, return_exceptions=True)
            self.rooms.pop(code)
            for guest in room.guests:
                guest.close()
            for pending in room.pending.values():
                pending.cancel()

    async def guest(self, reader, writer, request):
        code = request.get("code")
        room = self.rooms.get(code) if isinstance(code, str) else None
        if room is None or len(room.guests) >= 8:
            await send(writer, type="rejected")
            return
        room.guests.add(writer)
        ticket = secrets.token_hex(16)
        pending = room.pending[ticket] = asyncio.get_running_loop().create_future()
        try:
            await send(room.control, type="peer", ticket=ticket)
            peer = await asyncio.wait_for(asyncio.shield(pending), 5)
            await send(writer, type="ready")
            await bridge(reader, writer, peer)
        finally:
            room.pending.pop(ticket, None)
            room.guests.discard(writer)
            if pending.done() and not pending.cancelled():
                peer = pending.result()
                peer.finished.set_result(None)
            else:
                pending.cancel()

    async def peer(self, reader, writer, request):
        code, key, ticket = (request.get(field) for field in ("code", "key", "ticket"))
        if not all(isinstance(value, str) for value in (code, key, ticket)):
            return
        room = self.rooms.get(code)
        if room is None or len(key) != len(room.key) or not key.isascii():
            return
        if not secrets.compare_digest(room.key, key):
            return
        pending = room.pending.get(ticket)
        if pending is None or pending.done():
            return
        peer = Peer(reader, writer, asyncio.get_running_loop().create_future())
        pending.set_result(peer)
        await peer.finished


async def websocket_to_stream(websocket, writer):
    async for message in websocket:
        if not isinstance(message, str):
            await websocket.close(1003, "Expected text messages")
            return
        data = message.encode("utf-8")
        if not 1 <= len(data) <= MAX_GAME_FRAME:
            await websocket.close(1009, "Invalid message size")
            return
        writer.write(struct.pack("!I", len(data)) + data)
        await asyncio.wait_for(writer.drain(), 15)


async def stream_to_websocket(reader, websocket):
    while True:
        size, = struct.unpack("!I", await reader.readexactly(4))
        if not 1 <= size <= MAX_GAME_FRAME:
            await websocket.close(1009, "Invalid message size")
            return
        data = await reader.readexactly(size)
        await asyncio.wait_for(websocket.send(data.decode("utf-8")), 15)


@asynccontextmanager
async def websocket_server(bind, port):
    from websockets.asyncio.server import serve

    reports = Reports()

    async def route(connection, request):
        if request.path == "/healthz":
            return connection.respond(HTTPStatus.OK, "OK\n")
        if request.path not in ("/relay", "/reports"):
            return connection.respond(HTTPStatus.NOT_FOUND, "Not found\n")
        return None

    relay = await asyncio.start_server(Relay().handle, "127.0.0.1", 0)
    async with relay:
        upstream_port = relay.sockets[0].getsockname()[1]

        async def handle(websocket):
            if websocket.request.path == "/reports":
                await reports.handle(websocket)
                return
            reader, writer = await asyncio.open_connection("127.0.0.1", upstream_port)
            try:
                await until_disconnect(
                    websocket_to_stream(websocket, writer),
                    stream_to_websocket(reader, websocket),
                )
            finally:
                writer.close()

        async with serve(handle, bind, port, process_request=route, compression=None, max_size=MAX_GAME_FRAME) as server:
            yield server


async def main(args):
    if args.websocket:
        # The hosting service terminates public TLS before forwarding WebSocket requests.
        async with websocket_server(args.bind, args.port) as server:
            await server.serve_forever()
        return
    context = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
    context.minimum_version = ssl.TLSVersion.TLSv1_2
    context.load_cert_chain(args.cert, args.key)
    server = await asyncio.start_server(
        Relay().handle, args.bind, args.port, ssl=context, ssl_handshake_timeout=5
    )
    async with server:
        await server.serve_forever()


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--bind", default="0.0.0.0")
    parser.add_argument("--port", type=int, default=os.getenv("PORT", "8443"))
    parser.add_argument("--cert")
    parser.add_argument("--key")
    parser.add_argument("--websocket", action="store_true")
    args = parser.parse_args()
    if not args.websocket and not (args.cert and args.key):
        parser.error("--cert and --key are required for direct TLS")
    asyncio.run(main(args))
