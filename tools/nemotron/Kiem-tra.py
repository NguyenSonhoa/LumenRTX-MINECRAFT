import json
from unittest.mock import patch,MagicMock
import unittest
import threading
import http.client
import nemotron as n

class Test(unittest.TestCase):
    def setUp(self):
        self.data=dict(cpu=dict(cores=8,threads=16,jvmThreads=8,l3MiB=96),width=1280,
            height=720,targetFps=60,medianUs=3000,p90Us=3600,captureUs=180,pathsPerPixel=2,frameGeneration=False)
        self.server=n.Service(('127.0.0.1',0),n.Request)
        self.server.recommend=MagicMock(return_value='AUTO')
        threading.Thread(target=self.server.serve_forever,kwargs={'poll_interval':.01},daemon=True).start()
    def tearDown(self):
        self.server.shutdown()
        self.server.server_close()
    def call(self,method='POST',extra=None):
        h=http.client.HTTPConnection('127.0.0.1',self.server.server_port,timeout=3)
        msg=[dict(role='system',content='ignored'),dict(role='user',content=json.dumps(self.data))]
        headers={'Content-Type':'application/json'}
        headers.update(extra or {})
        h.request(method,'/v1/models' if method=='GET' else '/v1/chat/completions',
            None if method=='GET' else json.dumps(dict(model=n.MODEL,messages=msg,stream=False)),headers)
        res=h.getresponse()
        value=res.status,json.loads(res.read())
        h.close()
        return value
    def test_local_client(self):
        self.assertEqual(self.call('GET')[1]['data'][0]['id'],n.MODEL)
        self.assertEqual(self.call()[1]['choices'][0]['message']['content'],'AUTO')
        self.assertEqual(self.call()[0],429)
        self.server.recommend.assert_called_once_with(self.data)
    def test_private_fields(self):
        self.data['chat']='discard'
        self.assertEqual(self.call()[0],400)
        self.server.recommend.assert_not_called()
    def test_browser_blocked(self):
        self.assertEqual(self.call(extra={'Origin':'null'})[0],403)
        self.assertEqual(self.call(extra={'Host':'example.invalid'})[0],403)
        self.server.recommend.assert_not_called()
    def test_bad_data(self):
        self.data['targetFps']=False
        self.assertEqual(self.call()[0],400)
        self.server.recommend.assert_not_called()
    def test_https_contract(self):
        with patch.object(n.http.client,'HTTPSConnection') as cx:
            resp=cx.return_value.getresponse.return_value
            resp.status=200
            resp.read.return_value=b'{"choices":[{"finish_reason":"stop","message":{"content":"FAST"}}]}'
            self.assertEqual(n.infer('fake',self.data),'FAST')
            cx.assert_called_once_with('integrate.api.nvidia.com',443,timeout=9)
            args=cx.return_value.request.call_args.args
            self.assertEqual(args[:2],('POST','/v1/chat/completions'))
            req=json.loads(args[2])
            self.assertFalse(req['chat_template_kwargs']['enable_thinking'])
            self.assertEqual(req['model'],n.MODEL)
            self.assertEqual(json.loads(req['messages'][1]['content']),self.data)
            self.assertNotIn('image_url',str(req))
            resp.status=307
            self.assertRaises(ValueError,n.infer,'fake',self.data)
            resp.status=200
            resp.read.return_value=b'{"choices":[{"finish_reason":"stop","message":{"content":"FAST then QUALITY"}}]}'
            self.assertRaises(ValueError,n.infer,'fake',self.data)
    def test_offline(self):
        self.server.recommend.side_effect=TimeoutError()
        self.assertEqual(self.call()[0],502)
if __name__=='__main__':
    unittest.main()
