"""Standalone loopback adapter for the J key in Lumen RTX 0.3.0. Python >=3.10."""
import getpass
from http.server import BaseHTTPRequestHandler, HTTPServer
import http.client
import json
import os
from pathlib import Path
import re
import runpy
import socket
import sys
import time

MODEL = 'nvidia/nemotron-3.5-super-vl-120b-a12b'
DOMAIN = 'integrate.api.nvidia.com'
ROLE = ('Choose exactly one uppercase word for Minecraft ray tracing. FAST uses 1 diffuse path, '
        'AUTO adapts between 1 and 2, QUALITY uses 3. Times are microseconds. Compare p90Us to '
        '1000000/targetFps. Prefer FAST when over budget, QUALITY only with ample headroom, '
        'otherwise AUTO. Do not count generated frames toward rendered FPS. Reply only with the word.')
LIMITS = {'width':(1,32768),'height':(1,32768),'targetFps':(1,240),'pathsPerPixel':(1,3),
          'medianUs':(0,500000),'p90Us':(1,500000),'captureUs':(0,100000)}
CPU = {'cores':(0,4096),'threads':(0,8192),'jvmThreads':(1,8192),'l3MiB':(0,65536)}

def check(obj, limits):
    if type(obj) is not dict or set(obj) != set(limits):
        raise ValueError()
    for k, (low, high) in limits.items():
        if type(obj[k]) is not int or not low <= obj[k] <= high:
            raise ValueError()
    return obj

def metrics(body):
    msg = json.loads(body)
    if msg.get('model') != MODEL or msg.get('stream') is not False or len(msg['messages']) != 2:
        raise ValueError()
    user = msg['messages'][1]
    if user['role'] != 'user':
        raise ValueError()
    data = json.loads(user['content'])
    cpu = check(data.pop('cpu'), CPU)
    fg = data.pop('frameGeneration')
    if type(fg) is not bool:
        raise ValueError()
    return dict(check(data,LIMITS), cpu=cpu, frameGeneration=fg)

def infer(key, data):
    req = dict(model=MODEL, messages=[dict(role='system',content=ROLE),
        dict(role='user',content=json.dumps(data,separators=(',',':')))],
        stream=False,temperature=0,max_tokens=32,seed=42,
        chat_template_kwargs={'enable_thinking':False})
    # Only HTTPS to this host. No redirect, proxy, tool calls, prompt passthrough or image upload.
    cx = http.client.HTTPSConnection(DOMAIN,443,timeout=9)
    try:
        cx.request('POST','/v1/chat/completions',json.dumps(req).encode('utf-8'),
                   {'Content-Type':'application/json','Authorization':'Bearer '+key,'Accept':'application/json'})
        response=cx.getresponse()
        if response.status!=200:
            print('NVIDIA HTTP',response.status,flush=True)
            raise ValueError()
        raw=response.read(32769)
        if len(raw)>32768:
            raise ValueError()
        choice=json.loads(raw)['choices'][0]
        result=choice['message']['content'].strip()
        if choice.get('finish_reason')!='stop' or result not in ('QUALITY','AUTO','FAST'):
            raise ValueError()
        return result
    finally:
        cx.close()

class Service(HTTPServer):
    allow_reuse_address=False
    last=None
    def server_bind(self):
        if hasattr(socket,'SO_EXCLUSIVEADDRUSE'):
            self.socket.setsockopt(socket.SOL_SOCKET,socket.SO_EXCLUSIVEADDRUSE,1)
        super().server_bind()
    def handle_error(self, request, client_address):
        print('Yêu cầu bị ngắt.',flush=True)

class Request(BaseHTTPRequestHandler):
    timeout=3
    def log_message(self,*args): pass
    def send(self,status,body=None):
        raw=json.dumps(body or {}).encode()
        self.send_response(status)
        self.send_header('Content-Type','application/json')
        self.send_header('Cache-Control','no-store')
        self.send_header('Content-Length',str(len(raw)))
        self.end_headers()
        self.wfile.write(raw)
    def allowed(self):
        return (self.headers.get('Host')=='127.0.0.1:'+str(self.server.server_port)
                and not any(k in self.headers for k in ('Authorization','Origin','Transfer-Encoding','Sec-Fetch-Site')))
    def do_GET(self):
        if self.allowed() and self.path=='/v1/models':
            return self.send(200,{'data':[{'id':MODEL}]})
        self.send(403)
    def do_POST(self):
        if not self.allowed() or self.path!='/v1/chat/completions':
            return self.send(403)
        try:
            length=int(self.headers['Content-Length'])
            if self.headers.get_content_type()!='application/json' or not 1<=length<=4096:
                raise ValueError()
            data=metrics(self.rfile.read(length))
        except Exception:
            return self.send(400)
        if self.server.last is not None and time.monotonic()-self.server.last<29.5:
            return self.send(429)
        self.server.last=time.monotonic()
        try:
            result=self.server.recommend(data)
        except Exception:
            print('Không nhận được mức hợp lệ. Lumen giữ thiết lập hiện tại.',flush=True)
            return self.send(502)
        print('Nemotron →',result,flush=True)
        self.send(200,{'choices':[{'finish_reason':'stop','message':{'role':'assistant','content':result}}]})

def launch(key, notify):
    if not re.fullmatch(r'[A-Za-z0-9._-]{24,240}', key):
        raise ValueError()
    def recommend(data):
        notify(('Đang hỏi NVIDIA…', False))
        try:
            result = infer(key, data)
        except Exception:
            notify(('Chưa nhận được đề xuất. Kiểm tra khóa, hạn mức và mạng.', True))
            raise
        notify(('Nemotron đề xuất ' + result + ' • Nhấn U để tự chọn lại.', False))
        return result
    app = Service(('127.0.0.1', 8000), Request)
    app.recommend = recommend
    return app

def main():
    if hasattr(sys.stdout,'reconfigure'):
        sys.stdout.reconfigure(encoding='utf-8')
    if '--window' in sys.argv:
        try:
            runpy.run_path(str(Path(__file__).with_name('window.py')))['run'](launch)
            return
        except ModuleNotFoundError as error:
            if error.name not in ('tkinter', '_tkinter'):
                raise
            print('Python thiếu Tkinter. Khi nhập ở cửa sổ này, các ký tự được ẩn hoàn toàn.')
    print('LUMEN RTX  /  NVIDIA NEMOTRON 3.5 SUPER VL\nChỉ gửi số liệu khi nhấn J. API có thể dùng hạn mức NVIDIA.')
    key=os.environ.pop('NVIDIA_API_KEY','').strip()
    if not key:
        if not sys.stdin.isatty():
            raise SystemExit('Hãy mở tệp CMD trực tiếp để nhập khóa.')
        key=getpass.getpass('Khóa NVIDIA mới (ẩn, chỉ dùng trong phiên này): ').strip()
    try:
        with launch(key, lambda _: None) as app:
            print('Đang chờ trên 127.0.0.1:8000. Trong Overworld, bật F10 rồi nhấn J. Ctrl+C để thoát.',flush=True)
            app.serve_forever()
    except KeyboardInterrupt: pass
    except ValueError:
        raise SystemExit('Định dạng khóa không hợp lệ.')
    except OSError:
        raise SystemExit('Không thể mở cổng 8000. Kiểm tra dịch vụ NIM đang chạy.')
if __name__=='__main__':
    main()
