"""Exercise the real Tk bindings with a stub clipboard. No system clipboard or network."""
import tkinter as tk
import unittest
from unittest.mock import Mock, patch

from window import Window
import nemotron as n


class DialogTest(unittest.TestCase):
    def setUp(self):
        self.root = tk.Tk()
        self.root.withdraw()
        self.factory = Mock()
        self.window = Window(self.root, self.factory)
        self.root.update_idletasks()
        self.entry = self.window.entry
        self.data = "local-test-value-" + "7" * 28
        self.clip = patch.object(self.root, 'clipboard_get', return_value="  " + self.data + "\n").start()
        self.addCleanup(patch.stopall)

    def tearDown(self):
        self.window.close()

    def test_paste_button_masks_text(self):
        self.window.button.invoke()
        self.assertEqual(self.entry.get(), self.data)
        self.assertIn(str(len(self.data)), self.window.status.cget('text'))
        self.assertEqual(self.entry.cget('show'), '•')
        self.assertNotIn(self.data, self.window.status.cget('text'))

    def test_keyboard_and_ctrl_v(self):
        self.root.attributes('-alpha', 0.0)
        self.root.deiconify()
        self.root.update()
        self.entry.focus_force()
        self.root.update()
        self.entry.event_generate('<KeyPress-b>')
        self.assertEqual(self.entry.get(), 'b')
        self.entry.event_generate('<Control-v>')
        self.root.update()
        self.assertEqual(self.entry.get(), self.data)
        self.clip.assert_called_once()
        self.entry.event_generate('<Return>')
        self.factory.assert_called_once()
        self.assertEqual(self.factory.call_args.args[0], self.data)
        self.assertEqual(self.entry.get(), '')
        self.assertTrue(self.entry.instate(['disabled']))

    def test_empty_clipboard_preserves_typed_value(self):
        self.entry.insert(0, 'typed')
        self.clip.side_effect = tk.TclError()
        self.window.button.invoke()
        self.assertEqual(self.entry.get(), 'typed')
        self.factory.assert_not_called()

    def test_bad_input_and_busy_port(self):
        self.window.launch = n.launch
        self.entry.insert(0, 'bad input')
        self.window.go.invoke()
        self.assertIsNone(self.window.app)
        self.window.button.invoke()
        with patch.object(n, 'Service', side_effect=OSError()):
            self.window.go.invoke()
        self.assertIn('8000', self.window.status.cget('text'))
        self.assertTrue(self.entry.instate(['!disabled']))

if __name__ == '__main__':
    unittest.main()
