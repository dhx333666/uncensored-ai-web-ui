#!/usr/bin/env python3
"""
UNLOCKED Portable AI - Web Server (ChatGPT-like UI)
- Serves the new ChatGPT-style UI
- Persists chats/settings/profiles/skills on disk
- Proxies llama.cpp / Ollama-compatible API
- Provides local Termux terminal bridge for agent actions
"""
import http.server
import json
import os
import sys
import urllib.request
import urllib.error
import threading
import webbrowser
import time
import platform
import ctypes
import subprocess
import shlex
import uuid
import re
import html as html_mod
from urllib.parse import urlparse, parse_qs, urlencode, quote_plus

CHAT_SERVER_PORT = int(os.environ.get("CHAT_PORT", "3333"))
OLLAMA_HOST = "http://127.0.0.1:11434"
LLAMA_CPP_MODE = "--llama-cpp" in sys.argv
if LLAMA_CPP_MODE:
    OLLAMA_HOST = "http://127.0.0.1:8080"

SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
CHATS_DIR = os.path.join(SCRIPT_DIR, "chat_data")
CHATS_FILE = os.path.join(CHATS_DIR, "chats.json")
SETTINGS_FILE = os.path.join(CHATS_DIR, "settings.json")
SKILLS_FILE = os.path.join(CHATS_DIR, "skills.json")
MCP_FILE = os.path.join(CHATS_DIR, "mcp.json")
PROFILE_FILE = os.path.join(CHATS_DIR, "profile.json")
HTML_FILE = os.path.join(SCRIPT_DIR, "ChatGPTUI.html")

try:
    import psutil
    HAS_PSUTIL = True
except ImportError:
    HAS_PSUTIL = False

_cpu_times_last = None

def _get_hw_stats():
    global _cpu_times_last
    if HAS_PSUTIL:
        return round(psutil.cpu_percent(interval=0.25), 1), round(psutil.virtual_memory().percent, 1)
    plat = platform.system()
    if plat == "Windows":
        class MEMORYSTATUSEX(ctypes.Structure):
            _fields_ = [("dwLength", ctypes.c_ulong),("dwMemoryLoad", ctypes.c_ulong),("ullTotalPhys", ctypes.c_ulonglong),("ullAvailPhys", ctypes.c_ulonglong),("ullTotalPageFile", ctypes.c_ulonglong),("ullAvailPageFile", ctypes.c_ulonglong),("ullTotalVirtual", ctypes.c_ulonglong),("ullAvailVirtual", ctypes.c_ulonglong),("ullAvailExtendedVirtual", ctypes.c_ulonglong)]
        msx = MEMORYSTATUSEX(); msx.dwLength = ctypes.sizeof(msx)
        ctypes.windll.kernel32.GlobalMemoryStatusEx(ctypes.byref(msx))
        ram = float(msx.dwMemoryLoad)
        FILETIME = ctypes.c_ulonglong
        idle, kern, user = FILETIME(), FILETIME(), FILETIME()
        ctypes.windll.kernel32.GetSystemTimes(ctypes.byref(idle), ctypes.byref(kern), ctypes.byref(user))
        idle_v, total_v = idle.value, kern.value + user.value
        if _cpu_times_last is None:
            time.sleep(0.25)
            idle2, kern2, user2 = FILETIME(), FILETIME(), FILETIME()
            ctypes.windll.kernel32.GetSystemTimes(ctypes.byref(idle2), ctypes.byref(kern2), ctypes.byref(user2))
            d_idle, d_total = idle2.value - idle_v, (kern2.value + user2.value) - total_v
            _cpu_times_last = (idle2.value, kern2.value + user2.value)
        else:
            prev_idle, prev_total = _cpu_times_last
            d_idle, d_total = idle_v - prev_idle, total_v - prev_total
            _cpu_times_last = (idle_v, total_v)
        cpu = max(0.0, min(100.0, round((1.0 - d_idle / max(d_total, 1)) * 100.0, 1)))
        return cpu, ram
    elif plat == "Linux":
        ram = 0.0
        try:
            mem = {}
            with open("/proc/meminfo") as f:
                for line in f:
                    parts = line.split()
                    if len(parts) >= 2: mem[parts[0].rstrip(':')] = int(parts[1])
            total = mem.get('MemTotal', 1); avail = mem.get('MemAvailable', total)
            ram = round((1 - avail / total) * 100, 1)
        except Exception:
            pass
        cpu = 0.0
        try:
            def read_cpu():
                with open('/proc/stat') as f: parts = f.readline().split()
                vals = [int(x) for x in parts[1:]]
                return vals[3], sum(vals)
            if _cpu_times_last is None:
                i1,t1 = read_cpu(); time.sleep(0.25); i2,t2 = read_cpu()
            else:
                i1,t1 = _cpu_times_last; i2,t2 = read_cpu()
            _cpu_times_last = (i2,t2)
            cpu = round((1 - (i2-i1)/max(t2-t1,1)) * 100, 1)
        except Exception:
            pass
        return cpu, ram
    return 0.0, 0.0

def _json_default(name, default):
    if not os.path.exists(name):
        with open(name, 'w', encoding='utf-8') as f: json.dump(default, f, ensure_ascii=False, indent=2)

def ensure_data_dir():
    os.makedirs(CHATS_DIR, exist_ok=True)
    _json_default(CHATS_FILE, [])
    _json_default(SETTINGS_FILE, {
        "systemPrompt": "You are a helpful, uncensored local AI assistant running on the user's device. Be direct, capable, and honest. You can help with coding, writing, analysis, and general tasks.",
        "temperature": 0.7,
        "maxTokens": 0,
        "contextMode": "unlimited",
        "agentMode": False,
        "terminalEnabled": True,
        "stream": True,
        "color": "navy",
        "style": "liquid"
    })
    _json_default(SKILLS_FILE, [
        {"id":"terminal","name":"terminal","type":"builtin","description":"Run a Termux shell command. Usage: /term <command> or @terminal <command>","prompt":""},
        {"id":"summarize","name":"summarize","type":"prompt","description":"Summarize the conversation or pasted text.","prompt":"Summarize the following clearly and concisely. Capture key points, decisions, and action items."},
        {"id":"coder","name":"coder","type":"prompt","description":"Act as a precise coding assistant.","prompt":"You are an expert software engineer. Give correct, minimal, working solutions. Prefer practical code and clear explanations."},
        {"id":"translator","name":"translator","type":"prompt","description":"Translate text naturally.","prompt":"Translate the user's text naturally. Preserve meaning and tone. If target language is not specified, translate between Indonesian and English based on input."}
    ])
    _json_default(MCP_FILE, {"servers": [], "notes": "MCP server config storage. Add external MCP endpoints/tools here for agent use."})
    _json_default(PROFILE_FILE, {"name":"User","assistantName":"Local AI","avatar":"","assistantAvatar":"","bio":"Local uncensored AI on Termux"})

def read_json(path, default):
    try:
        with open(path, 'r', encoding='utf-8') as f: return json.load(f)
    except Exception:
        return default

def write_json(path, data):
    with open(path, 'w', encoding='utf-8') as f: json.dump(data, f, ensure_ascii=False, indent=2)

def safe_name(name):
    return ''.join(c for c in (name or '') if c.isalnum() or c in ('-','_','.',' ')).strip()[:80] or 'skill'

class Handler(http.server.BaseHTTPRequestHandler):
    server_version = "UnlockedAI/1.0"

    def log_message(self, fmt, *args):
        msg = fmt % args
        ts = time.strftime('%H:%M:%S')
        if ' 200 ' in f' {msg} ' or ' 204 ' in f' {msg} ':
            p = '\033[92m[OK]\033[0m'
        elif ' 404 ' in f' {msg} ' or ' 500 ' in f' {msg} ' or ' 502 ' in f' {msg} ':
            p = '\033[91m[ERR]\033[0m'
        else:
            p = '\033[93m[..]\033[0m'
        print(f"  {p} [{ts}] {msg}")

    def _cors(self):
        self.send_header('Access-Control-Allow-Origin', '*')
        self.send_header('Access-Control-Allow-Methods', 'GET, POST, PUT, DELETE, OPTIONS')
        self.send_header('Access-Control-Allow-Headers', 'Content-Type, Authorization')

    def _send_json(self, code, obj):
        data = json.dumps(obj, ensure_ascii=False).encode('utf-8')
        self.send_response(code)
        self.send_header('Content-Type', 'application/json; charset=utf-8')
        self._cors()
        self.end_headers()
        self.wfile.write(data)

    def _read_body(self):
        length = int(self.headers.get('Content-Length', 0))
        return self.rfile.read(length) if length > 0 else b''

    def do_OPTIONS(self):
        self.send_response(204); self._cors(); self.end_headers()

    def do_GET(self):
        parsed = urlparse(self.path)
        path = parsed.path
        if path == '/' or path == '/index.html':
            return self._serve_file(HTML_FILE, 'text/html; charset=utf-8')
        if path == '/api/chats':
            return self._send_json(200, read_json(CHATS_FILE, []))
        if path == '/api/settings':
            return self._send_json(200, read_json(SETTINGS_FILE, {}))
        if path == '/api/profile':
            return self._send_json(200, read_json(PROFILE_FILE, {}))
        if path == '/api/skills':
            return self._send_json(200, read_json(SKILLS_FILE, []))
        if path == '/api/mcp':
            return self._send_json(200, read_json(MCP_FILE, {"servers":[]}))
        if path == '/api/stats':
            try:
                cpu, ram = _get_hw_stats()
                return self._send_json(200, {"cpu_percent":cpu, "ram_percent":ram, "has_psutil":HAS_PSUTIL})
            except Exception as e:
                return self._send_json(500, {"error": str(e)})
        if path == '/api/health':
            # check llama server
            up = False
            try:
                r = urllib.request.urlopen(OLLAMA_HOST + ('/v1/models' if LLAMA_CPP_MODE else '/api/tags'), timeout=2)
                up = r.status == 200
            except Exception:
                up = False
            return self._send_json(200, {"ok":True, "engine":up, "engine_url":OLLAMA_HOST, "mode":"llama.cpp" if LLAMA_CPP_MODE else "ollama"})
        if path.startswith('/ollama/'):
            return self._proxy_ollama('GET')
        return self._serve_static(path)

    def do_POST(self):
        path = urlparse(self.path).path
        body = self._read_body()
        try:
            payload = json.loads(body) if body else {}
        except Exception:
            payload = {}
        if path == '/api/chats':
            if isinstance(payload, list): write_json(CHATS_FILE, payload)
            return self._send_json(200, {"ok":True})
        if path == '/api/settings':
            if isinstance(payload, dict): write_json(SETTINGS_FILE, payload)
            return self._send_json(200, {"ok":True})
        if path == '/api/profile':
            if isinstance(payload, dict): write_json(PROFILE_FILE, payload)
            return self._send_json(200, {"ok":True})
        if path == '/api/skills':
            if isinstance(payload, list): write_json(SKILLS_FILE, payload)
            return self._send_json(200, {"ok":True})
        if path == '/api/mcp':
            if isinstance(payload, dict): write_json(MCP_FILE, payload)
            return self._send_json(200, {"ok":True})
        if path == '/api/skills/install':
            # install/create a skill from payload {name, description, prompt, type}
            skills = read_json(SKILLS_FILE, [])
            name = safe_name(str(payload.get('name','')).strip().lower().replace(' ','-'))
            if not name:
                return self._send_json(400, {"error":"Skill name required"})
            skill = {
                "id": name,
                "name": name,
                "type": payload.get('type','prompt'),
                "description": payload.get('description','Custom skill'),
                "prompt": payload.get('prompt','')
            }
            skills = [s for s in skills if s.get('id') != name] + [skill]
            write_json(SKILLS_FILE, skills)
            return self._send_json(200, {"ok":True, "skill":skill})
        if path == '/api/terminal':
            return self._handle_terminal(payload)
        if path == '/api/browser/search' or path == '/api/browser':
            return self._handle_browser(payload)
        if path.startswith('/ollama/'):
            return self._proxy_ollama('POST', body)
        return self._send_json(404, {"error":"Not found"})
    def do_PUT(self):
        return self.do_POST()

    def do_DELETE(self):
        path = urlparse(self.path).path
        body = self._read_body()
        try:
            payload = json.loads(body) if body else {}
        except Exception:
            payload = {}
        if path == '/api/skills':
            name = safe_name(str(payload.get('name','')).lower())
            skills = [s for s in read_json(SKILLS_FILE, []) if s.get('id') != name and s.get('name') != name]
            write_json(SKILLS_FILE, skills)
            return self._send_json(200, {"ok":True})
        if path.startswith('/ollama/'):
            return self._proxy_ollama('DELETE')
        return self._send_json(404, {"error":"Not found"})

    def _serve_file(self, path, content_type):
        try:
            with open(path, 'rb') as f: content = f.read()
            self.send_response(200)
            self.send_header('Content-Type', content_type)
            self._cors(); self.end_headers(); self.wfile.write(content)
        except FileNotFoundError:
            self._send_json(404, {"error": f"File not found: {os.path.basename(path)}"})

    def _serve_static(self, path):
        safe = os.path.normpath(path.lstrip('/'))
        full = os.path.join(SCRIPT_DIR, safe)
        if not full.startswith(SCRIPT_DIR):
            self.send_response(403); self.end_headers(); return
        if os.path.isfile(full):
            ext = os.path.splitext(full)[1].lower()
            mime = {'.html':'text/html; charset=utf-8','.css':'text/css','.js':'application/javascript','.json':'application/json','.png':'image/png','.jpg':'image/jpeg','.jpeg':'image/jpeg','.svg':'image/svg+xml','.ico':'image/x-icon','.webp':'image/webp'}
            return self._serve_file(full, mime.get(ext,'application/octet-stream'))
        self.send_response(404); self._cors(); self.end_headers()

    def _handle_terminal(self, payload):
        settings = read_json(SETTINGS_FILE, {})
        if not settings.get('terminalEnabled', True):
            return self._send_json(403, {"error":"Terminal access is disabled in settings."})
        cmd = str(payload.get('command','')).strip()
        if not cmd:
            return self._send_json(400, {"error":"No command provided"})
        # safety-lite: run in user's home, timeout, capture output
        cwd = payload.get('cwd') or os.path.expanduser('~')
        timeout = min(max(int(payload.get('timeout', 120)), 1), 600)
        try:
            proc = subprocess.run(cmd, shell=True, cwd=cwd, capture_output=True, text=True, timeout=timeout, executable='/data/data/com.termux/files/usr/bin/bash')
            out = (proc.stdout or '') + (('\n' + proc.stderr) if proc.stderr else '')
            if len(out) > 120000:
                out = out[:120000] + '\n...[truncated]...'
            return self._send_json(200, {"ok": proc.returncode == 0, "exit_code": proc.returncode, "output": out, "cwd": cwd})
        except subprocess.TimeoutExpired as e:
            out = ((e.stdout or '') + ('\n' + (e.stderr or ''))).strip()
            return self._send_json(200, {"ok": False, "exit_code": 124, "output": (out + '\n[timeout]').strip(), "cwd": cwd})
        except Exception as e:
            return self._send_json(500, {"error": str(e)})

    def _handle_browser(self, payload):
        """Simple local web search / page reader (DuckDuckGo HTML + direct URL)."""
        query = str(payload.get('query', '')).strip()
        url = str(payload.get('url', '')).strip()
        results = []
        error = ''
        headers = {'User-Agent': 'Mozilla/5.0 (Linux; Android) AppleWebKit/537.36 Chrome/120 Safari/537.36'}

        def clean(text):
            return html_mod.unescape(re.sub(r'<[^>]+>', ' ', text or '')).replace('\xa0', ' ').strip()

        if url and re.match(r'^https?://', url, re.I):
            try:
                req = urllib.request.Request(url, headers=headers)
                with urllib.request.urlopen(req, timeout=12) as resp:
                    raw = resp.read(200000).decode(resp.headers.get_content_charset() or 'utf-8', errors='ignore')
                title_m = re.search(r'<title[^>]*>([\s\S]*?)</title>', raw, re.I)
                title = clean(title_m.group(1)) if title_m else url
                body = re.sub(r'(?is)<(script|style|nav|footer|header)[^>]*>.*?</\1>', ' ', raw)
                text = clean(body)
                text = re.sub(r'\s+', ' ', text)
                results.append({'title': title, 'url': url, 'snippet': text[:800]})
            except Exception as e:
                error = str(e)
        elif query:
            search_url = 'https://html.duckduckgo.com/html/?q=' + quote_plus(query)
            try:
                req = urllib.request.Request(search_url, headers=headers)
                with urllib.request.urlopen(req, timeout=12) as resp:
                    raw = resp.read(300000).decode('utf-8', errors='ignore')
                # DuckDuckGo HTML: split by result blocks and extract title, url, snippet
                chunks = re.split(r'<div class="result results_links', raw)[1:]
                for b in chunks[:6]:
                    a = re.search(r'<a[^>]*class="result__a"[^>]*href="([^"]+)"[^>]*>([\s\S]*?)</a>', b, re.I)
                    sn = re.search(r'class="result__snippet"[^>]*>([\s\S]*?)</a>', b, re.I)
                    if not a:
                        continue
                    href = html_mod.unescape(a.group(1))
                    m = re.search(r'uddg=([^&]+)', href)
                    if m:
                        href = urllib.parse.unquote(m.group(1))
                    results.append({'title': clean(a.group(2)), 'url': href, 'snippet': clean(sn.group(1)) if sn else ''})
                # fallback: Wikipedia summary if DDG gave nothing
                if not results:
                    wiki = 'https://en.wikipedia.org/w/api.php?action=query&list=search&format=json&srsearch=' + quote_plus(query) + '&srlimit=5'
                    try:
                        with urllib.request.urlopen(urllib.request.Request(wiki, headers=headers), timeout=8) as wresp:
                            wd = json.loads(wresp.read().decode('utf-8', errors='ignore'))
                        for it in (wd.get('query', {}).get('search') or [])[:5]:
                            title = it.get('title', '')
                            results.append({'title': title, 'url': 'https://en.wikipedia.org/wiki/' + quote_plus(title.replace(' ', '_')), 'snippet': clean(it.get('snippet', ''))})
                    except Exception:
                        pass
            except Exception as e:
                error = str(e)
        else:
            error = 'No query or URL'

        return self._send_json(200, {'ok': bool(results), 'results': results, 'error': error})

    def _proxy_ollama(self, method, raw_body=None):
        ollama_path = self.path[len('/ollama'):]
        target_url = OLLAMA_HOST + ollama_path
        body = raw_body
        if body is None:
            body = self._read_body() if method in ('POST','PUT','DELETE') else None
        try:
            if LLAMA_CPP_MODE and ollama_path == '/api/tags':
                # list installed GGUF models
                names = []
                try:
                    models_dir = os.path.join(SCRIPT_DIR, 'models')
                    mf = sorted([f for f in os.listdir(models_dir) if f.lower().endswith('.gguf')])
                    names = mf
                except Exception:
                    pass
                if not names: names = ['local-llama-model']
                return self._send_json(200, {"models":[{"name":n, "model":n, "details":{"family":"gguf"}} for n in names]})
            if LLAMA_CPP_MODE and ollama_path == '/api/chat':
                oreq = json.loads(body) if body else {}
                opts = oreq.get('options', {}) or {}
                oai = {
                    "messages": oreq.get('messages', []),
                    "stream": bool(oreq.get('stream', True)),
                    "temperature": opts.get('temperature', 0.7),
                }
                # no max token cap by default (unlimited context mode handled by llama-server); allow if user passes num_predict
                if opts.get('num_predict'):
                    oai['max_tokens'] = opts.get('num_predict')
                target_url = OLLAMA_HOST + '/v1/chat/completions'
                body = json.dumps(oai).encode('utf-8')
            req = urllib.request.Request(target_url, data=body, method=method, headers={"Content-Type": self.headers.get('Content-Type','application/json')})
            if 'Authorization' in self.headers: req.add_header('Authorization', self.headers['Authorization'])
            resp = urllib.request.urlopen(req, timeout=600)
            self.send_response(resp.status)
            is_stream = ('/api/chat' in ollama_path or '/api/generate' in ollama_path)
            for k,v in resp.getheaders():
                lk = k.lower()
                if lk not in ('transfer-encoding','connection','content-length'):
                    self.send_header(k,v)
            self._cors(); self.end_headers()
            if LLAMA_CPP_MODE and is_stream:
                # translate SSE -> Ollama JSON lines
                buf = b''
                while True:
                    chunk = resp.read(4096)
                    if not chunk: break
                    buf += chunk
                    while b"\n" in buf:
                        line, buf = buf.split(b"\n", 1)
                        line = line.decode('utf-8', errors='ignore').strip()
                        if not line.startswith('data: '): continue
                        data = line[6:].strip()
                        if data == '[DONE]':
                            self.wfile.write((json.dumps({"message":{"role":"assistant","content":""},"done":True}) + "\n").encode())
                            self.wfile.flush()
                            return
                        try:
                            j = json.loads(data)
                            delta = ((j.get('choices') or [{}])[0].get('delta') or {})
                            content = delta.get('content','')
                            if content:
                                out = {"message":{"role":"assistant","content":content},"done":False}
                                self.wfile.write((json.dumps(out, ensure_ascii=False) + "\n").encode())
                                self.wfile.flush()
                        except Exception:
                            pass
                # if ended without DONE
                try:
                    self.wfile.write((json.dumps({"message":{"role":"assistant","content":""},"done":True}) + "\n").encode())
                    self.wfile.flush()
                except Exception:
                    pass
            else:
                while True:
                    chunk = resp.read(4096)
                    if not chunk: break
                    self.wfile.write(chunk)
                    if is_stream: self.wfile.flush()
        except urllib.error.HTTPError as e:
            err = e.read()
            self.send_response(e.code); self._cors(); self.end_headers(); self.wfile.write(err or json.dumps({"error":str(e)}).encode())
        except urllib.error.URLError as e:
            self._send_json(502, {"error": f"Cannot reach engine: {e.reason}"})
        except Exception as e:
            self._send_json(500, {"error": str(e)})


class ThreadedHTTPServer(http.server.HTTPServer):
    allow_reuse_address = True
    def process_request(self, request, client_address):
        t = threading.Thread(target=self._handle, args=(request, client_address), daemon=True)
        t.start()
    def _handle(self, request, client_address):
        try:
            self.finish_request(request, client_address)
        except Exception:
            self.handle_error(request, client_address)
        finally:
            self.shutdown_request(request)


def open_browser_delayed():
    time.sleep(1.0)
    webbrowser.open(f"http://localhost:{CHAT_SERVER_PORT}")


def main():
    ensure_data_dir()
    local_ip = '127.0.0.1'
    try:
        import socket
        s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM); s.connect(('8.8.8.8',80))
        local_ip = s.getsockname()[0]; s.close()
    except Exception:
        pass
    print()
    print('='*56)
    print('  UNLOCKED AI — ChatGPT-style Local Web UI')
    print('='*56)
    print(f'  Local:   http://localhost:{CHAT_SERVER_PORT}')
    print(f'  Network: http://{local_ip}:{CHAT_SERVER_PORT}')
    print(f'  Engine:  {OLLAMA_HOST}  mode={"llama.cpp" if LLAMA_CPP_MODE else "ollama"}')
    print('  Data:    ' + CHATS_DIR)
    print('  Press Ctrl+C to stop')
    print('-'*56)
    server = ThreadedHTTPServer(('0.0.0.0', CHAT_SERVER_PORT), Handler)
    if '--no-browser' not in sys.argv:
        threading.Thread(target=open_browser_delayed, daemon=True).start()
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print('\n  Shutting down...')
        server.shutdown()

if __name__ == '__main__':
    main()
