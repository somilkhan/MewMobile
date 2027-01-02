#!/usr/bin/env python3
# Fixture Stremio meta add-ons for the cs3-addon-metadata device pass (metadata engineer).
# Served on the runner; the emulator reaches it through `adb reverse tcp:8765 tcp:8765`.
#   /a/  "Mew Fixture A"  meta for tt ids (proxied from Cinemeta)
#   /b/  "Mew Fixture B"  same, second priority slot
#   /dead/ "Mew Fixture Dead"  manifest OK, every meta request -> HTTP 500 (failed lookup)
#   /slow/ "Mew Fixture Slow"  answers after 9 s (> the 5 s per-add-on timeout)
# Every request is logged as "FIX <epoch ms> <addon> <path> <status>" to argv[2].
import http.server, json, sys, time, urllib.request, threading
PORT = int(sys.argv[1]); LOG = open(sys.argv[2], 'a', buffering=1)
NAMES = {'a': 'Mew Fixture A', 'b': 'Mew Fixture B', 'dead': 'Mew Fixture Dead', 'slow': 'Mew Fixture Slow'}
def manifest(k):
    return {'id': 'com.mew.fixture.' + k, 'version': '1.0.0', 'name': NAMES[k], 'description': 'Mew device-test fixture',
            'resources': ['meta'], 'types': ['movie', 'series'], 'idPrefixes': ['tt'], 'catalogs': []}
class H(http.server.BaseHTTPRequestHandler):
    def log_message(self, *a): pass
    def send(self, code, body):
        b = json.dumps(body).encode(); self.send_response(code); self.send_header('Content-Type', 'application/json')
        self.send_header('Content-Length', str(len(b))); self.end_headers(); self.wfile.write(b)
    def do_GET(self):
        parts = self.path.split('?')[0].strip('/').split('/', 1); k = parts[0]; rest = parts[1] if len(parts) > 1 else ''
        code = 404; body = {'err': 'not found'}
        if k in NAMES and rest == 'manifest.json': code, body = 200, manifest(k)
        elif k in NAMES and rest.startswith('meta/'):
            if k == 'dead': code, body = 500, {'err': 'fixture dead'}
            else:
                if k == 'slow': LOG.write('REQ %d %s %s\n' % (time.time() * 1000, NAMES[k], rest)); time.sleep(9)
                try:
                    with urllib.request.urlopen('https://v3-cinemeta.strem.io/' + rest, timeout=8) as r: body = json.loads(r.read()); code = 200
                except Exception as e: code, body = 502, {'err': str(e)[:80]}
        LOG.write('FIX %d %s %s %d\n' % (time.time() * 1000, NAMES.get(k, k), rest, code))
        try: self.send(code, body)
        except Exception: pass
http.server.ThreadingHTTPServer(('127.0.0.1', PORT), H).serve_forever()
