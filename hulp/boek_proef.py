"""Opent een e-book op de nagebootste telefoon: is de bladzijde te lezen, en haalt het boek niets van internet?

Het boek vraagt een plaatje op de computer zelf (poort 8443). Elke verbinding daarheen is er één te veel.
Gebruik, na update_proef.py: python3 hulp/boek_proef.py PROEF
"""
import socket, sys, threading, time, zipfile
from pathlib import Path

sys.argv = [sys.argv[0], sys.argv[1], "nl.ltc.boeken", "alle-bestanden"]
import update_proef as p  # noqa: E402

bezoek = []


def luister():
    s = socket.create_server(("0.0.0.0", 8443))
    while True:
        c, _ = s.accept()
        bezoek.append(time.time())
        c.close()


def maak(pad):
    with zipfile.ZipFile(pad, "w") as z:
        z.writestr("mimetype", "application/epub+zip", zipfile.ZIP_STORED)
        z.writestr("META-INF/container.xml", '<?xml version="1.0"?><container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="b.opf" media-type="application/oebps-package+xml"/></rootfiles></container>')
        z.writestr("b.opf", '<?xml version="1.0"?><package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="i"><metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:identifier id="i">proef</dc:identifier><dc:title>Proefboek</dc:title><dc:language>en</dc:language><dc:creator>LTC</dc:creator></metadata><manifest><item id="h" href="h.xhtml" media-type="application/xhtml+xml"/><item id="n" href="n.xhtml" media-type="application/xhtml+xml" properties="nav"/></manifest><spine><itemref idref="h"/></spine></package>')
        z.writestr("n.xhtml", '<html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops"><body><nav epub:type="toc"><ol><li><a href="h.xhtml">Een</a></li></ol></nav></body></html>')
        z.writestr("h.xhtml", '<html xmlns="http://www.w3.org/1999/xhtml"><head><title>Een</title></head><body><h1>Eerste hoofdstuk</h1><p>Deze zin staat in het proefboek.</p><img src="https://10.0.2.2:8443/spion.png" alt=""/></body></html>')


def main():
    p.BEELD.mkdir(exist_ok=True)
    threading.Thread(target=luister, daemon=True).start()
    p.sh("echo | nc -w 2 10.0.2.2 8443", ok=False)
    time.sleep(2)
    p.zeg(bool(bezoek), "de proef merkt een verbinding echt op")
    bezoek.clear()
    boek = Path("Proefboek.epub")
    maak(boek)
    p.adb("push", str(boek), "/sdcard/Download/Proefboek.epub")
    p.sh("content call --uri content://media --method scan_volume --arg external_primary", ok=False)
    p.start()
    p.tik("Proefboek", seconden=60)
    p.tik("Got it", seconden=60)  # uitleg van Android over het volledige scherm
    p.wacht("Deze zin staat in het proefboek.*", seconden=60)
    time.sleep(6)
    p.foto("boek")
    p.zeg(True, "de bladzijde is te lezen")
    p.zeg(not bezoek, f"het boek haalt niets van internet ({len(bezoek)} keer geprobeerd)")
    print("ALLES GOED")


if __name__ == "__main__":
    main()
