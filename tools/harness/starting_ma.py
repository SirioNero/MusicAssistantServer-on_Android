# Un finto Music Assistant appena partito, che carica ancora i servizi: lo stato nel primo messaggio, nel comando `info` e
# nell'evento `core_state_updated`, come la 2.10.8 (mass.py: get_server_info, _set_state; l'evento solo a chi ha fatto
# l'accesso). Il caso è la prima parte del percorso dell'indirizzo: http://127.0.0.1:18096/<caso>[-<segno>].
#   evento  "starting", poi l'evento "running" 0,4 s dopo l'accesso (`info` subito dopo l'accesso dice ancora "starting")
#   perso   "starting" nel primo messaggio, "running" prima dell'accesso: l'evento non arriva, lo dice solo `info`
#   fermo   "starting" per sempre
#   senza   nessuno stato (prima della 2.8)
#   ignoto  uno stato che non si conosce
#   noinfo  "starting", `info` che non c'è (errore 12), l'evento 0,6 s dopo l'accesso
#   nuova   la prima connessione "starting", l'evento "running" dopo 0,3 s e la chiusura dopo 0,8 s; le altre "starting" per sempre
#   cade    la prima connessione "starting" e chiusa 0,8 s dopo l'accesso, senza mai dire "running"; le altre "starting" per sempre
#   rientra come cade, ma le altre dicono "running" già nel primo messaggio (intanto ha caricato i servizi)
#   riparte come cade, ma le altre dicono "starting" e poi, 0,4 s dopo l'accesso, l'evento "running"
#   indietro "starting"; chiesto `info`, l'evento "running" subito e la risposta 0,3 s dopo, con "starting": partita prima
#            dell'evento, arriva dopo (Music Assistant non lo fa; è la prova che da pronto non si torna indietro). L'evento
#            parte quando arriva `info` perché Xonos lo chiede quando ascolta già gli eventi
import asyncio, json, sys
import websockets

PORT = int(sys.argv[1]) if len(sys.argv) > 1 else 18096
connections = {}


def info(status):
    out = {"server_id": "finto", "server_version": "2.10.8", "schema_version": 63, "min_supported_schema_version": 28,
           "base_url": f"http://127.0.0.1:{PORT}", "name": "Finto"}
    if status is not None:
        out["status"] = status
    return out


async def handler(ws):
    # Il caso, con un segno dopo il trattino che lo fa nuovo a ogni giro del banco (le connessioni si contano per caso).
    named = ws.request.path.strip("/").split("/")[0]
    case = named.split("-")[0]
    connections[named] = connections.get(named, 0) + 1
    first = connections[named] == 1
    state = {"senza": None, "ignoto": "warming"}.get(case, "starting")
    if case == "rientra" and not first:
        state = "running"
    await ws.send(json.dumps(info(state)))
    if case == "perso":
        state = "running"  # prima dell'accesso: a questa connessione nessuno lo dice

    async def later(seconds, then):
        await asyncio.sleep(seconds)
        await then()

    async def running():
        nonlocal state
        state = "running"
        await ws.send(json.dumps({"event": "core_state_updated", "object_id": None, "data": info(state)}))

    async for text in ws:
        msg = json.loads(text)
        mid, cmd = msg["message_id"], msg["command"]
        if cmd == "auth":
            await ws.send(json.dumps({"message_id": mid, "result": {"authenticated": True, "user": {"username": "prova", "role": "admin"}}}))
            if case == "evento":
                asyncio.create_task(later(0.4, running))
            elif case == "noinfo":
                asyncio.create_task(later(0.6, running))
            elif case == "nuova" and first:
                asyncio.create_task(later(0.3, running))
                asyncio.create_task(later(0.8, ws.close))
            elif case in ("cade", "rientra", "riparte") and first:
                asyncio.create_task(later(0.8, ws.close))
            elif case == "riparte":
                asyncio.create_task(later(0.4, running))
        elif cmd == "info" and case == "indietro":
            await running()
            stale = {"message_id": mid, "result": info("starting")}
            asyncio.create_task(later(0.3, lambda: ws.send(json.dumps(stale))))
        elif cmd == "info" and case != "noinfo":
            await ws.send(json.dumps({"message_id": mid, "result": info(state)}))
        else:
            await ws.send(json.dumps({"message_id": mid, "error_code": 12, "details": "Invalid command"}))


async def main():
    async with websockets.serve(handler, "127.0.0.1", PORT):
        await asyncio.Future()

asyncio.run(main())
